#!/usr/bin/env bash
# Печатает новый ключ JWT (Base64 от 32 случайных байт).
# Использование:  export JWT_SECRET="$(./scripts/gen-jwt-secret.sh)"
# Сохраните значение: при новом ключе ранее выданные токены перестанут действовать.
openssl rand -base64 32
