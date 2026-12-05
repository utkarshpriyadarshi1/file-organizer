#!/usr/bin/env bash
set -euo pipefail

# Cloud VM / VPS Deployment Script (Ubuntu / Debian)
# Run as root or with sudo from the repository root:
#   sudo bash deploy/cloud-server/setup-vm.sh

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
APP_DIR="/opt/file-organizer"
DATA_DIR="/var/lib/file-organizer/data"
WORKSPACE_DIR="/srv/file-organizer/workspace"
ENV_DIR="/etc/file-organizer"

echo "[1/6] Installing system prerequisites (Java 21, Maven, Node.js, Nginx)..."
apt-get update -y
apt-get install -y openjdk-21-jre-headless openjdk-21-jdk maven nginx curl

if ! command -v node >/dev/null 2>&1; then
    curl -fsSL https://deb.nodesource.com/setup_20.x | bash -
    apt-get install -y nodejs
fi

echo "[2/6] Creating service user and persistent directories..."
if ! id -u fileorg >/dev/null 2>&1; then
    useradd --system --no-create-home --shell /usr/sbin/nologin fileorg
fi

mkdir -p "$APP_DIR" "$DATA_DIR/reports" "$DATA_DIR/temp" "$DATA_DIR/logs" "$WORKSPACE_DIR" "$ENV_DIR"
chown -R fileorg:fileorg /var/lib/file-organizer /srv/file-organizer

echo "[3/6] Building Frontend UI bundle..."
pushd "$REPO_ROOT/ui" >/dev/null
npm ci
npm run build
popd >/dev/null

echo "[4/6] Packaging Backend JAR with bundled UI..."
mkdir -p "$REPO_ROOT/server/src/main/resources/static/help"
cp -r "$REPO_ROOT/ui/build/"* "$REPO_ROOT/server/src/main/resources/static/"
if [ -d "$REPO_ROOT/wiki/help" ]; then
    cp -r "$REPO_ROOT/wiki/help/"* "$REPO_ROOT/server/src/main/resources/static/help/"
fi

pushd "$REPO_ROOT/server" >/dev/null
mvn package -DskipTests -B
cp target/file-organizer-*.jar "$APP_DIR/app.jar"
popd >/dev/null

chown -R fileorg:fileorg "$APP_DIR"

echo "[5/6] Installing environment config & systemd service..."
if [ ! -f "$ENV_DIR/env" ]; then
    cp "$REPO_ROOT/deploy/cloud-server/env.example" "$ENV_DIR/env"
fi
cp "$REPO_ROOT/deploy/cloud-server/file-organizer.service" /etc/systemd/system/file-organizer.service

systemctl daemon-reload
systemctl enable file-organizer
systemctl restart file-organizer

echo "[6/6] Configuring Nginx reverse proxy..."
cp "$REPO_ROOT/deploy/cloud-server/nginx-site.conf" /etc/nginx/sites-available/file-organizer
ln -sf /etc/nginx/sites-available/file-organizer /etc/nginx/sites-enabled/file-organizer
rm -f /etc/nginx/sites-enabled/default
nginx -t
systemctl enable nginx
systemctl restart nginx

echo "Deployment complete. Check status with: systemctl status file-organizer"
