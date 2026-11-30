# Vassouras Sustentável

Plataforma municipal de **gestão da coleta seletiva, descarte correto de resíduos, participação cidadã,
educação ambiental e incentivo à reciclagem** do município de Vassouras/RJ.

A plataforma atende dois públicos:

- **Cidadãos** – consultam onde descartar cada material, o mapa de pontos de entrega e a programação da
  coleta (sem precisar de cadastro); registram entregas por QR Code, acumulam pontos, resgatam recompensas,
  participam de campanhas e abrem solicitações com protocolo.
- **Prefeitura** – painel administrativo com controle de acesso por perfil (RBAC) para cadastros, pontos de
  entrega, coleta seletiva, validação de entregas, pontuação, recompensas, notícias, campanhas, solicitações,
  indicadores, relatórios, importação/exportação de planilhas, auditoria e backup.

> **Dados de demonstração:** com `DEMO_DATA=true`, a primeira execução cria bairros, pontos, rotas, horários,
> parceiros, recompensas, notícias e usuários **fictícios**, sempre identificados como “Demonstração”
> (`dado_demonstracao = true`, prefixo `[DEMONSTRAÇÃO]` ou códigos `DEMO-…`). Eles não são informações oficiais.

---

## Sumário

1. [Tecnologias](#tecnologias)
2. [Arquitetura](#arquitetura)
3. [Estrutura de pastas](#estrutura-de-pastas)
4. [Pré-requisitos](#pré-requisitos)
5. [Variáveis de ambiente](#variáveis-de-ambiente)
6. [Executar com Docker (recomendado)](#executar-com-docker-recomendado)
7. [Executar sem Docker (backend e frontend)](#executar-sem-docker)
8. [Configuração do banco](#configuração-do-banco)
9. [Credenciais de demonstração](#credenciais-de-demonstração)
10. [Testes](#testes)
11. [Importação e exportação de dados](#importação-e-exportação-de-dados)
12. [Backup e restauração](#backup-e-restauração)
13. [Segurança e LGPD](#segurança-e-lgpd)
14. [Dependências da Prefeitura](#dependências-da-prefeitura)
15. [Documentação adicional](#documentação-adicional)

---

## Tecnologias

| Camada | Tecnologias |
|---|---|
| Backend | Java 21, Spring Boot 3.5, Spring Web (REST/JSON), Spring Security (JWT HS256 + RBAC), Spring Data JPA/Hibernate, Bean Validation, Flyway, Spring Mail |
| Banco | PostgreSQL 16 (constraints, índices únicos parciais, trigger de imutabilidade do livro de pontos) |
| Documentação da API | springdoc-openapi (Swagger UI) |
| Planilhas/relatórios | Apache POI (XLSX), Commons CSV, OpenPDF (PDF), ZXing (QR Code) |
| Frontend | React 18 + TypeScript, Vite, React Router, Leaflet/OpenStreetMap, html5-qrcode, Recharts, PWA (vite-plugin-pwa) |
| Testes | JUnit 5, Mockito, Spring Boot Test, Testcontainers (PostgreSQL real), Vitest, Testing Library |
| Infraestrutura | Docker, Docker Compose, Nginx, Mailpit (e-mail local) |

## Arquitetura

```
┌───────────────────────────┐   HTTPS/JSON    ┌─────────────────────────────┐   JDBC   ┌──────────────┐
│ Frontend React (PWA)      │ ──────────────▶ │ API Spring Boot (REST)      │ ───────▶ │ PostgreSQL   │
│ Nginx serve o build e     │   /api/*        │ Security · Services · JPA   │          │ Flyway       │
│ faz proxy de /api         │ ◀────────────── │ Swagger · Mail · Scheduler  │          └──────────────┘
└───────────────────────────┘                 └─────────────────────────────┘
```

- Frontend, backend e banco são **independentes** (comunicação somente via REST/JSON).
- Autenticação **stateless**: token de acesso JWT (30 min) + refresh token opaco com rotação (7 dias), guardado
  com hash no banco.
- Camadas do backend: `web` (controllers) → `servico` (regras de negócio, transações) → `repositorio`
  (Spring Data) → `dominio` (entidades JPA). DTOs em `dto`; segurança em `seguranca`; importação em `importacao`.
- O frontend é um site responsivo instalável (PWA), preparado para evolução futura para apps Android/iOS
  (a API já é a mesma que um app nativo consumiria).

## Estrutura de pastas

```
.
├── backend/                     API Spring Boot
│   ├── src/main/java/br/vassouras/sustentavel/
│   │   ├── comum/               exceções, utilitários (CPF, geo, criptografia), tratador de erros
│   │   ├── config/              propriedades, OpenAPI, dados de demonstração
│   │   ├── dominio/             entidades JPA
│   │   ├── dto/                 objetos de requisição/resposta
│   │   ├── importacao/          templates oficiais e leitura de CSV/XLSX
│   │   ├── repositorio/         repositórios Spring Data
│   │   ├── seguranca/           Spring Security, JWT, matriz de permissões, limitador de taxa
│   │   ├── servico/             regras de negócio
│   │   └── web/                 controllers REST
│   ├── src/main/resources/db/migration/   migrations Flyway (V1 esquema, V2 dados de referência)
│   └── src/test/                testes unitários (unidade/) e de integração (integracao/)
├── frontend/                    React + TypeScript (PWA)
│   ├── public/images/           fotografias de Vassouras e marca (com CREDITOS.md)
│   └── src/                     páginas públicas, área do cidadão, painel administrativo e testes
├── templates/                   templates oficiais de importação (CSV e XLSX)
├── docs/                        API, modelo de dados, backup, segurança/LGPD, dependências, relatório de testes
├── scripts/                     gerar .env, backup e restauração
├── docker-compose.yml
└── .env.example
```

## Pré-requisitos

- **Docker Desktop** (ou Docker Engine + Compose v2) – para a execução completa recomendada.
- Para executar sem Docker: **JDK 21+**, **Node.js 20+** (npm), **PostgreSQL 16** e, opcionalmente, Mailpit.
  O Maven não precisa ser instalado: use o wrapper `backend/mvnw`.

## Variáveis de ambiente

Há três arquivos de exemplo (nenhum contém segredo real):

| Arquivo | Uso |
|---|---|
| `.env.example` | Docker Compose (raiz do projeto) |
| `backend/.env.example` | Backend executado diretamente (lido automaticamente pelo Spring de `backend/.env`) |
| `frontend/.env.example` | Frontend (opcional; por padrão usa proxy para `http://localhost:8080`) |

**Gerar automaticamente** (cria `.env` e `backend/.env` com segredos aleatórios, sem sobrescrever existentes):

```powershell
powershell -ExecutionPolicy Bypass -File scripts/gerar-env.ps1
```

```bash
sh scripts/gerar-env.sh
```

**Ou manualmente:** copie `.env.example` para `.env` (e `backend/.env.example` para `backend/.env`) e preencha:

| Variável | Descrição |
|---|---|
| `DB_PASSWORD` | Senha do PostgreSQL |
| `JWT_SECRET` | Segredo HMAC do JWT (32+ caracteres aleatórios) |
| `CPF_ENCRYPTION_KEY` | Chave AES-256 do CPF: 32 bytes em Base64 (`openssl rand -base64 32`) |
| `CPF_HASH_KEY` | Chave HMAC para unicidade do CPF (32+ caracteres) |
| `FRONTEND_URL` / `CORS_ORIGINS` | Endereço público do frontend (links de e-mail e CORS) |
| `MAIL_*` | SMTP. Localmente usa o Mailpit; em produção, o SMTP institucional |
| `DEMO_DATA` | `true` carrega dados fictícios na primeira execução |
| `ANTIFRAUDE_*`, `LOGIN_*` | Limites antifraude e de tentativas de login (opcionais) |

> **Importante:** `CPF_ENCRYPTION_KEY` e `CPF_HASH_KEY` não podem ser trocadas depois que houver cidadãos
> cadastrados (os CPFs existentes deixariam de ser legíveis/únicos). Guarde-as em cofre de segredos.

## Executar com Docker (recomendado)

```powershell
powershell -ExecutionPolicy Bypass -File scripts/gerar-env.ps1
```

```powershell
docker compose up -d --build
```

| Serviço | Endereço |
|---|---|
| Site (frontend) | http://localhost:3000 |
| API | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html (também via http://localhost:3000/swagger-ui.html) |
| E-mails (Mailpit) | http://localhost:8025 – confirmação de cadastro e recuperação de senha |
| PostgreSQL | localhost:5432 |

Parar: `docker compose down` (os dados ficam no volume `pgdata`). Apagar tudo: `docker compose down -v`.

## Executar sem Docker

### 1. Banco de dados

```sql
CREATE USER vassouras WITH PASSWORD 'sua-senha';
CREATE DATABASE vassouras OWNER vassouras;
```

As tabelas são criadas automaticamente pelo Flyway ao iniciar o backend.

### 2. Backend

```powershell
cd backend
```

```powershell
.\mvnw.cmd spring-boot:run
```

(Linux/macOS: `./mvnw spring-boot:run`.) A API sobe em `http://localhost:8080`. Para os e-mails locais, rode o
Mailpit (`docker compose up -d mailpit`) ou defina `MAIL_ENABLED=false` (as mensagens não serão enviadas).

Gerar o JAR: `.\mvnw.cmd -DskipTests package` → `backend/target/vassouras-sustentavel-api-1.0.0.jar`.

### 3. Frontend

```powershell
cd frontend
```

```powershell
npm install
```

```powershell
npm run dev
```

Acesse `http://localhost:5173` (o Vite faz proxy de `/api` para `http://localhost:8080`). Build de produção:
`npm run build` (saída em `frontend/dist`).

> **Câmera e geolocalização** só funcionam em contexto seguro: `localhost` ou **HTTPS**. Para testar o
> registro de entrega pelo celular na rede local, publique o frontend com HTTPS (ex.: proxy reverso com
> certificado) ou use o campo “digite o código” disponível na tela.

## Configuração do banco

- Migrations em `backend/src/main/resources/db/migration` (`V1__esquema_inicial.sql`, `V2__dados_referencia.sql`).
- `spring.jpa.hibernate.ddl-auto=validate`: o esquema é controlado exclusivamente pelo Flyway.
- Modelo de dados completo: [docs/MODELO-DE-DADOS.md](docs/MODELO-DE-DADOS.md).

## Credenciais de demonstração

Criadas somente quando `DEMO_DATA=true` e o banco ainda não possui funcionários. **Senha de todos:
`Vassouras@2026`** (fictícia). Desative `DEMO_DATA` e troque/inative essas contas em produção.

| Perfil | E-mail |
|---|---|
| Administrador geral | admin@demo.vassouras-sustentavel.local |
| Gestor ambiental | gestor@demo.vassouras-sustentavel.local |
| Operador de coleta | operador@demo.vassouras-sustentavel.local |
| Fiscal / validador | fiscal@demo.vassouras-sustentavel.local |
| Gestor de campanhas e notícias | campanhas@demo.vassouras-sustentavel.local |
| Cidadã (com saldo e entregas) | maria@demo.vassouras-sustentavel.local |
| Cidadão | joao@demo.vassouras-sustentavel.local |

**Testar o QR Code sem estar no local:** no painel (Pontos de entrega → QR Code) copie o endereço exibido abaixo
do código e cole no campo “digite o código” da tela *Registrar entrega*. A localização ainda precisa estar dentro
do raio do ponto (os pontos de demonstração ficam no centro de Vassouras); fora dele, a API retorna
`FORA_DO_RAIO` — comportamento esperado do antifraude.

## Testes

```powershell
cd backend
```

```powershell
.\mvnw.cmd test
```

Executa testes unitários (JUnit 5 + Mockito) e de integração (Spring Boot + **Testcontainers** com PostgreSQL 16
real — requer Docker em execução). Relatórios em `backend/target/surefire-reports`.

```powershell
cd frontend
```

```powershell
npm test
```

Executa os testes do frontend (Vitest + Testing Library). Verificação de tipos: `npm run typecheck`.

Resultado da última execução: [docs/RELATORIO-TESTES.md](docs/RELATORIO-TESTES.md).

## Importação e exportação de dados

**Importação** (painel → *Importação de planilhas*, perfis Administrador e Gestor ambiental):

1. Escolha o tipo e baixe o template oficial (CSV ou XLSX; cópias em [`templates/`](templates)).
2. Preencha usando os **códigos de negócio** (`codigo_bairro`, `codigo_material`, `codigo_pev`, `codigo_rota`…).
   Nunca use IDs internos. Linhas com código `EXEMPLO…` são ignoradas.
3. Envie o arquivo e escolha o modo: *inserir e atualizar* ou *somente novos*.
4. Confira o mapeamento de colunas e a pré-visualização (novos, a atualizar, ignorados, inválidos, conflitos).
5. Confirme. A gravação ocorre em uma transação com `INSERT … ON CONFLICT`.

Proteções: validação em staging (`itens_importacao`), duplicidade dentro do arquivo vai para **revisão**
(nenhuma das linhas é gravada), relacionamentos inexistentes são rejeitados, hash SHA-256 impede reprocessar o
mesmo arquivo, nada é excluído por ausência na planilha, relatório de erros em CSV e histórico por lote.

Ordem recomendada: Bairros → Materiais → Pontos de entrega → Materiais aceitos por ponto → Veículos → Equipes →
Rotas → Programações → Registros históricos de coleta/pesagem.

**Exportação** (painel → *Relatórios e exportação*): relatórios por período, bairro, material, ponto, rota,
volume, entregas, pontuação, recompensas e solicitações em **CSV, XLSX e PDF**, respeitando o perfil do
usuário. Nenhum relatório exporta CPF.

## Backup e restauração

- Pelo painel (somente Administrador): *Auditoria e backup → Gerar backup* cria um `.dump` (`pg_dump -Fc`)
  disponível para download.
- Por linha de comando com Docker:

```powershell
powershell -File scripts/backup.ps1
```

```powershell
powershell -File scripts/restaurar.ps1 -Arquivo backup-vassouras-AAAAMMDD-HHMMSS.dump
```

Procedimentos completos (inclusive sem Docker): [docs/BACKUP.md](docs/BACKUP.md).

## Segurança e LGPD

Resumo (detalhes em [docs/SEGURANCA-LGPD.md](docs/SEGURANCA-LGPD.md)): senhas com BCrypt; CPF cifrado com
AES-256-GCM + HMAC para unicidade, exibido sempre mascarado; RBAC em URL e em método (`@PreAuthorize`); JPA com
parâmetros (sem SQL concatenado); React escapa conteúdo (sem `dangerouslySetInnerHTML`); CSRF não se aplica ao
modelo Bearer token (sem cookies); limite de tentativas de login e de requisições sensíveis; uploads validados
por assinatura real e armazenados fora da pasta pública; auditoria imutável das operações administrativas;
cabeçalhos de segurança (CSP, X-Frame-Options, nosniff); logs sem CPF, senhas ou tokens. Em produção, use
**HTTPS** obrigatório no proxy reverso.

## Dependências da Prefeitura

Itens que dependem de informações ou autorizações oficiais estão listados em
[docs/DEPENDENCIAS-PREFEITURA.md](docs/DEPENDENCIAS-PREFEITURA.md) (lista oficial de bairros e pontos, horários
da coleta, regras e valores de pontuação, regulamentação de benefícios municipais, SMTP institucional, domínio e
certificado HTTPS, autorização de uso da marca, textos oficiais de privacidade, contatos de atendimento).

## Documentação adicional

- [docs/API.md](docs/API.md) – endpoints e exemplos (a referência interativa completa está no Swagger).
- [docs/MODELO-DE-DADOS.md](docs/MODELO-DE-DADOS.md) – entidades, relacionamentos e diagrama ER.
- [docs/BACKUP.md](docs/BACKUP.md) – backup e restauração.
- [docs/SEGURANCA-LGPD.md](docs/SEGURANCA-LGPD.md) – segurança, antifraude e proteção de dados.
- [docs/RELATORIO-TESTES.md](docs/RELATORIO-TESTES.md) – testes executados e resultados.
- [frontend/public/images/CREDITOS.md](frontend/public/images/CREDITOS.md) – licenças das fotografias.
