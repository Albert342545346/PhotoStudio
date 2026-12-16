# Создаёт БД photostudio в локальном PostgreSQL (если её нет) и заполняет её (db/init.sql).
# Запуск из корня проекта:  .\scripts\create-db.ps1 -Password "ваш_пароль_postgres"
# Другой порт:               .\scripts\create-db.ps1 -Port 5433 -Password "..."
param(
    [string]$PgHost = "localhost",
    [int]$Port = 5432,
    [string]$User = "postgres",
    [string]$Password = "postgres",
    [string]$Db = "photostudio"
)
$ErrorActionPreference = "Stop"
Set-Location (Join-Path $PSScriptRoot "..")
$env:PGPASSWORD = $Password
$env:PGCLIENTENCODING = "UTF8"

$psql = (Get-Command psql -ErrorAction SilentlyContinue).Source
if (-not $psql) {
    $psql = Get-ChildItem "C:\Program Files\PostgreSQL\*\bin\psql.exe" -ErrorAction SilentlyContinue |
        Sort-Object FullName -Descending | Select-Object -First 1 -ExpandProperty FullName
}
if (-not $psql) {
    throw "psql не найден. Установите PostgreSQL или создайте БД '$Db' вручную в pgAdmin (см. README)."
}

$exists = & $psql -h $PgHost -p $Port -U $User -d postgres -tAc "SELECT 1 FROM pg_database WHERE datname='$Db'"
if ($LASTEXITCODE -ne 0) { throw "Не удалось подключиться к PostgreSQL ($PgHost`:$Port). Проверьте порт и пароль." }
if ("$exists".Trim() -ne "1") {
    & $psql -h $PgHost -p $Port -U $User -d postgres -c "CREATE DATABASE $Db"
    if ($LASTEXITCODE -ne 0) { throw "Не удалось создать БД $Db" }
    Write-Host "БД $Db создана."
} else {
    Write-Host "БД $Db уже существует."
}
& $psql -h $PgHost -p $Port -U $User -d $Db -v ON_ERROR_STOP=1 -q -f "src/main/resources/db/init.sql"
if ($LASTEXITCODE -ne 0) { throw "Не удалось выполнить db/init.sql" }
Write-Host "Готово: таблицы созданы, тестовые данные добавлены (если БД была пустой)."
