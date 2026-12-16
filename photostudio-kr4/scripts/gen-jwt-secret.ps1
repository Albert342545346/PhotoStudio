# Генерация ключа JWT (Base64 от 32 случайных байт) и установка JWT_SECRET в текущем окне PowerShell.
# Запуск:  . .\scripts\gen-jwt-secret.ps1     (точка в начале нужна, чтобы переменная осталась в сессии)
# Сохраните выведенное значение: при новом ключе ранее выданные токены перестанут действовать.
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
$rng.Dispose()
Write-Host "JWT_SECRET установлен в этом окне. Значение (сохраните для следующих запусков):"
$env:JWT_SECRET
