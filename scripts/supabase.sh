#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
if [[ -z ${FINTRACK_DB_HOST:-} ]]; then
  read -rp "Host do Session pooler (sem porta): " FINTRACK_DB_HOST
fi
if [[ ! $FINTRACK_DB_HOST =~ ^[a-z0-9-]+\.pooler\.supabase\.com$ ]]; then
  echo "Confira o host em Connect > Session pooler." >&2
  exit 1
fi
if [[ -z ${FINTRACK_PROJECT_REF:-} ]]; then
  read -rp "Referência do projeto (após postgres.): " FINTRACK_PROJECT_REF
fi
[[ $FINTRACK_PROJECT_REF =~ ^[a-z0-9]+$ ]] || { echo "Referência inválida." >&2; exit 1; }
if [[ -z ${FINTRACK_DB_PASSWORD:-} ]]; then
  read -rsp "Senha de fintrack_app gerada pelo SQL: " FINTRACK_DB_PASSWORD
  echo
fi
: "${FINTRACK_DB_PASSWORD:?Senha obrigatória}"
export FINTRACK_DB_PASSWORD
export FINTRACK_DB_USER="fintrack_app.$FINTRACK_PROJECT_REF"
if [[ ${1:-} == --verificar ]]; then
  export PGPASSWORD="$FINTRACK_DB_PASSWORD"
  exec docker run --rm -i -e PGPASSWORD -e PGSSLMODE=require \
    postgres:17-bookworm psql -v ON_ERROR_STOP=1 -X -w -h "$FINTRACK_DB_HOST" -p 5432 \
    -U "$FINTRACK_DB_USER" -d postgres < scripts/verificar-supabase.sql
fi
export FINTRACK_DB_URL="jdbc:postgresql://$FINTRACK_DB_HOST:5432/postgres?sslmode=require"
export SPRING_DATASOURCE_HIKARI_SCHEMA=fintrack
export SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE=3
exec docker run --rm -i -p 127.0.0.1:8080:8080 \
  -v "$PWD:/app" -v fintrack-maven:/root/.m2 -w /app \
  -e SERVER_ADDRESS=0.0.0.0 -e FINTRACK_DB_USER -e FINTRACK_DB_PASSWORD \
  -e FINTRACK_DB_URL -e SPRING_DATASOURCE_HIKARI_SCHEMA \
  -e SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE \
  maven:3.9-eclipse-temurin-21 mvn spring-boot:run
