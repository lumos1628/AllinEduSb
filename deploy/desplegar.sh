#!/usr/bin/env bash
# Construye las imágenes en la laptop y las sube al VPS (el VPS no compila: con 2 GB, Gradle no alcanza).
#   deploy/desplegar.sh                 → todos los servicios que existan
#   deploy/desplegar.sh backend web     → solo esos
set -euo pipefail
VPS="${VPS:-gabriel@149.34.50.144}"
DOMINIO="${DOMINIO:-allinedu.149.34.50.144.nip.io}"
RAIZ="$(cd "$(dirname "$0")/.." && pwd)"
cd "$RAIZ"

if [ $# -gt 0 ]; then SERVICIOS=("$@"); else
    SERVICIOS=(backend llm-gateway web)
    [ -d mascota ] && SERVICIOS+=(mascota)
fi
IMAGENES=(); for s in "${SERVICIOS[@]}"; do IMAGENES+=("allinedu-$s:latest"); done

# La mascota está en el perfil "mascota" del compose: hay que activarlo para construirla.
if [[ " ${SERVICIOS[*]} " == *" mascota "* ]]; then export COMPOSE_PROFILES=mascota; fi
echo "== 1. Construir en la laptop: ${SERVICIOS[*]}"
docker compose build "${SERVICIOS[@]}"

echo "== 2. Copiar compose, Caddyfile y migraciones al VPS"
tar -czf - supabase/migrations supabase/*.sql supabase/aplicar_sql.sh supabase/docker \
    -C deploy docker-compose.prod.yml Caddyfile \
  | ssh "$VPS" 'cd /opt/allinedu && tar -xzf - && mv docker-compose.prod.yml docker-compose.yml'

echo "== 3. Subir las imágenes (puede tardar unos minutos)"
docker save "${IMAGENES[@]}" | gzip -1 | ssh "$VPS" 'gunzip | docker load'

echo "== 4. Variables del servidor (.env), solo la primera vez"
if ! ssh "$VPS" 'test -f /opt/allinedu/.env'; then
    CLAVE_DEMO="$(openssl rand -base64 9 | tr -dc 'a-zA-Z0-9' | head -c 10)"
    GEMINI="$(grep -E '^GEMINI_KEY=' .env | head -1 | cut -d= -f2- || true)"
    # La clave de Gemini viaja por stdin dentro de SSH: no queda en la línea de comandos ni en pantalla.
    printf 'DOMINIO=%s\nJWT_SECRET=%s\nPOSTGRES_PASSWORD=%s\nALLINEDU_DEMO_PASSWORD=%s\nGEMINI_KEY=%s\nMASCOTA_NOMBRE=Titus\n' \
        "$DOMINIO" "$(openssl rand -hex 32)" "$(openssl rand -hex 16)" "$CLAVE_DEMO" "$GEMINI" \
      | ssh "$VPS" 'umask 077 && cat > /opt/allinedu/.env'
    echo "   Contraseña de las cuentas demo en el VPS: $CLAVE_DEMO  (guárdala)"
fi
if [[ " ${SERVICIOS[*]} " == *" mascota "* ]]; then
    ssh "$VPS" 'cd /opt/allinedu && (grep -q "^COMPOSE_PROFILES=" .env || echo "COMPOSE_PROFILES=mascota" >> .env)'
fi

echo "== 5. Levantar"
ssh "$VPS" 'cd /opt/allinedu && docker compose up -d --remove-orphans && docker compose ps'
echo "Listo: https://$DOMINIO  (la primera vez, la base tarda unos minutos en sembrarse)"
