#!/usr/bin/env bash
# Paso 1: respaldo de TODO lo que hay en el VPS antes de limpiarlo.
# En el VPS:  sudo bash /var/tmp/allinedu-vps/01-respaldo.sh
# Después, en la laptop:  scp gabriel@149.34.50.144:/var/tmp/respaldo-vps-*.tar.gz ~/Escritorio/
set -euo pipefail
[ "$(id -u)" = 0 ] || { echo "Ejecuta con sudo"; exit 1; }

DESTINO="/var/tmp/respaldo-vps-$(date +%Y%m%d-%H%M).tar.gz"
# Entornos virtuales y node_modules se reconstruyen: no hace falta guardarlos.
tar --ignore-failed-read --warning=no-file-changed \
    --exclude='*/.venv*' --exclude='*/node_modules' --exclude='*/.npm' --exclude='*/.cache' \
    -czf "$DESTINO" \
    /opt /home /etc/nginx /etc/letsencrypt /etc/mosquitto /etc/systemd/system \
    /lib/systemd/system/nodered.service /var/spool/cron 2>/dev/null || true

chown "${SUDO_USER:-gabriel}:" "$DESTINO"
ls -lh "$DESTINO"
echo "Listo. Cópialo a la laptop con scp ANTES de ejecutar 02-limpieza.sh."
