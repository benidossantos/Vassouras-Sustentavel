# Gera o arquivo .env (raiz) e backend/.env a partir dos exemplos, com segredos aleatórios.
# Uso: powershell -ExecutionPolicy Bypass -File scripts/gerar-env.ps1
$ErrorActionPreference = 'Stop'
$raiz = Split-Path -Parent $PSScriptRoot

function Novo-Segredo([int]$bytes) {
    $b = New-Object byte[] $bytes
    [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b)
    return [Convert]::ToBase64String($b)
}
function Novo-Texto([int]$bytes) { return (Novo-Segredo $bytes) -replace '[+/=]', '' }

$senhaDb = Novo-Texto 18
$jwt = Novo-Texto 48
$chaveCpf = Novo-Segredo 32
$hash = Novo-Texto 48

function Gerar($origem, $destino, $extras) {
    if (Test-Path $destino) { Write-Host "Já existe: $destino (mantido)"; return }
    $conteudo = Get-Content $origem -Raw
    foreach ($k in $extras.Keys) { $conteudo = $conteudo -replace "(?m)^$k=.*$", "$k=$($extras[$k])" }
    Set-Content -Path $destino -Value $conteudo -Encoding utf8 -NoNewline
    Write-Host "Criado: $destino"
}

$comuns = @{ DB_PASSWORD = $senhaDb; JWT_SECRET = $jwt; CPF_ENCRYPTION_KEY = $chaveCpf; CPF_HASH_KEY = $hash }
Gerar (Join-Path $raiz '.env.example') (Join-Path $raiz '.env') $comuns
Gerar (Join-Path $raiz 'backend/.env.example') (Join-Path $raiz 'backend/.env') $comuns
Write-Host "Pronto. Os arquivos .env contêm segredos: não os compartilhe nem versione."
