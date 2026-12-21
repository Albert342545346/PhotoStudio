from datetime import datetime
from sqlalchemy import DateTime, ForeignKey, String, UniqueConstraint
from sqlalchemy.orm import DeclarativeBase, Mapped, mapped_column, relationship


class Base(DeclarativeBase):
    pass


class User(Base):
    __tablename__ = "users"
    id: Mapped[int] = mapped_column(primary_key=True)
    email: Mapped[str] = mapped_column(String(255), unique=True, index=True)
    full_name: Mapped[str] = mapped_column(String(150))
    password_hash: Mapped[str] = mapped_column(String(255))
    role: Mapped[str] = mapped_column(String(20), default="USER")


class Branch(Base):
    __tablename__ = "branches"
    id: Mapped[int] = mapped_column(primary_key=True)
    name: Mapped[str] = mapped_column(String(120))
    address: Mapped[str] = mapped_column(String(255))


class Photographer(Base):
    __tablename__ = "photographers"
    id: Mapped[int] = mapped_column(primary_key=True)
    user_id: Mapped[int] = mapped_column(ForeignKey("users.id"), unique=True)
    branch_id: Mapped[int] = mapped_column(ForeignKey("branches.id"))
    bio: Mapped[str] = mapped_column(String(1000), default="")
    user: Mapped[User] = relationship()

    @property
    def full_name(self):
        return self.user.full_name


class Portfolio(Base):
    __tablename__ = "portfolio"
    id: Mapped[int] = mapped_column(primary_key=True)
    photographer_id: Mapped[int] = mapped_column(ForeignKey("photographers.id"))
    image_url: Mapped[str] = mapped_column(String(500))
    caption: Mapped[str] = mapped_column(String(255), default="")


class Service(Base):
    __tablename__ = "services"
    id: Mapped[int] = mapped_column(primary_key=True)
    title: Mapped[str] = mapped_column(String(120))
    price_rub: Mapped[int]
    duration_minutes: Mapped[int]


class PhotographerService(Base):
    __tablename__ = "photographer_services"
    photographer_id: Mapped[int] = mapped_column(
        ForeignKey("photographers.id"), primary_key=True
    )
    service_id: Mapped[int] = mapped_column(ForeignKey("services.id"), primary_key=True)


class Shift(Base):
    __tablename__ = "shifts"
    id: Mapped[int] = mapped_column(primary_key=True)
    photographer_id: Mapped[int] = mapped_column(
        ForeignKey("photographers.id"), index=True
    )
    starts_at: Mapped[datetime] = mapped_column(DateTime)
    ends_at: Mapped[datetime] = mapped_column(DateTime)


class Booking(Base):
    __tablename__ = "bookings"
    __table_args__ = (UniqueConstraint("photographer_id", "starts_at"),)
    id: Mapped[int] = mapped_column(primary_key=True)
    user_id: Mapped[int] = mapped_column(ForeignKey("users.id"), index=True)
    photographer_id: Mapped[int] = mapped_column(
        ForeignKey("photographers.id"), index=True
    )
    service_id: Mapped[int] = mapped_column(ForeignKey("services.id"))
    shift_id: Mapped[int] = mapped_column(ForeignKey("shifts.id"))
    starts_at: Mapped[datetime] = mapped_column(DateTime)
    ends_at: Mapped[datetime] = mapped_column(DateTime)
    service_title: Mapped[str] = mapped_column(String(120))
    photographer_name: Mapped[str] = mapped_column(String(150))
    branch_name: Mapped[str] = mapped_column(String(120))
    address: Mapped[str] = mapped_column(String(255))
    price_rub: Mapped[int]

    customer: Mapped[User] = relationship()
    record: Mapped["SessionRecord | None"] = relationship()


class SessionRecord(Base):
    __tablename__ = "booking_records"
    booking_id: Mapped[int] = mapped_column(ForeignKey("bookings.id"), primary_key=True)
    status: Mapped[str] = mapped_column(String(16), default="reserved")
    paid: Mapped[bool] = mapped_column(default=False)
    score: Mapped[int | None]
    comment: Mapped[str] = mapped_column(String(800), default="")


class BookingMessage(Base):
    __tablename__ = "booking_messages"
    id: Mapped[int] = mapped_column(primary_key=True)
    booking_id: Mapped[int] = mapped_column(ForeignKey("bookings.id"), index=True)
    author_id: Mapped[int] = mapped_column(ForeignKey("users.id"))
    author_role: Mapped[str] = mapped_column(String(20))
    text: Mapped[str] = mapped_column(String(1000))
    created_at: Mapped[datetime] = mapped_column(DateTime)
    author: Mapped[User] = relationship()
