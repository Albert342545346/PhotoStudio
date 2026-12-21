"""Separate demonstration database. Run through start.py demo."""
import os
import secrets
from datetime import timedelta
from pathlib import Path

from sqlalchemy import select, text

def update_demo_services(db):
    """Upgrade the original SQLite demo once, preserving edited assignments."""
    from app.models import Photographer, PhotographerService, Service, User

    if db.bind.dialect.name != "sqlite" or db.scalar(text("PRAGMA user_version")) != 0:
        return
    original = {"Портретная съёмка", "История для двоих"}
    for email, keep in [("artist@example.org", "Портретная съёмка"),
                        ("lev@demo.lumiere.example", "История для двоих")]:
        person = db.scalar(select(Photographer).join(User).where(User.email == email))
        if person is None:
            continue
        rows = db.execute(select(PhotographerService, Service.title).join(Service).where(
            PhotographerService.photographer_id == person.id)).all()
        if len(rows) == 2 and {title for _, title in rows} == original:
            for assignment, title in rows:
                if title != keep:
                    db.delete(assignment)
    db.execute(text("PRAGMA user_version = 1"))


def prepare():
    from app.auth import password_hash
    from app.database import SessionLocal
    from app.models import Booking, Branch, Photographer, Service, Shift, SessionRecord, User
    from app.schedule import utcnow
    from seed_demo import seed

    seed()
    with SessionLocal() as db:
        if db.scalar(select(User.id).where(User.email == "client@example.org")):
            update_demo_services(db)
            db.commit()
            print("Демобаза готова. Пароль сохранён в demo-access.txt.")
            return
        password = secrets.token_urlsafe(12)
        hashed = password_hash.hash(password)
        p = db.scalar(select(Photographer).order_by(Photographer.id))
        s = db.scalar(select(Service).order_by(Service.id))
        branch = db.get(Branch, p.branch_id)
        p.user.email = "artist@example.org"
        p.user.password_hash = hashed
        customer = User(email="client@example.org", full_name="Александра Мирова", role="USER", password_hash=hashed)
        admin = User(email="admin@example.org", full_name="Администратор студии", role="ADMIN", password_hash=hashed)
        db.add_all([customer, admin]); db.flush()
        for offset, status in [(-3,"completed"), (-1,"confirmed"), (2,"reserved")]:
            start = (utcnow()+timedelta(days=offset)).replace(hour=9, minute=0, second=0, microsecond=0)
            end = start + timedelta(minutes=s.duration_minutes)
            shift = db.scalar(select(Shift).where(Shift.photographer_id==p.id, Shift.starts_at<=start, Shift.ends_at>=end))
            if shift is None:
                shift = Shift(photographer_id=p.id, starts_at=start, ends_at=end)
                db.add(shift); db.flush()
            booking=Booking(user_id=customer.id, photographer_id=p.id, service_id=s.id,
                        shift_id=shift.id, starts_at=start, ends_at=end, service_title=s.title,
                        photographer_name=p.full_name, branch_name=branch.name, address=branch.address,
                        price_rub=s.price_rub, record=SessionRecord(status=status, paid=offset<0, comment=""))
            db.add(booking)
        Path("demo-access.txt").write_text("Клиент: client@example.org\nФотограф: artist@example.org\nАдминистратор: admin@example.org\nПароль: "+password+"\n",encoding="utf-8")
        update_demo_services(db)
        db.commit()
        print("Три аккаунта созданы. Данные для входа находятся в photostudio_backend/demo-access.txt.")

if __name__ == "__main__":
    prepare()
