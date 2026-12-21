import os
from getpass import getpass
from pydantic import EmailStr, TypeAdapter
from sqlalchemy import select
from app.auth import password_hash
from app.database import engine, SessionLocal
from app.models import Base, User


def main():
    Base.metadata.create_all(engine)
    email = str(
        TypeAdapter(EmailStr).validate_python(
            os.getenv("ADMIN_EMAIL") or input("Почта администратора: ")
        )
    ).lower()
    password = os.getenv("ADMIN_PASSWORD") or getpass(
        "Пароль (от 12 символов, ввод скрыт): "
    )
    if len(password) < 12:
        raise SystemExit("Нужно минимум 12 символов.")
    with SessionLocal() as db:
        if db.scalar(select(User.id).where(User.email == email)):
            raise SystemExit(
                "Почта уже занята. Выберите отдельный адрес для администратора."
            )
        db.add(
            User(
                email=email,
                full_name="Администратор",
                password_hash=password_hash.hash(password),
                role="ADMIN",
            )
        )
        db.commit()
    print("Администратор создан.")


if __name__ == "__main__":
    main()
