"""Populate an empty catalog once. Explicit refresh adds future demo shifts."""

import argparse
import secrets
from datetime import datetime, time, timedelta
from sqlalchemy import select
from app.auth import password_hash
from app.database import SessionLocal, engine
from app.models import (
    Base,
    Branch,
    Photographer,
    PhotographerService,
    Portfolio,
    Service,
    Shift,
    User,
)
from app.schedule import MOSCOW, at_studio, overlap

PEOPLE = [
    (
        "mira",
        "Мира Левина",
        "Снимаю портреты при мягком боковом свете. Помогаю с позой и люблю моменты между кадрами.",
        0,
        [0],
        [("portrait", "Тихий жест"), ("silhouette", "Линии силуэта")],
    ),
    (
        "lev",
        "Лев Орлов",
        "Работаю с парами и историями для двоих. В кадре оставляю естественные движения и живой разговор.",
        1,
        [1],
        [("couple", "Двое в кадре"), ("fashion", "Красная вуаль")],
    ),
    (
        "nika",
        "Ника Ветрова",
        "Создаю натюрморты и визуальные серии для брендов. Люблю стекло, цвет и длинные тени.",
        0,
        [2],
        [("still", "После полудня"), ("bloom", "Ботанический этюд")],
    ),
]


def fill_shifts(db, people):
    tomorrow = datetime.now(MOSCOW).date() + timedelta(days=1)
    for item in people:
        for n in range(21):
            day = tomorrow + timedelta(days=n)
            start, end = at_studio(day, time(10)), at_studio(day, time(19))
            if not db.scalar(overlap(Shift, item.id, start, end).limit(1)):
                db.add(Shift(photographer_id=item.id, starts_at=start, ends_at=end))


def seed(refresh=False):
    Base.metadata.create_all(engine)
    with SessionLocal() as db:
        demo_addresses = [f"{slug}@demo.lumiere.example" for slug, *_ in PEOPLE]
        demo_accounts_exist = db.scalar(
            select(User.id).where(User.email.in_(demo_addresses)).limit(1)
        )
        if (
            demo_accounts_exist
            or db.scalar(select(Branch.id).limit(1))
            or db.scalar(select(Photographer.id).limit(1))
            or db.scalar(select(Service.id).limit(1))
        ):
            if refresh:
                people = db.scalars(
                    select(Photographer)
                    .join(User)
                    .where(User.email.in_(demo_addresses))
                ).all()
                fill_shifts(db, people)
                db.commit()
                print("Будущие смены демофотографов обновлены.")
            else:
                print("Каталог уже заполнен. Существующие данные сохранены.")
            return
        branches = [
            Branch(name="Ателье на Яузе", address="Москва, Яузская ул., 8"),
            Branch(name="Студия на Пресне", address="Москва, Столярный пер., 3"),
        ]
        services = [
            Service(title=title, price_rub=price, duration_minutes=minutes)
            for title, price, minutes in [
                ("Портретная съёмка", 5500, 60),
                ("История для двоих", 7500, 90),
                ("Предметная съёмка", 4000, 45),
            ]
        ]
        db.add_all(branches + services)
        db.flush()
        people = []
        for slug, name, bio, branch, offerings, photos in PEOPLE:
            email = f"{slug}@demo.lumiere.example"
            if db.scalar(select(User.id).where(User.email == email)):
                raise ValueError(
                    "Один из адресов демокаталога занят. Данные не изменены."
                )
            user = User(
                email=email,
                full_name=name,
                role="PHOTOGRAPHER",
                password_hash=password_hash.hash(secrets.token_urlsafe(36)),
            )
            db.add(user)
            db.flush()
            person = Photographer(
                user_id=user.id, branch_id=branches[branch].id, bio=bio
            )
            db.add(person)
            db.flush()
            people.append(person)
            db.add_all(
                PhotographerService(
                    photographer_id=person.id, service_id=services[i].id
                )
                for i in offerings
            )
            db.add_all(
                Portfolio(
                    photographer_id=person.id,
                    caption=title,
                    image_url=f"/images/{img}.webp",
                )
                for img, title in photos
            )
        fill_shifts(db, people)
        db.commit()
        print("Готово: 2 филиала, 3 фотографа и смены на ближайшие 3 недели.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--refresh", action="store_true")
    seed(parser.parse_args().refresh)
