#!/usr/bin/env sh
# Restaura um backup .dump no banco do Docker Compose. ATENÇÃO: substitui os dados atuais.
# Uso: scripts/restaurar.sh arquivo.dump
set -e
[ -f "$1" ] || { echo "Informe o arquivo .dump"; exit 1; }
. "$(dirname "$0")/../.env" 2>/dev/null || true
printf "Isto substituirá os dados atuais do banco %s. Digite SIM para continuar: " "${DB_NAME:-vassouras}"
read -r R; [ "$R" = "SIM" ] || { echo "Cancelado."; exit 1; }
docker compose stop backend
docker compose exec -T db pg_restore -U "${DB_USER:-vassouras}" -d "${DB_NAME:-vassouras}" --clean --if-exists --no-owner < "$1"
docker compose start backend
echo "Restauração concluída."
