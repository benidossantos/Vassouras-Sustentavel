# Segurança, antifraude e LGPD

## Autenticação e sessão

- Senhas com **BCrypt** (custo 12); política mínima: 8–72 caracteres com letras e números.
- Token de acesso **JWT HS256** com 30 minutos de validade (`JWT_ACCESS_MINUTES`), contendo apenas id, e-mail,
  tipo e perfis. Refresh token opaco de 7 dias, **armazenado somente como hash SHA-256**, com rotação a cada uso;
  reutilização de um refresh token já usado revoga todas as sessões do usuário.
- **Limite de tentativas de login:** 5 falhas bloqueiam a conta por 15 minutos; limitador por IP em login,
  cadastro, reenvio e recuperação de senha (HTTP 429).
- Confirmação de e-mail obrigatória para cidadãos; recuperação de senha com token de uso único (1 hora).
- Alterar a senha ou desativar uma conta revoga os refresh tokens.

## Autorização (RBAC)

Regras em dois níveis: por URL (`/api/admin/**` exige perfil de funcionário) e por método (`@PreAuthorize`), com
a matriz centralizada em `seguranca/Permissoes.java`. Não há cadastro público de funcionários. Exemplos:
operador de coleta não acessa entregas nem dados de cidadãos; gestor de campanhas não altera cadastros
ambientais; somente o administrador gerencia funcionários, auditoria, backup e o relatório com dados pessoais.

## Proteções da aplicação

| Ameaça | Mitigação |
|---|---|
| SQL Injection | JPA/Criteria com parâmetros; JDBC com `NamedParameterJdbcTemplate`; nomes de tabela da importação vêm de lista fechada |
| XSS | React escapa todo conteúdo; notícias são texto puro (sem HTML); CSP restritiva no Nginx e na API |
| CSRF | API stateless com token Bearer no cabeçalho (sem cookies de sessão) — o navegador não envia credenciais automaticamente |
| Clickjacking | `X-Frame-Options: DENY`, `frame-ancestors 'none'` |
| Upload malicioso | limite de 5 MB e 5 anexos; tipo detectado pela assinatura real (JPEG/PNG/WEBP); nome aleatório; armazenamento fora da pasta pública; download somente autenticado e autorizado, com `nosniff` |
| CSV/Excel injection | valores exportados iniciados por `= + - @` são neutralizados |
| Vazamento de erros | respostas padronizadas sem stack trace; `server.error.include-*: never` |
| Transporte | **HTTPS obrigatório em produção** (terminação TLS no proxy reverso); `forward-headers-strategy` habilitado |

## Antifraude do registro de entregas

O QR Code fixo é **apenas um identificador opaco do ponto** (`qr_token` aleatório, regenerável). Ele nunca autoriza
pontos. Verificações no backend:

1. Ponto existente, **ativo** e habilitado para registro.
2. Localização obrigatória; **distância (Haversine) ≤ raio configurável por ponto**.
3. Somente materiais **oficialmente aceitos** pelo ponto.
4. **Limite de registros** por usuário em 24 h (padrão 5) e intervalo mínimo no mesmo ponto (padrão 60 min).
5. **Chave de idempotência** por registro (reenvios não duplicam) e código único por entrega.
6. Indícios de fraude marcam a entrega como **suspeita** (vai para revisão): precisão do GPS ausente/ruim,
   coordenadas idênticas às do ponto (simulação), deslocamento incompatível desde a última entrega, quantidade
   acima do usual.
7. Suspeitas repetidas (padrão: 3 em 7 dias) geram **bloqueio temporário** dos registros (24 h), com desbloqueio
   manual pelo painel.
8. **Pontos somente após validação humana** (e pesagem, quando o ponto exige); aprovar entrega suspeita exige
   justificativa; o validador não pode validar a própria entrega.
9. **Limite de pontos por material e período** e validade dos pontos, configuráveis por regra.
10. Uma entrega nunca gera pontos duas vezes: bloqueio pessimista + checagem de estado + índice único no banco.
11. Data, hora, IP, navegador, coordenadas, precisão e distância ficam registrados; histórico de validações e
    auditoria permitem revisão posterior; estornos geram lançamentos compensatórios.

A localização enviada pelo navegador pode ser falsificada; por isso ela é tratada como indício e combinada com
validação por funcionário, pesagem e limites.

## LGPD

- **Minimização:** CPF usado apenas para impedir contas duplicadas; cifrado com AES-256-GCM (`cpf_cifrado`) e
  indexado por HMAC-SHA256 (`cpf_hash`); somente os 2 últimos dígitos são exibidos (`***.***.***-NN`). Nenhuma
  tela ou relatório exibe o CPF completo.
- Funcionários (exceto administrador) veem e-mail e telefone de cidadãos mascarados.
- Relatórios agregados sem dados pessoais; o relatório de cidadãos (sem CPF) é restrito ao administrador.
- Logs nunca registram CPF, senhas, tokens ou o conteúdo de e-mails com links.
- Consentimento registrado no cadastro (`consentimento_em`); política de privacidade e termos disponíveis no site.
- Localização usada apenas no momento do registro da entrega/solicitação, mediante permissão do navegador.
- Auditoria imutável das operações administrativas (quem, quando, o quê, IP).
