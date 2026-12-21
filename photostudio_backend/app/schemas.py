from datetime import date, datetime, timezone
from typing import Annotated
from pydantic import (
    BaseModel,
    ConfigDict,
    EmailStr,
    Field,
    StringConstraints,
    field_validator,
)


class Input(BaseModel):
    model_config = ConfigDict(extra="forbid")


Name = Annotated[
    str, StringConstraints(strip_whitespace=True, min_length=1, max_length=120)
]
Address = Annotated[
    str, StringConstraints(strip_whitespace=True, min_length=1, max_length=255)
]


class UserCreate(Input):
    email: EmailStr
    full_name: Annotated[
        str, StringConstraints(strip_whitespace=True, min_length=2, max_length=150)
    ]
    password: str = Field(min_length=8, max_length=256)


class UserOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)
    id: int
    email: EmailStr
    full_name: str
    role: str


class Login(BaseModel):
    email: EmailStr
    password: str


class Token(BaseModel):
    access_token: str
    token_type: str = "bearer"


class BranchIn(Input):
    name: Name
    address: Address


class BranchOut(BaseModel):
    name: str
    address: str
    model_config = ConfigDict(from_attributes=True)
    id: int


class PhotographerIn(Input):
    user_id: int
    branch_id: int
    bio: str = Field(default="", max_length=1000)


class PhotographerOut(PhotographerIn):
    full_name: str
    cover_url: str | None = None
    cover_caption: str = ""
    model_config = ConfigDict(from_attributes=True)
    id: int


class PortfolioIn(Input):
    image_url: str = Field(max_length=500)
    caption: str = Field(default="", max_length=255)

    @field_validator("image_url")
    @classmethod
    def image_path(cls, value):
        from urllib.parse import urlsplit

        if value.startswith("/images/") and ".." not in value and chr(92) not in value:
            return value
        parts = urlsplit(value)
        if parts.scheme == "https" and parts.hostname and not parts.username:
            return value
        raise ValueError("Укажите HTTPS-ссылку или путь /images/…")


class PortfolioOut(BaseModel):
    image_url: str
    caption: str
    model_config = ConfigDict(from_attributes=True)
    id: int
    photographer_id: int


class ServiceIn(Input):
    title: Name
    price_rub: int = Field(ge=0)
    duration_minutes: int = Field(gt=0, le=1440)


class ServiceOut(BaseModel):
    title: str
    price_rub: int
    duration_minutes: int
    model_config = ConfigDict(from_attributes=True)
    id: int


class ProfileEdit(Input):
    branch_id: int
    bio: str = Field(default="", max_length=1000)


class Assignment(Input):
    service_ids: list[int] = Field(max_length=200)


class ShiftIn(Input):
    day: date
    start: str = Field(pattern=r"^(?:[01]\d|2[0-3]):[0-5]\d$")
    end: str = Field(pattern=r"^(?:[01]\d|2[0-3]):[0-5]\d$")


class BookingIn(Input):
    expected_price_rub: int | None = Field(default=None, ge=0)
    expected_duration_minutes: int | None = Field(default=None, gt=0)
    photographer_id: int
    service_id: int
    starts_at: datetime

    @field_validator("starts_at")
    @classmethod
    def with_offset(cls, value):
        if value.tzinfo is None:
            raise ValueError("Укажите часовой пояс")
        return value.astimezone(timezone.utc).replace(tzinfo=None)
