"""Integration check against the actual ASGI app and isolated demo data; no network required."""
import asyncio
import json
import os
import sys
import tempfile
from pathlib import Path
from urllib.parse import urlsplit

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT))


async def request(app, method, url, token=None, body=None, expected=200):
    parts = urlsplit(url)
    data = json.dumps(body).encode() if body is not None else b""
    headers = [(b"content-type", b"application/json")]
    if token:
        headers.append((b"authorization", ("Bearer " + token).encode()))
    scope = dict(type="http", asgi={"version":"3.0","spec_version":"2.4"}, http_version="1.1",
                 method=method, scheme="http", path=parts.path, raw_path=parts.path.encode(),
                 query_string=parts.query.encode(), headers=headers, server=("test",80), client=("local",1),root_path="")
    events = []
    async def send(event):
        events.append(event)
    async def receive():
        return {"type":"http.request","body":data,"more_body":False}
    await app(scope, receive, send)
    result = b"".join(event.get("body",b"") for event in events)
    assert events[0]["status"] == expected, (method,url,events[0]["status"],result[:500])
    if result:
        try:
            return json.loads(result)
        except (ValueError,UnicodeDecodeError):
            return result


async def run(app):
    from datetime import datetime, timedelta
    from app.schedule import MOSCOW
    async def api(*args, **kw):
        return await request(app,*args,**kw)
    password=Path("demo-access.txt").read_text(encoding="utf8").splitlines()[-1].split(": ",1)[1]
    tokens={}
    for role in ["admin","artist","client"]:
        tokens[role]=(await api("POST","/auth/login",body={"email":role+"@example.org","password":password}))["access_token"]
    client,artist,admin=[tokens[k] for k in ("client","artist","admin")]
    # These requests match the Kotlin client's sign-in, catalog, service, slot and booking flow.
    people=await api("GET","/photographers",client)
    person=people[0]["id"]
    service=(await api("GET",f"/photographers/{person}/services",client))[0]
    catalogs = [await api("GET", f"/photographers/{p['id']}/services") for p in people]
    assert [[s["title"] for s in catalog] for catalog in catalogs] == [
        ["Портретная съёмка"], ["История для двоих"], ["Предметная съёмка"]]
    day=(datetime.now(MOSCOW).date()+timedelta(days=1)).isoformat()
    slot=(await api("GET",f"/photographers/{person}/availability?service_id={service['id']}&day={day}",client))[0]
    body=dict(photographer_id=person,service_id=service["id"],starts_at=slot,
              expected_duration_minutes=service["duration_minutes"],expected_price_rub=service["price_rub"])
    await api("POST","/bookings",client,{**body, "service_id":catalogs[1][0]["id"]},422)
    booking=await api("POST","/bookings",client,body,201)
    await api("POST","/bookings",client,body,409)
    mine=await api("GET","/desk/bookings",client)
    assert len(mine)==4
    base="/desk/bookings/"+str(booking["id"])
    thread = base + "/messages"
    for token, message in [(client, "Что взять?"), (artist, "Светлую рубашку."), (admin, "Зал готов.")]:
        await api("POST", thread, token, {"text": message}, 201)
    for token in (client, artist, admin):
        history = await api("GET", thread, token)
        assert [m["role"] for m in history] == ["USER", "PHOTOGRAPHER", "ADMIN"]
    different = next(b for b in mine if b["id"] != booking["id"])
    assert await api("GET", f"/desk/bookings/{different['id']}/messages", client) == []
    await api("POST", thread, client, {"text":"   "}, 422)
    await api("GET", thread, expected=401)
    for outsider in ["visitor","secondartist"]:
        credentials = {"email":outsider+"@example.org", "password":"unrelated-account"}
        user = await api("POST", "/auth/register", body={**credentials, "full_name":outsider}, expected=201)
        if outsider == "secondartist":
            await api("POST", "/photographers", admin, {"user_id":user["id"], "branch_id":people[0]["branch_id"], "bio":""}, 201)
        token = (await api("POST", "/auth/login", body=credentials))["access_token"]
        await api("GET", thread, token, expected=404)
        await api("POST", thread, token, {"text":"Сообщение"}, 404)
    for _ in range(2):
        assert (await api("POST",base+"/payment",client))["paid"]
    await api("POST",base+"/payment",artist,expected=404)
    await api("GET","/desk/bookings?scope=studio",client,expected=403)
    await api("PUT",base+"/status",client,{"status":"confirmed"},403)
    assert (await api("PUT",base+"/status",artist,{"status":"confirmed"}))["status"]=="confirmed"
    await api("PUT",base+"/status",admin,{"status":"completed"},409)
    await api("POST",base+"/review",client,{"text":"Рано","score":5},409)
    await api("GET","/desk/bookings",expected=401)
    completed=next(b for b in mine if b["status"]=="completed")
    review="/desk/bookings/"+str(completed["id"])+"/review"
    await api("POST",review,client,{"text":"Хороший свет","score":6},422)
    await api("POST",review,admin,{"text":"Чужой отзыв","score":4},404)
    await api("POST",review,client,{"text":"Хороший свет","score":5},201)
    await api("POST",review,client,{"text":"Повтор","score":5},409)
    other=next(b for b in mine if b["status"]=="confirmed")
    prefix="/desk/bookings/"+str(other["id"])
    await api("PUT",prefix+"/status",artist,{"status":"completed"})
    await api("POST",prefix+"/review",client,{"text":"Всё вовремя","score":4},201)
    rating=await api("GET",f"/photographers/{person}/reviews")
    assert rating["count"]==2 and rating["average"]==4.5
    assert len(await api("GET","/desk/bookings?scope=studio",admin))==4
    assert len(await api("GET","/desk/bookings?scope=studio",artist))==4
    for path in ("/","/studio/","/studio/desk.css","/studio/desk.js","/studio/rating.js","/docs"):
        assert await api("GET",path)
    schema=await api("GET","/openapi.json")
    assert schema["info"]["version"]=="0.4.0"
    assert "/desk/bookings/{key}/review" in schema["paths"]
    print("OK · каталог, запись, коллизия, оплата, роли, статусы, отзывы, рейтинг, сайт и OpenAPI")

if __name__ == "__main__":
    with tempfile.TemporaryDirectory() as temp:
        previous=Path.cwd()
        os.chdir(temp)
        os.environ["DATABASE_URL"]="sqlite:///"+str(Path(temp)/"check.db")
        os.environ["JWT_SECRET"]="isolated-stage-four-integration-check-only"
        from demo_stage4 import prepare
        from app.main import app
        from app.database import engine
        try:
            prepare()
            asyncio.run(run(app))
        finally:
            engine.dispose()
            os.chdir(previous)
