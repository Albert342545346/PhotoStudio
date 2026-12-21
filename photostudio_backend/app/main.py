from pathlib import Path
import os

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from fastapi.staticfiles import StaticFiles

from . import auth, catalog, schedule, aftercare
from .database import engine
from .models import Base

Base.metadata.create_all(engine)
app = FastAPI(title="Lumière Studio · API фотостудии", version="0.4.0")
origins = os.getenv(
    "CORS_ORIGINS", "http://localhost:5173,http://127.0.0.1:5173"
).split(",")
app.add_middleware(
    CORSMiddleware,
    allow_origins=[s.strip() for s in origins],
    allow_methods=["GET", "POST", "PUT", "DELETE"],
    allow_headers=["Authorization", "Content-Type"],
)


@app.get("/health")
def health():
    return {"status": "ok"}


for router in (auth.router, catalog.router, schedule.router, aftercare.router):
    app.include_router(router)

dist = Path(__file__).resolve().parents[2] / "photostudio_frontend" / "dist"
if (dist / "index.html").is_file():
    app.mount("/", StaticFiles(directory=dist, html=True), name="site")
