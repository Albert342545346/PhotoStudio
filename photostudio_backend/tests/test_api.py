"""Stage 2 compatibility, catalog, scheduling and role boundaries on a disposable SQLite DB."""

import os
import tempfile
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timedelta, timezone
from pathlib import Path
from threading import Barrier

import pytest
from fastapi.testclient import TestClient
from sqlalchemy import create_engine, event, select
from sqlalchemy.orm import sessionmaker

# main creates any missing tables at startup. Never point it at a developer's DB during tests.
BOOT_DB = tempfile.TemporaryDirectory()
os.environ["DATABASE_URL"] = "sqlite:///" + str(Path(BOOT_DB.name) / "bootstrap.db")
os.environ["JWT_SECRET"] = "local-test-key-for-disposable-accounts-only-123"
from app.auth import password_hash
from app.database import get_db
from app.main import app
from app.models import Base, Booking, User

PWD = "password-for-stage-three"
HASH = password_hash.hash(PWD)
DAY = (datetime.now(timezone.utc).date() + timedelta(days=2)).isoformat()


@pytest.fixture
def system(tmp_path):
    engine = create_engine(
        "sqlite:///" + str(tmp_path / "test.db"),
        connect_args={"check_same_thread": False},
    )
    event.listen(engine, "connect", lambda c, _: c.execute("PRAGMA foreign_keys=ON"))
    Base.metadata.create_all(engine)
    sessions = sessionmaker(engine)

    def db():
        with sessions() as session:
            yield session

    app.dependency_overrides[get_db] = db
    with sessions.begin() as session:
        for name, role in [
            ("admin", "ADMIN"),
            ("client", "USER"),
            ("other", "USER"),
            ("artist", "USER"),
        ]:
            session.add(
                User(
                    email=f"{name}@example.org",
                    full_name=name,
                    password_hash=HASH,
                    role=role,
                )
            )
    with TestClient(app) as client:

        def headers(name):
            r = client.post(
                "/auth/login", json={"email": f"{name}@example.org", "password": PWD}
            )
            assert r.status_code == 200
            return {"Authorization": "Bearer " + r.json()["access_token"]}

        admin, user, other, artist = [
            headers(n) for n in ["admin", "client", "other", "artist"]
        ]
        branch = client.post(
            "/branches", headers=admin, json={"name": "Студия", "address": "Адрес"}
        ).json()["id"]
        uid = client.get("/auth/me", headers=artist).json()["id"]
        pid = client.post(
            "/photographers",
            headers=admin,
            json={"user_id": uid, "branch_id": branch, "bio": "Портреты"},
        ).json()["id"]
        sid = client.post(
            "/services",
            headers=admin,
            json={"title": "Портрет", "price_rub": 4900, "duration_minutes": 60},
        ).json()["id"]
        p = "/photographers/" + str(pid)
        assert (
            client.put(
                p + "/services", headers=admin, json={"service_ids": [sid]}
            ).status_code
            == 200
        )
        assert (
            client.post(
                p + "/shifts",
                headers=admin,
                json={"day": DAY, "start": "10:00", "end": "12:00"},
            ).status_code
            == 201
        )
        yield client, admin, user, other, artist, p, pid, sid, branch, sessions
    app.dependency_overrides.clear()
    engine.dispose()


def test_stage_two_auth(system):
    c, *_ = system
    data = {"full_name": "Новый клиент", "email": "new@example.org", "password": PWD}
    assert c.post("/auth/register", json={**data, "role": "ADMIN"}).status_code == 422
    assert c.post("/auth/register", json=data).json()["role"] == "USER"
    assert c.post("/auth/register", json=data).status_code == 409
    assert (
        c.post(
            "/auth/login", json={"email": data["email"], "password": "wrong"}
        ).status_code
        == 401
    )
    assert c.get("/auth/me").status_code == 401


def test_admin_permissions(system):
    c, a, u, _, artist, p, pid, sid, b, _ = system
    branch = {"name": "Название", "address": "Адрес"}
    prof = {"user_id": 2, "branch_id": b, "bio": ""}
    service = {"title": "Портрет", "price_rub": 100, "duration_minutes": 60}
    shift = {"day": DAY, "start": "13:00", "end": "14:00"}
    routes = [
        ("GET", "/admin/users", None),
        ("POST", "/branches", branch),
        ("PUT", f"/branches/{b}", branch),
        ("DELETE", f"/branches/{b}", None),
        ("POST", "/services", service),
        ("PUT", f"/services/{sid}", service),
        ("DELETE", f"/services/{sid}", None),
        ("POST", "/photographers", prof),
        ("PUT", p, {"branch_id": b, "bio": "changed"}),
        ("DELETE", p, None),
        ("PUT", p + "/services", {"service_ids": []}),
        ("GET", p + "/shifts", None),
        ("POST", p + "/shifts", shift),
        ("DELETE", p + "/shifts/1", None),
    ]
    for method, url, body in routes:
        for headers, code in [({}, 401), (u, 403), (artist, 403)]:
            r = c.request(method, url, headers=headers, json=body)
            assert r.status_code == code, (method, url, r.text)
    assert c.get("/admin/users", headers=a).status_code == 200


def test_portfolio_ownership(system):
    c, a, u, _, artist, p, pid, sid, b, _ = system
    item = {"image_url": "/images/portrait.webp", "caption": "Портрет"}
    assert c.post(p + "/portfolio", headers=u, json=item).status_code == 403
    photo = c.post(p + "/portfolio", headers=artist, json=item).json()
    assert c.get(p + "/portfolio").json()[0]["caption"] == "Портрет"
    second = c.post(
        "/photographers", headers=a, json={"user_id": 2, "branch_id": b}
    ).json()["id"]
    assert (
        c.post(
            f"/photographers/{second}/portfolio", headers=artist, json=item
        ).status_code
        == 403
    )
    assert (
        c.delete(p + "/portfolio/" + str(photo["id"]), headers=artist).status_code
        == 204
    )


def test_catalog_lifecycle_and_integrity(system):
    c, a, u, _, artist, p, pid, sid, b, _ = system
    assert (
        c.get("/photographers", params={"branch_id": b}).json()[0]["full_name"]
        == "artist"
    )
    assert (
        c.put(p, headers=a, json={"branch_id": b, "bio": "Новое описание"}).json()[
            "bio"
        ]
        == "Новое описание"
    )
    assert (
        c.put(
            f"/branches/{b}",
            headers=a,
            json={"name": "Обновлённый", "address": "Москва"},
        ).status_code
        == 200
    )
    assert c.delete(f"/branches/{b}", headers=a).status_code == 409
    assert (
        c.put(p + "/services", headers=a, json={"service_ids": [999]}).status_code
        == 404
    )
    assert c.get(p + "/services").json()[0]["id"] == sid
    assert (
        c.post(
            "/photographers", headers=a, json={"user_id": 1, "branch_id": b}
        ).status_code
        == 409
    )
    assert c.delete(p, headers=a).status_code == 204
    assert c.get("/auth/me", headers=artist).json()["role"] == "USER"
    assert c.delete(f"/branches/{b}", headers=a).status_code == 204


def test_booking_rules_and_history(system):
    c, a, u, other, _, p, pid, sid, b, _ = system
    params = {"day": DAY, "service_id": sid}
    times = c.get(p + "/availability", params=params).json()
    assert len(times) == 5  # From 10:00 to 11:00 inclusive, 15-minute starts.
    data = {"photographer_id": pid, "service_id": sid, "starts_at": times[0]}
    assert c.post("/bookings", json=data).status_code == 401
    assert (
        c.post(
            "/bookings", headers=u, json={**data, "starts_at": DAY + "T04:00:00Z"}
        ).status_code
        == 409
    )
    assert (
        c.post("/bookings", headers=u, json={**data, "service_id": 999}).status_code
        == 422
    )
    assert (
        c.post("/bookings", headers=u, json={**data, "user_id": 3}).status_code == 422
    )
    assert (
        c.post(
            "/bookings", headers=u, json={**data, "expected_price_rub": 2000}
        ).status_code
        == 409
    )
    first = c.post("/bookings", headers=u, json=data)
    assert first.status_code == 201
    assert c.get(p + "/availability", params=params).json() == [times[-1]]
    assert (
        c.post(
            "/bookings", headers=other, json={**data, "starts_at": times[1]}
        ).status_code
        == 409
    )
    assert c.get("/bookings/me", headers=other).json() == []
    assert (
        c.post(
            "/bookings", headers=other, json={**data, "starts_at": times[-1]}
        ).status_code
        == 201
    )
    assert (
        c.put(
            f"/services/{sid}",
            headers=a,
            json={"title": "Новое название", "price_rub": 5800, "duration_minutes": 30},
        ).status_code
        == 200
    )
    assert c.get("/bookings/me", headers=u).json()[0]["price_rub"] == 4900
    assert c.delete(p, headers=a).status_code == 409
    assert c.delete(p + "/shifts/1", headers=a).status_code == 409
    assert c.delete(f"/services/{sid}", headers=a).status_code == 409
    assert c.get(p + "/services").json()[0]["id"] == sid


@pytest.mark.parametrize("second_start", [0, 1], ids=["same-time", "overlap"])
def test_concurrent_booking(system, second_start):
    c, a, u, other, _, p, pid, sid, b, sessions = system
    times = c.get(p + "/availability", params={"day": DAY, "service_id": sid}).json()
    gate = Barrier(2)

    def book(args):
        headers, when = args
        gate.wait(timeout=10)
        return c.post(
            "/bookings",
            headers=headers,
            json={"photographer_id": pid, "service_id": sid, "starts_at": when},
        ).status_code

    with ThreadPoolExecutor(max_workers=2) as workers:
        codes = list(workers.map(book, [(u, times[0]), (other, times[second_start])]))
    assert sorted(codes) == [201, 409]
    with sessions() as db:
        assert len(db.scalars(select(Booking)).all()) == 1


def test_shift_validation(system):
    c, a, _, _, _, p, *_ = system
    for start, end, code in [
        ("11:00", "13:00", 409),
        ("12:00", "13:00", 201),
        ("14:00", "13:00", 422),
        ("08:07", "09:00", 422),
    ]:
        assert (
            c.post(
                p + "/shifts", headers=a, json={"day": DAY, "start": start, "end": end}
            ).status_code
            == code
        )
    assert c.delete(p + "/shifts/2", headers=a).status_code == 204


def test_customer_cannot_book_two_photographers_at_once(system):
    c, admin, client, other, artist, p, pid, sid, b, sessions = system
    other_id = c.get("/auth/me", headers=other).json()["id"]
    second = c.post(
        "/photographers", headers=admin, json={"user_id": other_id, "branch_id": b}
    ).json()["id"]
    second_path = "/photographers/" + str(second)
    assert (
        c.put(
            second_path + "/services", headers=admin, json={"service_ids": [sid]}
        ).status_code
        == 200
    )
    assert (
        c.post(
            second_path + "/shifts",
            headers=admin,
            json={"day": DAY, "start": "10:00", "end": "12:00"},
        ).status_code
        == 201
    )
    params = {"day": DAY, "service_id": sid}
    when = c.get(p + "/availability", params=params).json()[0]
    data = {"photographer_id": pid, "service_id": sid, "starts_at": when}
    assert c.post("/bookings", headers=client, json=data).status_code == 201
    assert (
        when
        not in c.get(
            second_path + "/availability", headers=client, params=params
        ).json()
    )
    assert when in c.get(second_path + "/availability", params=params).json()
    assert (
        c.post(
            "/bookings", headers=client, json={**data, "photographer_id": second}
        ).status_code
        == 409
    )


def teardown_module():
    from app.database import engine
    engine.dispose()
    BOOT_DB.cleanup()
