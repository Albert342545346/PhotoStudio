import os
import secrets
import tempfile
from datetime import datetime, timedelta, timezone
from typing import Annotated

import jwt
from fastapi import APIRouter, Depends, HTTPException
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from pwdlib import PasswordHash
from sqlalchemy import select

from .database import DB, ROOT, commit
from .models import User
from .schemas import Login, Token, UserCreate, UserOut


def signing_key():
    configured = os.getenv("JWT_SECRET", "").strip()
    if configured and configured not in {
        "development-only-change-me",
        "replace-with-a-long-random-secret",
    }:
        if len(configured.encode()) < 32:
            raise RuntimeError("JWT_SECRET должен содержать минимум 32 байта.")
        return configured
    path = ROOT / ".jwt-key"
    if not path.exists():
        with tempfile.NamedTemporaryFile(dir=ROOT, delete=False) as temp:
            temp.write(secrets.token_urlsafe(48).encode())
        try:
            if os.name == "nt":
                os.rename(temp.name, path)
            else:
                os.link(temp.name, path)
        except FileExistsError:
            pass
        finally:
            if os.path.exists(temp.name):
                os.unlink(temp.name)
    return path.read_text().strip()


JWT_SECRET = signing_key()
password_hash = PasswordHash.recommended()
security = HTTPBearer(auto_error=False)
router = APIRouter(prefix="/auth", tags=["Аккаунт"])


def current_user(
    credentials: Annotated[HTTPAuthorizationCredentials | None, Depends(security)],
    db: DB,
):
    denied = HTTPException(
        401, "Войдите в аккаунт.", headers={"WWW-Authenticate": "Bearer"}
    )
    if not credentials:
        raise denied
    try:
        claims = jwt.decode(
            credentials.credentials,
            JWT_SECRET,
            algorithms=["HS256"],
            options={"require": ["sub", "exp"]},
        )
        user_id = int(claims["sub"])
    except (jwt.PyJWTError, TypeError, ValueError):
        raise denied
    user = db.get(User, user_id)
    if user is None:
        raise denied
    return user


def optional_user(
    credentials: Annotated[HTTPAuthorizationCredentials | None, Depends(security)],
    db: DB,
):
    return current_user(credentials, db) if credentials else None


CurrentUser = Annotated[User, Depends(current_user)]
OptionalUser = Annotated[User | None, Depends(optional_user)]


def admin(user: CurrentUser):
    if user.role != "ADMIN":
        raise HTTPException(403, "Действие доступно только администратору.")
    return user


Admin = Annotated[User, Depends(admin)]


@router.post("/register", response_model=UserOut, status_code=201)
def register(data: UserCreate, db: DB):
    if db.scalar(select(User).where(User.email == data.email.lower())):
        raise HTTPException(409, "Эта почта уже зарегистрирована.")
    user = User(
        email=data.email.lower(),
        full_name=data.full_name,
        password_hash=password_hash.hash(data.password),
        role="USER",
    )
    db.add(user)
    commit(db)
    return user


@router.post("/login", response_model=Token)
def login(data: Login, db: DB):
    user = db.scalar(select(User).where(User.email == data.email.lower()))
    if not user or not password_hash.verify(data.password, user.password_hash):
        raise HTTPException(401, "Проверьте почту и пароль.")
    token = jwt.encode(
        {"sub": str(user.id), "exp": datetime.now(timezone.utc) + timedelta(hours=2)},
        JWT_SECRET,
        algorithm="HS256",
    )
    return Token(access_token=token)


@router.get("/me", response_model=UserOut)
def me(user: CurrentUser):
    return user
