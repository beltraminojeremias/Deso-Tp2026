#!/usr/bin/env bash
# Levanta la base de datos del TP: crea la base, las tablas y carga los datos de prueba.
#
#   ./levantar_bd.sh              crea la base diseno_1, el esquema y el seed
#   ./levantar_bd.sh --recrear    borra la base y la vuelve a crear desde cero
#   ./levantar_bd.sh --sin-datos  solo crea las tablas, sin el seed
#
# Conexión (variables de entorno opcionales): DB_NAME (diseno_1), DB_USER (postgres),
# DB_HOST (localhost), DB_PORT (5432). La contraseña se toma de PGPASSWORD, de DB_PASSWORD
# (la misma variable que usa el backend) o de ~/.pgpass; si no hay ninguna, se pide.
set -euo pipefail

CARPETA="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BASE="${DB_NAME:-diseno_1}"
USUARIO="${DB_USER:-postgres}"
SERVIDOR="${DB_HOST:-localhost}"
PUERTO="${DB_PORT:-5432}"
RECREAR=false
SIN_DATOS=false

for arg in "$@"; do
  case "$arg" in
    --recrear) RECREAR=true ;;
    --sin-datos) SIN_DATOS=true ;;
    -h|--help) sed -n '2,10p' "$0"; exit 0 ;;
    *) echo "Opción desconocida: $arg" >&2; exit 1 ;;
  esac
done

paso() { printf '\033[36m==> %s\033[0m\n' "$1"; }
error() { printf '\033[31mERROR: %s\033[0m\n' "$1" >&2; exit 1; }

command -v psql >/dev/null 2>&1 || error "No se encontró psql. Instalá el cliente de PostgreSQL o agregalo al PATH."

if [[ -z "${PGPASSWORD:-}" ]]; then
  if [[ -n "${DB_PASSWORD:-}" ]]; then
    export PGPASSWORD="$DB_PASSWORD"
  elif [[ ! -f "${PGPASSFILE:-$HOME/.pgpass}" && ! -f "${APPDATA:-/nonexistent}/postgresql/pgpass.conf" ]]; then
    read -r -s -p "Contraseña del usuario '$USUARIO' de PostgreSQL: " PGPASSWORD; echo
    export PGPASSWORD
  fi
fi
# Los scripts .sql están en UTF-8 (acentos y eñes del seed).
export PGCLIENTENCODING=UTF8

psql_en() {
  local base="$1"; shift
  psql -h "$SERVIDOR" -p "$PUERTO" -U "$USUARIO" -w -v ON_ERROR_STOP=1 -q -d "$base" "$@"
}

paso "Conectando a PostgreSQL en $SERVIDOR:$PUERTO como '$USUARIO'"
EXISTE="$(psql_en postgres -tAc "SELECT 1 FROM pg_database WHERE datname = '$BASE'")" \
  || error "No se pudo conectar. Revisá que PostgreSQL esté iniciado y la contraseña."

if [[ "$EXISTE" == "1" && "$RECREAR" == true ]]; then
  paso "Borrando la base '$BASE' (--recrear)"
  psql_en postgres -c "DROP DATABASE \"$BASE\" WITH (FORCE)"
  EXISTE=""
fi

if [[ "$EXISTE" == "1" ]]; then
  TIENE_TABLAS="$(psql_en "$BASE" -tAc "SELECT 1 FROM information_schema.tables WHERE table_schema = 'public' AND table_name = 'candidato'")"
  [[ "$TIENE_TABLAS" == "1" ]] && error "La base '$BASE' ya tiene tablas. Para empezar de cero ejecutá: ./levantar_bd.sh --recrear"
  paso "La base '$BASE' ya existe y está vacía"
else
  paso "Creando la base '$BASE'"
  psql_en postgres -c "CREATE DATABASE \"$BASE\" ENCODING 'UTF8' TEMPLATE template0"
fi

paso "Creando tablas, índices y claves (crear_esquema.sql)"
psql_en "$BASE" -f "$CARPETA/crear_esquema.sql" >/dev/null

if [[ "$SIN_DATOS" == true ]]; then
  paso "Se omiten los datos de prueba (--sin-datos)"
else
  paso "Cargando datos de prueba (datos_prueba.sql)"
  psql_en "$BASE" -f "$CARPETA/datos_prueba.sql" >/dev/null
fi

printf '\n\033[32mBase %s lista.\033[0m\n' "$BASE"
[[ "$SIN_DATOS" == true ]] || echo "Consultor: ADMIN / Candidato123   ·   Candidatos: DNI 38123456 / Candidato123"
echo "Siguiente paso: levantar el backend (ver README, sección 3)."
