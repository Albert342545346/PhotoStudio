"""Local launcher for the packaged frontend and API, Windows / Linux / macOS."""

import argparse
import hashlib
import os
from pathlib import Path
import subprocess
import sys
import venv

ROOT = Path(__file__).resolve().parent
BACKEND = ROOT / "photostudio_backend"
# Windows virtual environments belong to one specific Python interpreter.
ENV = BACKEND / (f".venv{sys.version_info.major}{sys.version_info.minor}" if os.name == "nt" else ".venv")
PYTHON = ENV / ("Scripts/python.exe" if os.name == "nt" else "bin/python")


def run(*args):
    subprocess.run([str(PYTHON), *args], cwd=BACKEND, check=True)


def main():
    parser = argparse.ArgumentParser(description="Lumière Studio")
    parser.add_argument(
        "action",
        choices=["serve", "demo", "admin", "refresh", "test"],
        default="serve",
        nargs="?",
    )
    args = parser.parse_args()
    if sys.version_info < (3, 10):
        raise SystemExit("Нужен Python 3.10 или новее.")
    if os.name == "nt" and sys.version_info[:2] >= (3, 15):
        raise SystemExit("Для этой сборки на Windows используйте Python 3.12: py -3.12 start.py " + args.action)
    if not PYTHON.exists():
        print("Создаём виртуальное окружение…", flush=True)
        venv.EnvBuilder(with_pip=True).create(ENV)
    requirements = (
        "requirements-dev.txt" if args.action == "test" else "requirements.txt"
    )
    fingerprint = hashlib.sha256(
        (BACKEND / requirements).read_bytes()
        + (BACKEND / "requirements.txt").read_bytes()
    ).hexdigest()
    stamp = ENV / (requirements + ".sha256")
    if not stamp.exists() or stamp.read_text().strip() != fingerprint:
        run("-m", "pip", "install", "-r", requirements)
        stamp.write_text(fingerprint)
    if args.action == "test":
        run("-m", "pytest", "-q")
        run("tests/stage4_flow.py")
    elif args.action == "admin":
        run("seed_admin.py")
    elif args.action == "refresh":
        run("seed_demo.py", "--refresh")
    else:
        if not (ROOT / "photostudio_frontend/dist/index.html").exists():
            raise SystemExit(
                "Сначала соберите интерфейс: в photostudio_frontend выполните npm ci и npm run build."
            )
        if args.action == "demo":
            os.environ["DATABASE_URL"] = "sqlite:///" + str(BACKEND / "stage4-demo.db")
            run("demo_stage4.py")
        else:
            run("seed_demo.py")
        print(
            "Сайт: http://127.0.0.1:8000   •   API: http://127.0.0.1:8000/docs",
            flush=True,
        )
        run("-m", "uvicorn", "app.main:app", "--http", "h11", "--host", "127.0.0.1", "--port", "8000")


if __name__ == "__main__":
    try:
        main()
    except KeyboardInterrupt:
        pass
    except subprocess.CalledProcessError as error:
        sys.exit(error.returncode)
