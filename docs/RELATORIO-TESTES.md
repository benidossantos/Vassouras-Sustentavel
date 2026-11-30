# Relatório de testes

Execução em 29/11/2026 (ambiente local: Windows 11, JDK 25 compilando para Java 21, Node 24, Docker 29,
PostgreSQL 16 via Testcontainers).

## Resumo

| Conjunto | Ferramentas | Testes | Aprovados | Reprovados |
|---|---|---:|---:|---:|
| Backend – unitários | JUnit 5 + Mockito | 74 | 74 | 0 |
| Backend – integração | Spring Boot Test + MockMvc + Testcontainers (PostgreSQL 16 real) | 12 | 12 | 0 |
| Frontend | Vitest + Testing Library (jsdom) | 32 | 32 | 0 |
| **Total** | | **118** | **118** | **0** |

Verificações adicionais: `tsc -b` sem erros; build de produção do frontend (Vite + PWA) concluído; imagens Docker
construídas; `docker compose up` com os 4 serviços saudáveis; teste manual no navegador (home, login, painel do
fiscal, fila de validação); backup `.dump` gerado pela API; templates baixados da API.

Como reproduzir: `cd backend && ./mvnw test` (requer Docker para os testes de integração) e
`cd frontend && npm test`.

## Backend – testes unitários (74)

| Classe | Testes | Cobre |
|---|---:|---|
| `UtilitariosTest` | 12 | CPF válido/inválido, Haversine, coordenadas inválidas, cifra AES-GCM e HMAC do CPF, slug |
| `AuthServiceTest` | 8 | cadastro com CPF protegido e e-mail de confirmação, e-mail/CPF duplicados, CPF inválido, senha fraca, bloqueio após 5 tentativas, e-mail não confirmado, login válido, conta inativa |
| `AntifraudeServiceTest` | 10 | ponto inativo, fora do raio, sem localização, limite diário, entrega repetida, usuário bloqueado, dentro do raio, coordenadas idênticas e GPS impreciso (suspeita), deslocamento impossível, bloqueio por suspeitas |
| `EntregaServiceTest` | 13 | extração do token do QR, QR inválido, material não aceito, registro sem pontos, idempotência, suspeita em revisão, aprovação pela quantidade validada (≠ declarada), entrega já validada não pontua de novo, pesagem obrigatória, recusa exige justificativa, aprovar suspeita exige justificativa, estorno compensatório, estorno de entrega não aprovada |
| `PontuacaoServiceTest` | 7 | cálculo por unidade, limite do período, regra fora de vigência, saldo insuficiente, estorno inverte sinal e preserva original, estorno duplicado, validade dos créditos |
| `RecompensaServiceTest` | 5 | resgate debita e baixa estoque, benefício municipal sem regulamentação, limite por usuário, cancelamento devolve pontos e estoque, transição inválida |
| `CatalogoColetaSolicitacaoTest` | 7 | código duplicado, busca retorna só pontos que aceitam o material, material inexistente no ponto, horário inválido na coleta, protocolo de solicitação, problema em ponto exige ponto, finalização exige resposta |
| `ImportacaoExportacaoTest` | 12 | templates com chave de negócio e sem IDs internos, CSV com `;` e `,`, formato não suportado, mapeamento automático, validação de campos e relacionamentos, dia da semana/data, conversão de tipos, listas de códigos, CSV injection, geração XLSX/PDF, assinatura real de uploads |

## Backend – testes de integração (12)

| Classe | Testes | Fluxos |
|---|---:|---|
| `AutenticacaoPermissoesIT` | 5 | cadastro → e-mail → confirmação → login → refresh com rotação (reuso rejeitado); CPF/e-mail únicos; CPF nunca em texto puro; validação de entrada; consultas públicas sem login; RBAC por perfil (401/403); cadastro de funcionário só por admin e auditado |
| `FluxoEntregaIT` | 4 | **QR inválido, fora do raio, material não aceito, registro pendente sem pontos, reenvio idempotente, entrega repetida, cidadão não valida, aprovação com quantidade validada diferente, segunda aprovação negada (409), trigger impede UPDATE no livro, índice único impede 2º crédito, estorno e estorno duplicado**; pesagem obrigatória e limite diário; ponto inativo; resgate, saldo insuficiente e cancelamento com devolução |
| `ImportacaoExportacaoIT` | 3 | staging (nada gravado antes de confirmar), linha de exemplo ignorada, valor inválido, duplicidade no arquivo → conflito, confirmação única, bloqueio por hash do arquivo, modo somente novos × UPSERT, nenhuma exclusão por ausência, relacionamentos por código (pontos e `ponto_materiais`), relatório de erros, templates CSV/XLSX, exportação CSV/XLSX/PDF com permissões e sem CPF |

## Casos antifraude exigidos

| Caso | Teste(s) |
|---|---|
| QR Code inválido | `EntregaServiceTest.qrCodeInvalidoNaoRegistra`, `FluxoEntregaIT`, frontend `registrarEntrega.test` |
| Ponto inativo | `AntifraudeServiceTest.pontoInativoBloqueiaRegistro`, `FluxoEntregaIT.pontoInativoNaoAceitaRegistro` |
| Usuário fora do raio | `AntifraudeServiceTest.usuarioForaDoRaio`, `FluxoEntregaIT`, frontend |
| Entrega repetida | `AntifraudeServiceTest.entregaRepetidaNoMesmoPonto`, `FluxoEntregaIT` |
| Limite de registros atingido | `AntifraudeServiceTest.limiteDeRegistrosAtingido`, `FluxoEntregaIT.pesagemObrigatoriaELimiteDiario` |
| Pontos sem validação | `EntregaServiceTest.registroNuncaCreditaPontos`, `FluxoEntregaIT` (saldo 0 após registro) |
| Mesma entrega usada novamente | `EntregaServiceTest.entregaJaValidadaNaoGeraPontosNovamente`, `mesmaChaveDeIdempotenciaNaoDuplica`, `FluxoEntregaIT` (409 + índice único) |
| Estorno | `EntregaServiceTest.estornoGeraLancamentosCompensatorios`, `PontuacaoServiceTest`, `FluxoEntregaIT` |
| Quantidade diferente da validada | `EntregaServiceTest.aprovacaoCreditaComBaseNaQuantidadeValidada`, `FluxoEntregaIT` (10 declarados, 4 validados → 20 pts) |

## Frontend (32)

| Arquivo | Testes | Cobre |
|---|---:|---|
| `formato.test.ts` | 5 | CPF, senha, máscaras, distância, rótulos |
| `cliente.test.ts` | 4 | erros da API com campos, renovação automática de token após 401, logout quando a renovação falha, parâmetros de URL |
| `autenticacao.test.tsx` | 7 | validação do login, redirecionamento de cidadão e de funcionário, e-mail não confirmado; validação e envio do cadastro; CPF inválido |
| `consultas.test.tsx` | 4 | busca “Onde descartar?”, sem resultados, nova busca, programação da coleta e comunicados |
| `registrarEntrega.test.tsx` | 4 | fluxo completo de leitura de QR Code, QR inválido, localização negada, erro antifraude do servidor |
| `navegacaoAdmin.test.tsx` | 8 | rotas protegidas, menu por perfil, normalização/validação do CRUD, criação de registro |
| `importacao.test.tsx` | 1 | análise com duplicidades/erros, mapeamento e confirmação da importação |

## Erros encontrados e corrigidos durante os testes

1. **Importação:** validações de faixa (latitude, longitude, raio) eram ignoradas quando outra coluna da mesma
   linha já tinha erro — corrigido (`ImportacaoService.validarCampo`).
2. **Registrar entrega:** apagar a quantidade desmarcava o material — corrigido (seleção independente do valor).
3. **Modal:** o foco era “roubado” a cada renderização, impedindo digitar nos formulários do painel — corrigido.
4. **Navegação:** o efeito de rolar ao topo retornava um valor que o React tratava como função de limpeza, gerando
   erro em tempo de execução ao trocar de página — encontrado no teste manual no navegador e corrigido.
5. Menu do cabeçalho quebrava em larguras intermediárias — ajuste de breakpoint.
