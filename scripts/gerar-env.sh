#!/usr/bin/env sh
# Gera .env (raiz) e backend/.env a partir dos exemplos, com segredos aleatórios.
set -e
RAIZ="$(cd "$(dirname "$0")/.." && pwd)"
aleatorio() { openssl rand -base64 "$1" | tr -d '+/=\n'; }
SENHA_DB=$(aleatorio 18)
JWT=$(aleatorio 48)
CHAVE_CPF=$(openssl rand -base64 32 | tr -d '\n')
HASH=$(aleatorio 48)
gerar() {
  if [ -f "$2" ]; then echo "Já existe: $2 (mantido)"; return; fi
  sed -e "s|^DB_PASSWORD=.*|DB_PASSWORD=$SENHA_DB|" -e "s|^JWT_SECRET=.*|JWT_SECRET=$JWT|" \
      -e "s|^CPF_ENCRYPTION_KEY=.*|CPF_ENCRYPTION_KEY=$CHAVE_CPF|" -e "s|^CPF_HASH_KEY=.*|CPF_HASH_KEY=$HASH|" "$1" > "$2"
  echo "Criado: $2"
}
gerar "$RAIZ/.env.example" "$RAIZ/.env"
gerar "$RAIZ/backend/.env.example" "$RAIZ/backend/.env"
echo "Pronto. Os arquivos .env contêm segredos: não os compartilhe nem versione."
