# API REST

Base: `/api`. Formato: JSON (UTF-8). Autenticação: cabeçalho `Authorization: Bearer <token>`.

Documentação interativa completa (todos os esquemas, parâmetros e respostas): **Swagger UI** em
`http://localhost:8080/swagger-ui.html` · especificação OpenAPI em `/v3/api-docs`.

## Erros

```json
{ "timestamp": "2026-01-01T12:00:00Z", "status": 422, "codigo": "FORA_DO_RAIO",
  "mensagem": "Você está a 540 m do ponto. Aproxime-se (raio permitido: 100 m).", "campos": null }
```

| HTTP | Uso |
|---|---|
| 400 | Validação de campos (`campos` traz o erro por campo) |
| 401 | Não autenticado, credenciais inválidas, sessão expirada |
| 403 | Perfil sem permissão |
| 404 | Recurso inexistente |
| 409 | Duplicidade/conflito de estado (ex.: entrega já validada, e-mail/CPF já cadastrado, arquivo já importado) |
| 422 | Regra de negócio (antifraude, saldo insuficiente, pesagem obrigatória…) |
| 429 | Excesso de tentativas |

## Autenticação — `/api/auth` (público)

| Método | Caminho | Descrição |
|---|---|---|
| POST | `/cadastro` | Cadastro de cidadão (envia e-mail de confirmação) |
| POST | `/login` | Retorna `tokenAcesso`, `refreshToken`, `usuario` |
| POST | `/renovar` | Rotação do refresh token |
| POST | `/sair` | Revoga o refresh token |
| POST | `/confirmar-email` | Confirma o e-mail com o token recebido |
| POST | `/reenviar-confirmacao` | Reenvia o link de confirmação |
| POST | `/esqueci-senha` · `/redefinir-senha` | Recuperação de senha |

## Consultas públicas — `/api/publico` (sem login)

`GET /bairros` · `GET /materiais` · `GET /materiais/{id}` · `GET /onde-descartar?termo=&categoria=&bairroId=` ·
`GET /pontos?bairroId=&materialId=&categoria=&texto=&somenteAtivos=` · `GET /pontos/{id}` ·
`GET /pontos/qr?codigo=` (identifica o ponto; não concede pontos) · `GET /coleta/programacao?bairroId=` ·
`GET /coleta/comunicados` · `GET /noticias` · `GET /noticias/{slug}` · `GET /campanhas` · `GET /campanhas/{slug}` ·
`GET /recompensas` · `GET /regras-pontuacao` · `GET /indicadores`

## Minha conta — `/api/me` (autenticado)

| Método | Caminho | Descrição |
|---|---|---|
| GET/PUT | `/` | Dados cadastrais (CPF sempre mascarado) |
| POST | `/senha` | Alterar senha |
| GET | `/resumo` | Saldo, entregas pendentes/aprovadas/recusadas, notificações |
| GET | `/extrato` | Livro de pontos paginado |
| POST | `/entregas` | Registrar entrega (cidadão) |
| GET | `/entregas` | Minhas entregas, com justificativas de recusa |
| POST/GET | `/resgates` · POST `/resgates/{id}/cancelar` | Resgates |
| POST | `/campanhas/{id}/inscricao` · GET `/campanhas` | Campanhas |
| POST/GET | `/solicitacoes` · POST `/solicitacoes/{id}/anexos` (multipart) | Solicitações e fotos |
| GET/POST | `/notificacoes` · `/notificacoes/{id}/lida` · `/notificacoes/lidas` | Notificações |

Exemplo de registro de entrega:

```http
POST /api/me/entregas
Authorization: Bearer eyJ...
Content-Type: application/json

{
  "qrCode": "https://vassouras-sustentavel.exemplo/registrar-entrega?pev=Q2l...",
  "chaveIdempotencia": "6f1c1f0e-8a8e-4b7b-9c55-2a0c8f6c2b11",
  "latitude": -22.40371, "longitude": -43.66270, "precisaoMetros": 9.5,
  "itens": [ { "materialId": 1, "quantidade": 3.5 } ]
}
```

Resposta `201` com a entrega em situação `PENDENTE` (ou `EM_REVISAO`, se suspeita). Nenhum ponto é creditado
neste momento.

## Painel administrativo — `/api/admin` (funcionários; permissões por perfil)

| Área | Endpoints principais | Perfis |
|---|---|---|
| Dashboard | `GET /dashboard?inicio=&fim=&bairroId=&materialId=&pontoId=` | todos os funcionários |
| Relatórios | `GET /relatorios` · `GET /relatorios/{codigo}` · `GET /relatorios/{codigo}/exportar?formato=CSV|XLSX|PDF` | conforme relatório |
| Bairros/Materiais | `GET/POST/PUT /bairros` · `/materiais` · `PATCH /materiais/{id}/status` | leitura: todos; escrita: ADMIN, GESTOR_AMBIENTAL |
| Pontos | `GET/POST/PUT /pontos` · `PATCH /pontos/{id}/status` · `GET /pontos/{id}/qrcode` (PNG) · `POST /pontos/{id}/qrcode/regenerar` · `GET /pontos/{id}/entregas` · `GET /pontos/{id}/historico` | escrita: ADMIN, GESTOR_AMBIENTAL |
| Coleta | `/coleta/rotas` · `/coleta/programacoes` · `/coleta/veiculos` · `/coleta/equipes` · `/coleta/comunicados` · `/coleta/registros` | ADMIN, GESTOR_AMBIENTAL, OPERADOR_COLETA |
| Entregas | `GET /entregas` · `GET /entregas/{id}` · `POST /entregas/{id}/validacao` · `POST /entregas/{id}/pesagens` · `POST /entregas/{id}/estorno` | ADMIN, GESTOR_AMBIENTAL, FISCAL |
| Pontuação | `/pontuacao/regras` · `/pontuacao/recompensas` · `/pontuacao/parceiros` · `/pontuacao/resgates` (+ aprovar/entregar/cancelar) · `POST /pontuacao/atividades` · `POST /pontuacao/estornos` · `GET /pontuacao/extrato/{usuarioId}` | ADMIN, GESTOR_AMBIENTAL (resgates/extrato também FISCAL) |
| Conteúdo | `/conteudo/noticias` · `/conteudo/campanhas` · `/conteudo/campanhas/{id}/participacoes` · `/conteudo/participacoes/{id}/confirmar` | ADMIN, GESTOR_CAMPANHAS (campanhas: também GESTOR_AMBIENTAL) |
| Solicitações | `GET /solicitacoes` · `GET /solicitacoes/{id}` · `PATCH /solicitacoes/{id}` | ADMIN, GESTOR_AMBIENTAL, FISCAL, OPERADOR_COLETA |
| Cidadãos | `GET /cidadaos` · `PATCH /usuarios/{id}/status` · `POST /cidadaos/{id}/desbloquear-entregas` | ADMIN, GESTOR_AMBIENTAL |
| Funcionários | `GET/POST/PUT /funcionarios` | ADMIN |
| Importação | `GET /importacoes/templates` · `GET /importacoes/templates/{tipo}?formato=csv|xlsx` · `POST /importacoes/analise` (multipart) · `POST /importacoes/{id}/confirmar` · `POST /importacoes/{id}/cancelar` · `GET /importacoes` · `GET /importacoes/{id}/erros` | ADMIN, GESTOR_AMBIENTAL |
| Sistema | `GET /sistema/auditoria` · `POST/GET /sistema/backups` · `GET /sistema/backups/{arquivo}` | ADMIN |

Arquivos anexos: `GET /api/arquivos/{id}` (somente o autor da solicitação ou funcionários autorizados).
