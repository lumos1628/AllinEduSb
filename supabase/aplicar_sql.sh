#!/usr/bin/env bash
# ÚNICA fuente de verdad del orden de la base: esquema extensions, migraciones y
# semillas. Lo usan aplicar_local.sh y el initdb del contenedor postgres del compose.
#
# La conexión se toma de las variables estándar de libpq (PGHOST, PGPORT, PGUSER,
# PGDATABASE, PGPASSWORD). Si no vienen, psql usa el socket local y el usuario actual.
#
# Los parámetros de la demo vienen en variables ALLINEDU_DEMO_*; la contraseña es
# obligatoria (la semilla no contiene credenciales).
set -euo pipefail

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

: "${PGUSER:=postgres}"
: "${PGDATABASE:=postgres}"
export PGUSER PGDATABASE

if [[ -z "${ALLINEDU_DEMO_PASSWORD:-}" ]]; then
  echo "Falta ALLINEDU_DEMO_PASSWORD: defínela en el entorno (o en el .env del compose)." >&2
  exit 1
fi

paso() { printf '\n\033[1;33m==> %s\033[0m\n' "$*"; }

PSQL=(psql -v ON_ERROR_STOP=1 -q)

paso "Esquema extensions (lo crea Supabase; en un Postgres limpio hay que crearlo)"
"${PSQL[@]}" -c 'create schema if not exists extensions;'

paso "Migraciones"
for archivo in "$RAIZ"/migrations/*.sql; do
  printf '    %s\n' "$(basename "$archivo")"
  "${PSQL[@]}" -f "$archivo"
done

paso "Semillas"
for archivo in seed.sql seed_primaria.sql seed_unidad_feria.sql; do
  printf '    %s\n' "$archivo"
  "${PSQL[@]}" -f "$RAIZ/$archivo"
done

# Escenario de testeo (4.º A y 4.º C). Los correos se pasan como variables de psql.
printf '    %s\n' "seed_testeo.sql"
"${PSQL[@]}" -v usuario_a="${TESTEO_USUARIO_A:-testeo.a}" \
  -v usuario_c="${TESTEO_USUARIO_C:-testeo.c}" -f "$RAIZ/seed_testeo.sql"

# Completa el documento de la unidad de la feria en 4.º A, B y C.
printf '    %s\n' "seed_documento_unidad.sql"
"${PSQL[@]}" -f "$RAIZ/seed_documento_unidad.sql"

# Docente modelo de 5.º A con su unidad completa hasta hoy.
printf '    %s\n' "seed_docente_modelo.sql"
"${PSQL[@]}" -f "$RAIZ/seed_docente_modelo.sql"

paso "Base lista"
