import os
from pathlib import Path

from dotenv import load_dotenv
from fastapi import Depends, HTTPException
from sqlalchemy import create_engine, event
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session, sessionmaker
from typing import Annotated

ROOT = Path(__file__).resolve().parents[1]
load_dotenv(ROOT / ".env")
DATABASE_URL = os.getenv("DATABASE_URL") or f"sqlite:///{ROOT / 'photostudio.db'}"
sqlite = DATABASE_URL.startswith("sqlite")
engine = create_engine(
    DATABASE_URL,
    connect_args={"check_same_thread": False, "timeout": 20} if sqlite else {},
)
if sqlite:

    @event.listens_for(engine, "connect")
    def foreign_keys(connection, _):
        connection.execute("PRAGMA foreign_keys=ON")


SessionLocal = sessionmaker(bind=engine)


def get_db():
    with SessionLocal() as db:
        yield db


DB = Annotated[Session, Depends(get_db)]


def commit(db):
    try:
        db.commit()
    except IntegrityError as exc:
        db.rollback()
        raise HTTPException(
            409, "Данные уже существуют или используются в другой записи."
        ) from exc


def get(db, model, key):
    item = db.get(model, key)
    if item is None:
        raise HTTPException(404, "Запись не найдена.")
    return item
