from datetime import date, datetime, time, timedelta, timezone
from fastapi import APIRouter, HTTPException
from sqlalchemy import or_, select, update

from .auth import Admin, CurrentUser, OptionalUser
from .catalog import lock_photographer, remove
from .database import DB, commit, get
from .models import (
    Booking,
    Branch,
    Photographer,
    PhotographerService,
    Service,
    Shift,
    User,
)
from .schemas import BookingIn, ShiftIn

router = APIRouter(tags=["Расписание и запись"])
MOSCOW = timezone(timedelta(hours=3))
STEP = timedelta(minutes=15)


def utcnow():
    return datetime.now(timezone.utc).replace(tzinfo=None)


def at_studio(day, value=time.min):
    return (
        datetime.combine(day, value, MOSCOW)
        .astimezone(timezone.utc)
        .replace(tzinfo=None)
    )


def iso(value):
    return value.replace(tzinfo=timezone.utc).isoformat()


def view_shift(item):
    return {
        "id": item.id,
        "starts_at": iso(item.starts_at),
        "ends_at": iso(item.ends_at),
    }


def view_booking(item):
    return {
        **view_shift(item),
        "service_title": item.service_title,
        "photographer_name": item.photographer_name,
        "branch_name": item.branch_name,
        "address": item.address,
        "price_rub": item.price_rub,
    }


def overlap(model, person, start, end):
    return select(model).where(
        model.photographer_id == person, model.starts_at < end, model.ends_at > start
    )


def eligible(db, person, service):
    get(db, Photographer, person)
    if not db.get(PhotographerService, (person, service)):
        raise HTTPException(422, "Этот фотограф не оказывает выбранную услугу.")
    return get(db, Service, service)


@router.post("/photographers/{key}/shifts", status_code=201)
def add_shift(key: int, data: ShiftIn, db: DB, _: Admin):
    lock_photographer(db, key)
    start = at_studio(data.day, time.fromisoformat(data.start))
    end = at_studio(data.day, time.fromisoformat(data.end))
    if end <= start or start <= utcnow() or start.minute % 15 or end.minute % 15:
        raise HTTPException(
            422, "Задайте будущую смену в пределах дня с шагом 15 минут."
        )
    if db.scalar(overlap(Shift, key, start, end).limit(1)):
        raise HTTPException(409, "Смена пересекается с существующей.")
    item = Shift(photographer_id=key, starts_at=start, ends_at=end)
    db.add(item)
    commit(db)
    return view_shift(item)


@router.get("/photographers/{key}/shifts")
def shifts(key: int, db: DB, _: Admin):
    get(db, Photographer, key)
    return [
        view_shift(s)
        for s in db.scalars(
            select(Shift)
            .where(Shift.photographer_id == key, Shift.ends_at > utcnow())
            .order_by(Shift.starts_at)
        )
    ]


@router.delete("/photographers/{key}/shifts/{shift_id}", status_code=204)
def delete_shift(key: int, shift_id: int, db: DB, _: Admin):
    lock_photographer(db, key)
    shift = get(db, Shift, shift_id)
    if shift.photographer_id != key:
        raise HTTPException(404, "Смена не найдена.")
    return remove(db, shift)


def free_times(db, key, service, day, user_id=None):
    start = at_studio(day)
    end = start + timedelta(days=1)
    resource = Booking.photographer_id == key
    if user_id is not None:
        resource = or_(resource, Booking.user_id == user_id)
    busy = db.scalars(
        select(Booking).where(
            resource, Booking.starts_at < end, Booking.ends_at > start
        )
    ).all()
    duration = timedelta(minutes=service.duration_minutes)
    now = utcnow()
    for shift in db.scalars(overlap(Shift, key, start, end).order_by(Shift.starts_at)):
        moment = shift.starts_at
        while moment + duration <= shift.ends_at:
            if moment > now and all(
                moment >= b.ends_at or moment + duration <= b.starts_at for b in busy
            ):
                yield moment, shift
            moment += STEP


@router.get("/photographers/{key}/availability")
def availability(key: int, service_id: int, day: date, db: DB, user: OptionalUser):
    service = eligible(db, key, service_id)
    return [
        iso(moment)
        for moment, _ in free_times(db, key, service, day, user.id if user else None)
    ]


@router.post("/bookings", status_code=201)
def book(data: BookingIn, db: DB, user: CurrentUser):
    # A customer cannot attend two overlapping sessions, even in different studios.
    db.execute(update(User).where(User.id == user.id).values(full_name=User.full_name))
    person = lock_photographer(db, data.photographer_id)
    service = eligible(db, person.id, data.service_id)
    if (
        data.expected_price_rub is not None
        and data.expected_price_rub != service.price_rub
    ) or (
        data.expected_duration_minutes is not None
        and data.expected_duration_minutes != service.duration_minutes
    ):
        raise HTTPException(
            409,
            "Условия услуги изменились. Проверьте стоимость и выберите время снова.",
        )
    local_day = data.starts_at.replace(tzinfo=timezone.utc).astimezone(MOSCOW).date()
    shift = next(
        (
            s
            for t, s in free_times(db, person.id, service, local_day, user.id)
            if t == data.starts_at
        ),
        None,
    )
    if not shift:
        raise HTTPException(
            409, "Это время уже занято или недоступно. Выберите другое."
        )
    branch = get(db, Branch, person.branch_id)
    item = Booking(
        user_id=user.id,
        photographer_id=person.id,
        service_id=service.id,
        shift_id=shift.id,
        starts_at=data.starts_at,
        ends_at=data.starts_at + timedelta(minutes=service.duration_minutes),
        service_title=service.title,
        price_rub=service.price_rub,
        photographer_name=person.user.full_name,
        branch_name=branch.name,
        address=branch.address,
    )
    db.add(item)
    commit(db)
    return view_booking(item)


@router.get("/bookings/me")
def my_bookings(db: DB, user: CurrentUser):
    return [
        view_booking(b)
        for b in db.scalars(
            select(Booking)
            .where(Booking.user_id == user.id)
            .order_by(Booking.starts_at.desc())
        )
    ]
