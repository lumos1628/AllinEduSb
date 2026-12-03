#!/usr/bin/env bash
# Paso 2: deja el VPS solo para AllinEdu. Borra servicios, paquetes, carpetas y usuarios
# de los proyectos anteriores. Conserva: el sistema, SSH y el usuario gabriel con su .ssh.
# En el VPS:  sudo bash /var/tmp/allinedu-vps/02-limpieza.sh
set -euo pipefail
[ "$(id -u)" = 0 ] || { echo "Ejecuta con sudo"; exit 1; }
ls /var/tmp/respaldo-vps-*.tar.gz >/dev/null 2>&1 || { echo "Falta el respaldo: ejecuta antes 01-respaldo.sh"; exit 1; }
read -r -p "Esto borra todo lo que no es AllinEdu. ¿Ya copiaste el respaldo a la laptop? (escribe SI): " ok
[ "$ok" = "SI" ] || { echo "Cancelado"; exit 1; }

echo "== 1. Procesos lanzados a mano (túnel, runserver, node-red)"
pkill -f 'cloudflared tunnel' || true
pkill -f 'manage.py runserver' || true

echo "== 2. Servicios"
for s in allinedu-backend dulce-aroma nodered nodered-daniela mosquitto-daniela mosquitto nginx; do
    systemctl disable --now "$s" 2>/dev/null || true
done
rm -f /etc/systemd/system/{allinedu-backend,dulce-aroma,nodered-daniela,mosquitto-daniela}.service
rm -f /lib/systemd/system/nodered.service
systemctl daemon-reload
systemctl reset-failed || true

echo "== 3. Paquetes"
DEBIAN_FRONTEND=noninteractive apt-get purge -y \
    nginx nginx-common certbot python3-certbot python3-certbot-nginx \
    mosquitto mosquitto-clients nodejs temurin-25-jre || true
rm -rf /usr/lib/node_modules /usr/bin/node-red /usr/bin/node-red-pi
rm -f /etc/apt/sources.list.d/adoptium.list /etc/apt/sources.list.d/nodesource.list
rm -f /etc/apt/keyrings/adoptium* /etc/apt/keyrings/nodesource* /usr/share/keyrings/nodesource*
DEBIAN_FRONTEND=noninteractive apt-get autoremove -y --purge
apt-get update -qq

echo "== 4. Carpetas y configuración"
rm -rf /opt/allinedu /opt/dulce_aroma /etc/nginx /etc/letsencrypt /etc/mosquitto \
       /var/lib/mosquitto /var/log/nginx /var/www
rm -f /etc/cron.d/certbot

echo "== 5. Usuarios de los proyectos anteriores"
for u in daniela nicole dulce allinedu; do
    if id "$u" >/dev/null 2>&1; then
        pkill -u "$u" || true
        sleep 1
        userdel -r -f "$u" 2>/dev/null || userdel -f "$u"
    fi
done

echo "== 6. Home de gabriel: solo se conservan .ssh y los archivos de shell"
find /home/gabriel -mindepth 1 -maxdepth 1 \
    ! -name .ssh ! -name .bashrc ! -name .profile ! -name .bash_logout \
    -exec rm -rf {} +

echo "== Resultado"
systemctl list-units --type=service --state=running --no-legend | awk '{print $1}'
ss -tlnp | awk 'NR>1{print $4}' | sort -u
free -h | head -2
echo "Limpieza terminada. Sigue con 03-preparar.sh"
