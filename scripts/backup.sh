#!/usr/bin/env sh
# Backup completo do PostgreSQL (formato custom .dump) a partir do container do Docker Compose.
# Uso: scripts/backup.sh [arquivo-destino.dump]
set -e
DESTINO="${1:-backup-vassouras-$(date +%Y%m%d-%H%M%S).dump}"
. "$(dirname "$0")/../.env" 2>/dev/null || true
docker compose exec -T db pg_dump -U "${DB_USER:-vassouras}" -d "${DB_NAME:-vassouras}" -Fc --no-owner > "$DESTINO"
echo "Backup gerado: $DESTINO"
