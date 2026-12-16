#!/usr/bin/env bash
# Создаёт БД photostudio в локальном PostgreSQL (если её нет) и заполняет её (db/init.sql).
# Запуск из корня проекта:  PGPASSWORD=ваш_пароль ./scripts/create-db.sh
# Переменные: PGHOST (localhost), PGPORT (5432), PGUSER (postgres), PGPASSWORD (postgres), DB_NAME (photostudio)
set -e
cd "$(dirname "$0")/.."
export PGHOST="${PGHOST:-localhost}" PGPORT="${PGPORT:-5432}" PGUSER="${PGUSER:-postgres}" PGPASSWORD="${PGPASSWORD:-postgres}"
DB="${DB_NAME:-photostudio}"
command -v psql >/dev/null || { echo "psql не найден: установите PostgreSQL или создайте БД вручную (см. README)"; exit 1; }
if [ "$(psql -d postgres -tAc "SELECT 1 FROM pg_database WHERE datname='$DB'")" != "1" ]; then
  psql -d postgres -c "CREATE DATABASE $DB"
  echo "БД $DB создана."
else
  echo "БД $DB уже существует."
fi
psql -d "$DB" -v ON_ERROR_STOP=1 -q -f src/main/resources/db/init.sql
echo "Готово: таблицы созданы, тестовые данные добавлены (если БД была пустой)."
