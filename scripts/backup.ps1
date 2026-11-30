# Backup completo do PostgreSQL (formato .dump) a partir do container do Docker Compose.
# Uso: powershell -File scripts/backup.ps1 [-Destino arquivo.dump]
param([string]$Destino = "backup-vassouras-$(Get-Date -Format yyyyMMdd-HHmmss).dump")
$usuario = 'vassouras'; $banco = 'vassouras'
$envFile = Join-Path (Split-Path -Parent $PSScriptRoot) '.env'
if (Test-Path $envFile) { Get-Content $envFile | ForEach-Object { if ($_ -match '^DB_USER=(.+)$') { $usuario = $Matches[1] } elseif ($_ -match '^DB_NAME=(.+)$') { $banco = $Matches[1] } } }
docker compose exec -T db sh -c "pg_dump -U $usuario -d $banco -Fc --no-owner -f /tmp/backup.dump"
docker compose cp db:/tmp/backup.dump $Destino
docker compose exec -T db rm /tmp/backup.dump
Write-Host "Backup gerado: $Destino"
