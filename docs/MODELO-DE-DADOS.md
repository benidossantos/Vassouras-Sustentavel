# Modelo de dados

Banco relacional PostgreSQL 16, normalizado, com chaves primárias `BIGSERIAL`, chaves estrangeiras, restrições
`UNIQUE`/`CHECK` e índices. O esquema é criado e versionado pelo Flyway
(`backend/src/main/resources/db/migration`). Nenhuma lista de identificadores é armazenada como texto separado
por vírgulas: relacionamentos N:N usam tabelas associativas.

## Diagrama ER (principais relacionamentos)

```mermaid
erDiagram
    usuarios ||--o{ usuario_perfis : possui
    perfis ||--o{ usuario_perfis : concede
    usuarios ||--o| funcionarios : "é (quando funcionário)"
    usuarios }o--|| bairros : reside
    usuarios ||--o{ tokens_usuario : "confirmação/recuperação/refresh"
    bairros ||--o{ pontos_entrega : contém
    pontos_entrega ||--o{ ponto_materiais : aceita
    materiais ||--o{ ponto_materiais : "aceito em"
    rotas ||--o{ rota_bairros : atende
    bairros ||--o{ rota_bairros : "atendido por"
    rotas ||--o{ programacoes_coleta : programa
    programacoes_coleta ||--o{ programacao_materiais : recolhe
    materiais ||--o{ programacao_materiais : "recolhido em"
    equipes ||--o{ programacoes_coleta : executa
    veiculos ||--o{ programacoes_coleta : utiliza
    rotas ||--o{ comunicados_coleta : avisa
    usuarios ||--o{ entregas : registra
    pontos_entrega ||--o{ entregas : recebe
    entregas ||--|{ entrega_itens : contém
    materiais ||--o{ entrega_itens : "material de"
    entregas ||--o{ validacoes_entrega : "histórico de"
    entregas ||--o{ pesagens : pesada
    materiais ||--o{ regras_pontuacao : pontua
    usuarios ||--o{ movimentacoes_pontos : "livro de pontos"
    movimentacoes_pontos ||--o| movimentacoes_pontos : "estorno/expiração de"
    regras_pontuacao ||--o{ movimentacoes_pontos : origina
    parceiros ||--o{ recompensas : oferece
    recompensas ||--o{ resgates : "resgatada em"
    usuarios ||--o{ resgates : solicita
    campanhas ||--o{ campanha_participacoes : tem
    usuarios ||--o{ campanha_participacoes : participa
    usuarios ||--o{ solicitacoes : abre
    solicitacoes ||--o{ solicitacao_historico : andamento
    usuarios ||--o{ notificacoes : recebe
    importacoes ||--|{ itens_importacao : "staging de"
    usuarios ||--o{ importacoes : responsável
```

## Tabelas

| Tabela | Finalidade | Restrições relevantes |
|---|---|---|
| `perfis` | Perfis de acesso (RBAC) | `codigo` único |
| `usuarios` | Cidadãos e funcionários (dados de login) | `email` único; `cpf_hash` único; CPF obrigatório para cidadão (`CHECK`); CPF guardado cifrado (`cpf_cifrado`) |
| `usuario_perfis` | N:N usuário ↔ perfil | PK composta |
| `funcionarios` | Dados funcionais (setor, cargo, matrícula) | `usuario_id` único; `matricula` única |
| `tokens_usuario` | Confirmação de e-mail, recuperação de senha e refresh tokens (somente hash) | `token_hash` único |
| `bairros` | Bairros/localidades | `codigo` único (identificador de negócio) |
| `materiais` | Materiais e resíduos | `codigo` único; categoria e unidade com `CHECK` |
| `pontos_entrega` | PEVs, ecopontos, cooperativas, parceiros | `codigo` único; `qr_token` único; raio 10–5000 m; lat/long válidas |
| `ponto_materiais` | Materiais oficialmente aceitos por ponto | PK (`ponto_id`, `material_id`) |
| `veiculos`, `equipes` | Recursos da coleta | `codigo` único; `placa` única |
| `rotas`, `rota_bairros` | Rotas e bairros atendidos | `codigo` único; PK composta |
| `programacoes_coleta`, `programacao_materiais` | Dias/horários e materiais recolhidos | `codigo` único; dia 1–7; `hora_fim > hora_inicio` |
| `comunicados_coleta` | Alterações e avisos | período de vigência |
| `registros_coleta` | Histórico de coleta/pesagem (manual ou importado) | `codigo` único; `tipo_quantidade` DECLARADA/VALIDADA/PESADA |
| `regras_pontuacao` | Pontos por unidade, limites, validade, vigência | `codigo` único; regra de entrega exige material |
| `entregas`, `entrega_itens` | Registros de entrega e itens declarados/validados | `codigo` único; (`usuario_id`, `chave_idempotencia`) único; (`entrega_id`, `material_id`) único |
| `validacoes_entrega` | Histórico de decisões (aprovação, recusa, revisão, estorno) | — |
| `pesagens` | Pesagens por entrega/ponto | peso ≥ 0 |
| `movimentacoes_pontos` | **Livro de pontos imutável** | trigger bloqueia UPDATE/DELETE; índice único parcial impede 2º crédito do mesmo evento; um estorno por lançamento |
| `parceiros`, `recompensas`, `resgates` | Recompensas e resgates | benefício municipal exige `requer_regulamentacao` (`CHECK`) |
| `campanhas`, `campanha_participacoes` | Campanhas e inscrições | (`campanha_id`, `usuario_id`) único |
| `noticias` | Notícias e educação ambiental | `slug` único |
| `solicitacoes`, `solicitacao_historico` | Ocorrências com protocolo e andamento | `protocolo` único (sequência) |
| `anexos` | Metadados de arquivos enviados | `nome_armazenado` único; hash SHA-256 |
| `notificacoes` | Notificações ao usuário | — |
| `auditoria` | Operações administrativas | somente inserção (entidade `@Immutable`) |
| `importacoes`, `itens_importacao` | Lotes e staging de importação | `lote` único; hash único por tipo quando importado |

## Regras de integridade de destaque

- **Pontos nunca alterados silenciosamente:** o saldo é sempre `SUM(movimentacoes_pontos.pontos)`; correções são
  lançamentos `ESTORNO` com `movimentacao_referencia_id` apontando o original. O trigger
  `trg_movimentacoes_imutaveis` rejeita `UPDATE`/`DELETE`.
- **Uma entrega não gera pontos duas vezes:** índice único parcial
  `uk_mov_credito_origem (origem_tipo, origem_id, material_id) WHERE tipo = 'CREDITO'` + bloqueio pessimista da
  entrega durante a validação + verificação de estado.
- **Reenvio do mesmo registro não duplica:** `uk_entrega_idempotencia (usuario_id, chave_idempotencia)`.
- **Importação idempotente:** `uk_importacao_hash_concluida (tipo, hash_arquivo) WHERE status = 'IMPORTADA'`.

## Dados iniciais

- `V2__dados_referencia.sql`: perfis de acesso e catálogo básico de materiais (orientações educativas gerais,
  editáveis pela Prefeitura).
- Dados fictícios de demonstração: criados em tempo de execução por `DadosDemonstracao` quando
  `DEMO_DATA=true`, todos marcados como demonstração.
