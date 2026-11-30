# Restaura um backup .dump no banco do Docker Compose. ATENÇÃO: substitui os dados atuais.
# Uso: powershell -File scripts/restaurar.ps1 -Arquivo backup.dump
param([Parameter(Mandatory = $true)][string]$Arquivo)
if (-not (Test-Path $Arquivo)) { throw "Arquivo não encontrado: $Arquivo" }
$usuario = 'vassouras'; $banco = 'vassouras'
$envFile = Join-Path (Split-Path -Parent $PSScriptRoot) '.env'
if (Test-Path $envFile) { Get-Content $envFile | ForEach-Object { if ($_ -match '^DB_USER=(.+)$') { $usuario = $Matches[1] } elseif ($_ -match '^DB_NAME=(.+)$') { $banco = $Matches[1] } } }
$r = Read-Host "Isto substituirá os dados atuais do banco $banco. Digite SIM para continuar"
if ($r -ne 'SIM') { Write-Host 'Cancelado.'; exit 1 }
docker compose stop backend
docker compose cp $Arquivo db:/tmp/restore.dump
docker compose exec -T db pg_restore -U $usuario -d $banco --clean --if-exists --no-owner /tmp/restore.dump
docker compose exec -T db rm /tmp/restore.dump
docker compose start backend
Write-Host 'Restauração concluída.'
