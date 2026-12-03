#!/usr/bin/env bash
# Se ejecuta UNA vez, cuando el volumen de postgres está vacío.
# El orden real vive en /supabase/aplicar_sql.sh (misma fuente que aplicar_local.sh).
set -euo pipefail

export PGUSER="${PGUSER:-${POSTGRES_USER:-postgres}}"
export PGDATABASE="${PGDATABASE:-${POSTGRES_DB:-postgres}}"
# El servidor temporal del entrypoint escucha en el socket local del contenedor.
export PGHOST="${PGHOST:-/var/run/postgresql}"

echo "==> Initdb de AllinEdu: aplicando esquema y semillas"
bash /supabase/aplicar_sql.sh
echo "==> Initdb de AllinEdu terminado"
