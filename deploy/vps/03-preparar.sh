#!/usr/bin/env bash
# Paso 3: prepara el VPS limpio: swap, Docker, firewall, SSH solo con llave y respaldo diario de la base.
# En el VPS:  sudo bash /var/tmp/allinedu-vps/03-preparar.sh
set -euo pipefail
[ "$(id -u)" = 0 ] || { echo "Ejecuta con sudo"; exit 1; }
USUARIO="${SUDO_USER:-gabriel}"

echo "== 1. Swap de 2 GB (el VPS tiene 1,9 GB de RAM y tres JVM)"
if ! swapon --show | grep -q /swapfile; then
    fallocate -l 2G /swapfile && chmod 600 /swapfile && mkswap /swapfile && swapon /swapfile
    grep -q '^/swapfile' /etc/fstab || echo '/swapfile none swap sw 0 0' >> /etc/fstab
fi
sysctl -w vm.swappiness=10 >/dev/null
echo 'vm.swappiness=10' > /etc/sysctl.d/99-allinedu.conf

echo "== 2. Docker Engine + Compose (repositorio oficial de Docker)"
apt-get install -y -qq ca-certificates curl ufw
install -m 0755 -d /etc/apt/keyrings
curl -fsSL https://download.docker.com/linux/debian/gpg -o /etc/apt/keyrings/docker.asc
chmod a+r /etc/apt/keyrings/docker.asc
echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/debian $(. /etc/os-release && echo "$VERSION_CODENAME") stable" \
    > /etc/apt/sources.list.d/docker.list
apt-get update -qq
apt-get install -y -qq docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
# Logs acotados: sin esto, los logs de los contenedores llenan el disco con el tiempo.
cat > /etc/docker/daemon.json <<'JSON'
{ "log-driver": "json-file", "log-opts": { "max-size": "10m", "max-file": "3" } }
JSON
systemctl restart docker
usermod -aG docker "$USUARIO"

echo "== 3. Carpeta del proyecto"
install -d -o "$USUARIO" -g "$USUARIO" /opt/allinedu /opt/allinedu/respaldos

echo "== 4. Firewall: solo SSH, HTTP y HTTPS"
# Ojo: Docker publica puertos por fuera de ufw. Por eso en producción solo Caddy publica (80/443).
ufw default deny incoming
ufw default allow outgoing
ufw allow 22/tcp
ufw allow 80/tcp
ufw allow 443/tcp
ufw --force enable

echo "== 5. SSH: solo con llave y sin root"
# 00-cloud-init.conf se lee primero y gana: allí estaba PasswordAuthentication yes y PermitRootLogin yes.
cat > /etc/ssh/sshd_config.d/00-cloud-init.conf <<'SSH'
PasswordAuthentication no
PermitRootLogin no
SSH
sshd -t && systemctl reload ssh

echo "== 6. Respaldo diario de la base (03:30, se guardan 7 días)"
cat > /etc/cron.d/allinedu-respaldo <<CRON
30 3 * * * $USUARIO cd /opt/allinedu && docker compose exec -T postgres pg_dump -U postgres postgres | gzip > respaldos/allinedu-\$(date +\%F).sql.gz && find respaldos -name '*.sql.gz' -mtime +7 -delete
CRON

echo "Listo. IMPORTANTE: sin cerrar esta sesión, abre OTRA terminal y prueba: ssh gabriel@149.34.50.144"
echo "Si entra, cierra y vuelve a entrar en esta también (para que el grupo docker se aplique)."
