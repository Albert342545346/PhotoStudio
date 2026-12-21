from fastapi import APIRouter, HTTPException, Response
from sqlalchemy import delete, func, select, update
from sqlalchemy.orm import joinedload

from .auth import Admin, CurrentUser
from .database import DB, commit, get
from .models import (
    Booking,
    Branch,
    Photographer,
    PhotographerService,
    Portfolio,
    Service,
    Shift,
    User,
)
from .schemas import (
    Assignment,
    BranchIn,
    BranchOut,
    PhotographerIn,
    PhotographerOut,
    PortfolioIn,
    PortfolioOut,
    ProfileEdit,
    ServiceIn,
    ServiceOut,
    UserOut,
)

router = APIRouter(tags=["Каталог"])


def lock_photographer(db, key):
    # A write takes SQLite's writer lock and a PostgreSQL row lock until commit.
    result = db.execute(
        update(Photographer).where(Photographer.id == key).values(bio=Photographer.bio)
    )
    if not result.rowcount:
        raise HTTPException(404, "Фотограф не найден.")
    return get(db, Photographer, key)


def store(db, item):
    db.add(item)
    commit(db)
    return item


def change(db, item, data):
    for field, value in data.model_dump().items():
        setattr(item, field, value)
    return store(db, item)


def remove(db, item):
    db.delete(item)
    commit(db)
    return Response(status_code=204)


@router.get("/admin/users", response_model=list[UserOut])
def users(db: DB, _: Admin):
    return db.scalars(select(User).order_by(User.full_name)).all()


@router.get("/branches", response_model=list[BranchOut])
def branches(db: DB):
    return db.scalars(select(Branch).order_by(Branch.id)).all()


@router.get("/branches/{key}", response_model=BranchOut)
def branch(key: int, db: DB):
    return get(db, Branch, key)


@router.post("/branches", response_model=BranchOut, status_code=201)
def create_branch(data: BranchIn, db: DB, _: Admin):
    return store(db, Branch(**data.model_dump()))


@router.put("/branches/{key}", response_model=BranchOut)
def edit_branch(key: int, data: BranchIn, db: DB, _: Admin):
    return change(db, get(db, Branch, key), data)


@router.delete("/branches/{key}", status_code=204)
def delete_branch(key: int, db: DB, _: Admin):
    return remove(db, get(db, Branch, key))


@router.get("/photographers", response_model=list[PhotographerOut])
def photographers(db: DB, branch_id: int | None = None):
    first_photo = (
        select(Portfolio.photographer_id, func.min(Portfolio.id).label("photo_id"))
        .group_by(Portfolio.photographer_id)
        .subquery()
    )
    query = (
        select(Photographer, Portfolio)
        .options(joinedload(Photographer.user))
        .outerjoin(first_photo, first_photo.c.photographer_id == Photographer.id)
        .outerjoin(Portfolio, Portfolio.id == first_photo.c.photo_id)
        .order_by(Photographer.id)
    )
    if branch_id is not None:
        query = query.where(Photographer.branch_id == branch_id)
    result = []
    for person, photo in db.execute(query):
        profile = PhotographerOut.model_validate(person)
        if photo is not None:
            profile.cover_url, profile.cover_caption = photo.image_url, photo.caption
        result.append(profile)
    return result


@router.get("/photographers/{key}", response_model=PhotographerOut)
def photographer(key: int, db: DB):
    return get(db, Photographer, key)


@router.post("/photographers", response_model=PhotographerOut, status_code=201)
def create_photographer(data: PhotographerIn, db: DB, _: Admin):
    user = get(db, User, data.user_id)
    get(db, Branch, data.branch_id)
    if user.role == "ADMIN":
        raise HTTPException(409, "Для профиля фотографа нужен отдельный аккаунт.")
    if db.scalar(select(Photographer.id).where(Photographer.user_id == user.id)):
        raise HTTPException(409, "У аккаунта уже есть профиль фотографа.")
    user.role = "PHOTOGRAPHER"
    return store(db, Photographer(**data.model_dump()))


@router.put("/photographers/{key}", response_model=PhotographerOut)
def edit_photographer(key: int, data: ProfileEdit, db: DB, _: Admin):
    person = lock_photographer(db, key)
    get(db, Branch, data.branch_id)
    return change(db, person, data)


@router.delete("/photographers/{key}", status_code=204)
def delete_photographer(key: int, db: DB, _: Admin):
    person = lock_photographer(db, key)
    if db.scalar(select(Booking.id).where(Booking.photographer_id == key).limit(1)):
        raise HTTPException(409, "У фотографа есть бронирования.")
    for model in (Portfolio, PhotographerService, Shift):
        db.execute(delete(model).where(model.photographer_id == key))
    person.user.role = "USER"
    return remove(db, person)


@router.get("/services", response_model=list[ServiceOut])
def services(db: DB):
    return db.scalars(select(Service).order_by(Service.id)).all()


@router.post("/services", response_model=ServiceOut, status_code=201)
def create_service(data: ServiceIn, db: DB, _: Admin):
    return store(db, Service(**data.model_dump()))


@router.put("/services/{key}", response_model=ServiceOut)
def edit_service(key: int, data: ServiceIn, db: DB, _: Admin):
    return change(db, get(db, Service, key), data)


@router.delete("/services/{key}", status_code=204)
def delete_service(key: int, db: DB, _: Admin):
    item = get(db, Service, key)
    db.execute(delete(PhotographerService).where(PhotographerService.service_id == key))
    return remove(db, item)


@router.get("/photographers/{key}/services", response_model=list[ServiceOut])
def services_for(key: int, db: DB):
    get(db, Photographer, key)
    return db.scalars(
        select(Service)
        .join(PhotographerService)
        .where(PhotographerService.photographer_id == key)
        .order_by(Service.id)
    ).all()


@router.put("/photographers/{key}/services", response_model=list[ServiceOut])
def assign(key: int, data: Assignment, db: DB, _: Admin):
    lock_photographer(db, key)
    ids = set(data.service_ids)
    if ids != set(db.scalars(select(Service.id).where(Service.id.in_(ids)))):
        raise HTTPException(404, "Одна из услуг не найдена.")
    db.execute(
        delete(PhotographerService).where(PhotographerService.photographer_id == key)
    )
    db.add_all(PhotographerService(photographer_id=key, service_id=s) for s in ids)
    commit(db)
    return services_for(key, db)


@router.get("/photographers/{key}/portfolio", response_model=list[PortfolioOut])
def portfolio(key: int, db: DB):
    get(db, Photographer, key)
    return db.scalars(
        select(Portfolio).where(Portfolio.photographer_id == key).order_by(Portfolio.id)
    ).all()


def portfolio_owner(db, key, user):
    person = get(db, Photographer, key)
    if user.role != "ADMIN" and not (
        user.role == "PHOTOGRAPHER" and person.user_id == user.id
    ):
        raise HTTPException(
            403, "Изменить портфолио может его автор или администратор."
        )


@router.post(
    "/photographers/{key}/portfolio", response_model=PortfolioOut, status_code=201
)
def add_portfolio(key: int, data: PortfolioIn, db: DB, user: CurrentUser):
    portfolio_owner(db, key, user)
    return store(db, Portfolio(photographer_id=key, **data.model_dump()))


@router.delete("/photographers/{key}/portfolio/{photo_id}", status_code=204)
def delete_portfolio(key: int, photo_id: int, db: DB, user: CurrentUser):
    portfolio_owner(db, key, user)
    photo = get(db, Portfolio, photo_id)
    if photo.photographer_id != key:
        raise HTTPException(404, "Фото не найдено.")
    return remove(db, photo)
