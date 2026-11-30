# Backup e restauração

O backup completo usa o formato **custom do PostgreSQL** (`pg_dump -Fc`, extensão `.dump`), compactado e
restaurável com `pg_restore`. O arquivo contém dados pessoais: armazene-o cifrado, com acesso restrito e
política de retenção definida (LGPD).

## 1. Pelo painel administrativo

Perfil **Administrador geral** → *Auditoria e backup* → aba *Backup* → **Gerar backup agora**. O arquivo é gravado
no volume `backups` do container (`/data/backups`) e pode ser baixado na mesma tela. A operação é auditada.

Requisito: o backend precisa do `pg_dump` (já incluído na imagem Docker). Em execução sem Docker, instale o cliente
PostgreSQL 16 e, se necessário, informe o caminho em `PG_DUMP_PATH`.

## 2. Linha de comando (Docker Compose)

Windows:

```powershell
powershell -File scripts/backup.ps1
```

Linux/macOS:

```bash
sh scripts/backup.sh
```

Equivalente manual:

```bash
docker compose exec -T db pg_dump -U vassouras -d vassouras -Fc --no-owner > backup.dump
```

## 3. Restauração

> A restauração **substitui** os dados atuais. Faça um backup antes.

Windows:

```powershell
powershell -File scripts/restaurar.ps1 -Arquivo backup.dump
```

Linux/macOS:

```bash
sh scripts/restaurar.sh backup.dump
```

Manual (Docker):

```bash
docker compose stop backend
docker compose cp backup.dump db:/tmp/restore.dump
docker compose exec -T db pg_restore -U vassouras -d vassouras --clean --if-exists --no-owner /tmp/restore.dump
docker compose start backend
```

Sem Docker (servidor PostgreSQL local):

```bash
pg_restore -h localhost -U vassouras -d vassouras --clean --if-exists --no-owner backup.dump
```

Restaurar em um banco novo:

```bash
createdb -h localhost -U postgres -O vassouras vassouras_restaurado
pg_restore -h localhost -U vassouras -d vassouras_restaurado --no-owner backup.dump
```

Após restaurar, o Flyway valida o histórico de migrations na próxima inicialização do backend.

## 4. Recomendações operacionais

- Agendar backups diários (ex.: tarefa agendada executando `scripts/backup.sh`) e manter cópias fora do servidor.
- Testar a restauração periodicamente em ambiente separado.
- Guardar, junto ao backup, as chaves `CPF_ENCRYPTION_KEY` e `CPF_HASH_KEY` **em cofre separado**: sem elas os CPFs
  cifrados não podem ser lidos.
