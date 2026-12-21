from typing import Literal

from fastapi import APIRouter, HTTPException
from pydantic import BaseModel, Field
from sqlalchemy import select, update
from sqlalchemy.orm import joinedload

from .auth import CurrentUser
from .database import DB, commit, get
from .models import Booking, BookingMessage, Photographer, SessionRecord, User
from .schedule import iso, utcnow, view_booking

router = APIRouter(tags=["Кабинеты, учебная оплата и отзывы"])
Status = Literal["reserved", "confirmed", "completed", "missed"]


class StatusChange(BaseModel):
    status: Literal["confirmed", "completed", "missed"]


class ReviewIn(BaseModel):
    score: int = Field(ge=1, le=5, strict=True)
    text: str = Field(min_length=1, max_length=800)


class Appointment(BaseModel):
    id: int
    starts_at: str
    ends_at: str
    photographer_id: int
    photographer_name: str
    customer: str
    service_title: str
    price_rub: int
    branch_name: str
    address: str
    status: Status
    paid: bool
    score: int | None
    comment: str


class PublicReview(BaseModel):
    author: str
    score: int
    text: str
    date: str


class Reviews(BaseModel):
    average: float | None
    count: int
    reviews: list[PublicReview]


def describe(b):
    record = b.record
    return Appointment(**view_booking(b), photographer_id=b.photographer_id,
                       customer=b.customer.full_name, status=record.status if record else "reserved",
                       paid=bool(record and record.paid), score=record.score if record else None,
                       comment=record.comment if record else "")


def staff_filter(user):
    if user.role == "ADMIN":
        return True
    if user.role == "PHOTOGRAPHER":
        return Booking.photographer_id.in_(select(Photographer.id).where(Photographer.user_id == user.id))
    raise HTTPException(403, "Доступно сотрудникам студии.")


@router.get("/desk/bookings", response_model=list[Appointment])
def appointments(db: DB, user: CurrentUser, scope: Literal["mine", "studio"] = "mine"):
    where = Booking.user_id == user.id if scope == "mine" else staff_filter(user)
    rows = select(Booking).options(joinedload(Booking.record), joinedload(Booking.customer)).where(where)
    return [describe(b) for b in db.scalars(rows.order_by(Booking.starts_at.desc()))]


def locked(db, key, where):
    match = db.execute(update(Booking).where(Booking.id == key, where).values(price_rub=Booking.price_rub))
    if not match.rowcount:
        raise HTTPException(404, "Запись не найдена.")
    b = get(db, Booking, key)
    if b.record is None:
        b.record = SessionRecord(status="reserved", paid=False, comment="")
    return b


@router.post("/desk/bookings/{key}/payment", response_model=Appointment, summary="Отметить учебную оплату")
def pay(key: int, db: DB, user: CurrentUser):
    b = locked(db, key, Booking.user_id == user.id)
    if b.record.status == "missed":
        raise HTTPException(409, "Пропущенную съёмку оплатить нельзя.")
    b.record.paid = True
    commit(db)
    return describe(b)


@router.put("/desk/bookings/{key}/status", response_model=Appointment)
def change_status(key: int, data: StatusChange, db: DB, user: CurrentUser):
    b = locked(db, key, staff_filter(user))
    status = b.record.status
    if status == data.status:
        return describe(b)
    if status in ("completed", "missed") or (data.status != "confirmed" and b.ends_at > utcnow()):
        raise HTTPException(409, "Проверьте время окончания и текущий статус съёмки.")
    b.record.status = data.status
    commit(db)
    return describe(b)


@router.post("/desk/bookings/{key}/review", response_model=Appointment, status_code=201)
def review(key: int, data: ReviewIn, db: DB, user: CurrentUser):
    b = locked(db, key, Booking.user_id == user.id)
    if b.record.status != "completed" or b.record.score is not None:
        raise HTTPException(409, "Для завершённой съёмки можно оставить один отзыв.")
    if not data.text.strip():
        raise HTTPException(422, "Введите текст отзыва.")
    b.record.score, b.record.comment = data.score, data.text.strip()
    commit(db)
    return describe(b)


@router.get("/photographers/{key}/reviews", response_model=Reviews)
def reviews(key: int, db: DB):
    get(db, Photographer, key)
    rows = db.execute(select(SessionRecord, User.full_name, Booking.ends_at)
                      .join(Booking, SessionRecord.booking_id == Booking.id)
                      .join(User, User.id == Booking.user_id)
                      .where(Booking.photographer_id == key, SessionRecord.score.is_not(None))
                      .order_by(Booking.ends_at.desc())).all()
    items = [PublicReview(author=name.split()[0], score=r.score, text=r.comment, date=iso(end))
             for r, name, end in rows]
    return Reviews(average=round(sum(i.score for i in items) / len(items), 1) if items else None,
                   count=len(items), reviews=items)


class MessageIn(BaseModel):
    text: str = Field(min_length=1, max_length=1000)


class MessageOut(BaseModel):
    id: int
    author: str
    role: str
    text: str
    created_at: str


def check_participant(db, key, user):
    booking = get(db, Booking, key)
    if user.role == "ADMIN" or booking.user_id == user.id:
        return
    if user.role == "PHOTOGRAPHER" and get(db, Photographer, booking.photographer_id).user_id == user.id:
        return
    raise HTTPException(404, "Запись не найдена.")


def message_view(row):
    return MessageOut(id=row.id, author=row.author.full_name, role=row.author_role,
                      text=row.text, created_at=iso(row.created_at))


@router.get("/desk/bookings/{key}/messages", response_model=list[MessageOut])
def messages(key: int, db: DB, user: CurrentUser):
    check_participant(db, key, user)
    rows = select(BookingMessage).options(joinedload(BookingMessage.author)).where(
        BookingMessage.booking_id == key).order_by(BookingMessage.id)
    return [message_view(row) for row in db.scalars(rows)]


@router.post("/desk/bookings/{key}/messages", response_model=MessageOut, status_code=201)
def send_message(key: int, data: MessageIn, db: DB, user: CurrentUser):
    check_participant(db, key, user)
    text = data.text.strip()
    if not text:
        raise HTTPException(422, "Введите сообщение.")
    row = BookingMessage(booking_id=key, author=user, author_role=user.role,
                         text=text, created_at=utcnow())
    db.add(row)
    commit(db)
    return message_view(row)
