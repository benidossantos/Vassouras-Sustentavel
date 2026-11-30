-- =====================================================================
-- Vassouras Sustentável - Esquema inicial
-- PostgreSQL 16+
-- =====================================================================

-- ---------------------------------------------------------------------
-- Acesso: perfis, usuários, funcionários, tokens
-- ---------------------------------------------------------------------
CREATE TABLE perfis (
    id          BIGSERIAL PRIMARY KEY,
    codigo      VARCHAR(40)  NOT NULL UNIQUE,
    nome        VARCHAR(100) NOT NULL,
    descricao   VARCHAR(500)
);

CREATE TABLE bairros (
    id            BIGSERIAL PRIMARY KEY,
    codigo        VARCHAR(40)  NOT NULL UNIQUE,
    nome          VARCHAR(120) NOT NULL,
    regiao        VARCHAR(80),
    zona          VARCHAR(20)  NOT NULL DEFAULT 'URBANA' CHECK (zona IN ('URBANA','RURAL')),
    latitude      NUMERIC(10,7),
    longitude     NUMERIC(10,7),
    ativo         BOOLEAN      NOT NULL DEFAULT TRUE,
    dado_demonstracao BOOLEAN  NOT NULL DEFAULT FALSE,
    criado_em     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE usuarios (
    id                      BIGSERIAL PRIMARY KEY,
    tipo                    VARCHAR(20)  NOT NULL CHECK (tipo IN ('CIDADAO','FUNCIONARIO')),
    nome                    VARCHAR(150) NOT NULL,
    email                   VARCHAR(180) NOT NULL,
    senha_hash              VARCHAR(100) NOT NULL,
    cpf_hash                VARCHAR(64),
    cpf_cifrado             VARCHAR(255),
    cpf_final               VARCHAR(2),
    telefone                VARCHAR(20),
    bairro_id               BIGINT REFERENCES bairros(id),
    endereco                VARCHAR(255),
    email_confirmado        BOOLEAN      NOT NULL DEFAULT FALSE,
    status                  VARCHAR(20)  NOT NULL DEFAULT 'ATIVO' CHECK (status IN ('ATIVO','INATIVO','BLOQUEADO')),
    tentativas_login        INT          NOT NULL DEFAULT 0,
    bloqueado_ate           TIMESTAMPTZ,
    entregas_bloqueadas_ate TIMESTAMPTZ,
    consentimento_em        TIMESTAMPTZ,
    ultimo_acesso_em        TIMESTAMPTZ,
    criado_em               TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_usuarios_email UNIQUE (email),
    CONSTRAINT uk_usuarios_cpf_hash UNIQUE (cpf_hash),
    CONSTRAINT ck_cidadao_cpf CHECK (tipo <> 'CIDADAO' OR cpf_hash IS NOT NULL)
);

CREATE TABLE usuario_perfis (
    usuario_id BIGINT NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    perfil_id  BIGINT NOT NULL REFERENCES perfis(id),
    PRIMARY KEY (usuario_id, perfil_id)
);

CREATE TABLE funcionarios (
    id                 BIGSERIAL PRIMARY KEY,
    usuario_id         BIGINT       NOT NULL UNIQUE REFERENCES usuarios(id) ON DELETE CASCADE,
    matricula          VARCHAR(40)  UNIQUE,
    setor              VARCHAR(120) NOT NULL,
    cargo              VARCHAR(120) NOT NULL,
    criado_por_id      BIGINT REFERENCES usuarios(id),
    criado_em          TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE tokens_usuario (
    id          BIGSERIAL PRIMARY KEY,
    usuario_id  BIGINT       NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    tipo        VARCHAR(30)  NOT NULL CHECK (tipo IN ('CONFIRMACAO_EMAIL','RECUPERACAO_SENHA','REFRESH')),
    token_hash  VARCHAR(64)  NOT NULL UNIQUE,
    expira_em   TIMESTAMPTZ  NOT NULL,
    usado_em    TIMESTAMPTZ,
    criado_em   TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_tokens_usuario ON tokens_usuario(usuario_id, tipo);

-- ---------------------------------------------------------------------
-- Materiais e pontos de entrega (PEV)
-- ---------------------------------------------------------------------
CREATE TABLE materiais (
    id                    BIGSERIAL PRIMARY KEY,
    codigo                VARCHAR(40)  NOT NULL UNIQUE,
    nome                  VARCHAR(120) NOT NULL,
    categoria             VARCHAR(40)  NOT NULL CHECK (categoria IN ('RECICLAVEL_SECO','ORGANICO','PERIGOSO','ELETRONICO','OLEO','VOLUMOSO','OUTRO')),
    descricao             VARCHAR(1000),
    orientacoes_descarte  TEXT,
    unidade_medida        VARCHAR(10)  NOT NULL CHECK (unidade_medida IN ('KG','LITRO','UNIDADE')),
    palavras_chave        VARCHAR(500),
    ativo                 BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em             TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em         TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE pontos_entrega (
    id                     BIGSERIAL PRIMARY KEY,
    codigo                 VARCHAR(40)   NOT NULL UNIQUE,
    nome                   VARCHAR(150)  NOT NULL,
    tipo                   VARCHAR(30)   NOT NULL DEFAULT 'PEV' CHECK (tipo IN ('PEV','ECOPONTO','COOPERATIVA','PARCEIRO','PREDIO_PUBLICO')),
    descricao              VARCHAR(1000),
    endereco               VARCHAR(255)  NOT NULL,
    bairro_id              BIGINT        NOT NULL REFERENCES bairros(id),
    latitude               NUMERIC(10,7) NOT NULL CHECK (latitude BETWEEN -90 AND 90),
    longitude              NUMERIC(10,7) NOT NULL CHECK (longitude BETWEEN -180 AND 180),
    raio_metros            INT           NOT NULL DEFAULT 100 CHECK (raio_metros BETWEEN 10 AND 5000),
    horario_funcionamento  VARCHAR(255),
    telefone               VARCHAR(20),
    responsavel            VARCHAR(150),
    modo_validacao         VARCHAR(30)   NOT NULL DEFAULT 'FUNCIONARIO' CHECK (modo_validacao IN ('FUNCIONARIO','PESAGEM')),
    aceita_registro        BOOLEAN       NOT NULL DEFAULT TRUE,
    qr_token               VARCHAR(64)   NOT NULL UNIQUE,
    status                 VARCHAR(20)   NOT NULL DEFAULT 'ATIVO' CHECK (status IN ('ATIVO','INATIVO','MANUTENCAO')),
    dado_demonstracao      BOOLEAN       NOT NULL DEFAULT FALSE,
    criado_em              TIMESTAMPTZ   NOT NULL DEFAULT now(),
    atualizado_em          TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX ix_pontos_bairro ON pontos_entrega(bairro_id);

CREATE TABLE ponto_materiais (
    ponto_id     BIGINT NOT NULL REFERENCES pontos_entrega(id) ON DELETE CASCADE,
    material_id  BIGINT NOT NULL REFERENCES materiais(id),
    observacao   VARCHAR(255),
    PRIMARY KEY (ponto_id, material_id)
);

-- ---------------------------------------------------------------------
-- Coleta seletiva: veículos, equipes, rotas, programações, comunicados
-- ---------------------------------------------------------------------
CREATE TABLE veiculos (
    id           BIGSERIAL PRIMARY KEY,
    codigo       VARCHAR(40)  NOT NULL UNIQUE,
    placa        VARCHAR(10)  NOT NULL UNIQUE,
    modelo       VARCHAR(120),
    tipo         VARCHAR(60),
    capacidade_kg NUMERIC(10,2),
    ativo        BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE equipes (
    id           BIGSERIAL PRIMARY KEY,
    codigo       VARCHAR(40)  NOT NULL UNIQUE,
    nome         VARCHAR(120) NOT NULL,
    responsavel  VARCHAR(150),
    telefone     VARCHAR(20),
    quantidade_membros INT,
    ativo        BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE rotas (
    id           BIGSERIAL PRIMARY KEY,
    codigo       VARCHAR(40)  NOT NULL UNIQUE,
    nome         VARCHAR(150) NOT NULL,
    descricao    VARCHAR(1000),
    tipo_coleta  VARCHAR(30)  NOT NULL DEFAULT 'SELETIVA' CHECK (tipo_coleta IN ('SELETIVA','ORGANICA','ESPECIAL','VOLUMOSOS')),
    ativo        BOOLEAN      NOT NULL DEFAULT TRUE,
    dado_demonstracao BOOLEAN NOT NULL DEFAULT FALSE,
    criado_em    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE rota_bairros (
    rota_id   BIGINT NOT NULL REFERENCES rotas(id) ON DELETE CASCADE,
    bairro_id BIGINT NOT NULL REFERENCES bairros(id),
    ordem     INT,
    PRIMARY KEY (rota_id, bairro_id)
);

CREATE TABLE programacoes_coleta (
    id           BIGSERIAL PRIMARY KEY,
    codigo       VARCHAR(40)  NOT NULL UNIQUE,
    rota_id      BIGINT       NOT NULL REFERENCES rotas(id),
    dia_semana   SMALLINT     NOT NULL CHECK (dia_semana BETWEEN 1 AND 7),
    hora_inicio  TIME,
    hora_fim     TIME,
    equipe_id    BIGINT REFERENCES equipes(id),
    veiculo_id   BIGINT REFERENCES veiculos(id),
    status       VARCHAR(20)  NOT NULL DEFAULT 'ATIVA' CHECK (status IN ('ATIVA','SUSPENSA','ALTERADA','ENCERRADA')),
    observacao   VARCHAR(500),
    vigencia_inicio DATE,
    vigencia_fim    DATE,
    criado_em    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_prog_horario CHECK (hora_fim IS NULL OR hora_inicio IS NULL OR hora_fim > hora_inicio)
);

CREATE TABLE programacao_materiais (
    programacao_id BIGINT NOT NULL REFERENCES programacoes_coleta(id) ON DELETE CASCADE,
    material_id    BIGINT NOT NULL REFERENCES materiais(id),
    PRIMARY KEY (programacao_id, material_id)
);

CREATE TABLE comunicados_coleta (
    id            BIGSERIAL PRIMARY KEY,
    titulo        VARCHAR(200) NOT NULL,
    mensagem      TEXT         NOT NULL,
    rota_id       BIGINT REFERENCES rotas(id),
    bairro_id     BIGINT REFERENCES bairros(id),
    data_inicio   DATE         NOT NULL,
    data_fim      DATE,
    ativo         BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_por_id BIGINT REFERENCES usuarios(id),
    criado_em     TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE registros_coleta (
    id            BIGSERIAL PRIMARY KEY,
    codigo        VARCHAR(60)  NOT NULL UNIQUE,
    data_coleta   DATE         NOT NULL,
    rota_id       BIGINT REFERENCES rotas(id),
    bairro_id     BIGINT REFERENCES bairros(id),
    ponto_id      BIGINT REFERENCES pontos_entrega(id),
    material_id   BIGINT       NOT NULL REFERENCES materiais(id),
    quantidade    NUMERIC(12,3) NOT NULL CHECK (quantidade >= 0),
    tipo_quantidade VARCHAR(20) NOT NULL DEFAULT 'PESADA' CHECK (tipo_quantidade IN ('DECLARADA','VALIDADA','PESADA')),
    origem        VARCHAR(30)  NOT NULL DEFAULT 'IMPORTACAO',
    observacao    VARCHAR(500),
    criado_em     TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------
-- Campanhas e pontuação
-- ---------------------------------------------------------------------
CREATE TABLE campanhas (
    id              BIGSERIAL PRIMARY KEY,
    titulo          VARCHAR(200) NOT NULL,
    slug            VARCHAR(200) NOT NULL UNIQUE,
    resumo          VARCHAR(500),
    descricao       TEXT,
    imagem_url      VARCHAR(500),
    data_inicio     DATE         NOT NULL,
    data_fim        DATE         NOT NULL,
    pontos_participacao INT      NOT NULL DEFAULT 0 CHECK (pontos_participacao >= 0),
    vagas           INT,
    destaque_home   BOOLEAN      NOT NULL DEFAULT FALSE,
    status          VARCHAR(20)  NOT NULL DEFAULT 'RASCUNHO' CHECK (status IN ('RASCUNHO','PUBLICADA','ENCERRADA','CANCELADA')),
    dado_demonstracao BOOLEAN    NOT NULL DEFAULT FALSE,
    criado_por_id   BIGINT REFERENCES usuarios(id),
    criado_em       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_campanha_periodo CHECK (data_fim >= data_inicio)
);

CREATE TABLE campanha_participacoes (
    id            BIGSERIAL PRIMARY KEY,
    campanha_id   BIGINT       NOT NULL REFERENCES campanhas(id),
    usuario_id    BIGINT       NOT NULL REFERENCES usuarios(id),
    status        VARCHAR(20)  NOT NULL DEFAULT 'INSCRITO' CHECK (status IN ('INSCRITO','CONFIRMADO','CANCELADO')),
    confirmado_por_id BIGINT REFERENCES usuarios(id),
    confirmado_em TIMESTAMPTZ,
    criado_em     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_participacao UNIQUE (campanha_id, usuario_id)
);

CREATE TABLE regras_pontuacao (
    id                 BIGSERIAL PRIMARY KEY,
    codigo             VARCHAR(40)  NOT NULL UNIQUE,
    nome               VARCHAR(150) NOT NULL,
    tipo_atividade     VARCHAR(30)  NOT NULL CHECK (tipo_atividade IN ('ENTREGA_MATERIAL','CAMPANHA','OUTRA')),
    material_id        BIGINT REFERENCES materiais(id),
    pontos_por_unidade NUMERIC(10,2) NOT NULL CHECK (pontos_por_unidade >= 0),
    limite_pontos_periodo INT CHECK (limite_pontos_periodo IS NULL OR limite_pontos_periodo > 0),
    periodo_limite_dias   INT CHECK (periodo_limite_dias IS NULL OR periodo_limite_dias > 0),
    validade_dias      INT CHECK (validade_dias IS NULL OR validade_dias > 0),
    vigencia_inicio    DATE,
    vigencia_fim       DATE,
    ativa              BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_regra_material CHECK (tipo_atividade <> 'ENTREGA_MATERIAL' OR material_id IS NOT NULL)
);

-- ---------------------------------------------------------------------
-- Entregas, validações, pesagens
-- ---------------------------------------------------------------------
CREATE TABLE entregas (
    id                  BIGSERIAL PRIMARY KEY,
    codigo              VARCHAR(40)   NOT NULL UNIQUE,
    chave_idempotencia  VARCHAR(64)   NOT NULL,
    usuario_id          BIGINT        NOT NULL REFERENCES usuarios(id),
    ponto_id            BIGINT        NOT NULL REFERENCES pontos_entrega(id),
    latitude            NUMERIC(10,7),
    longitude           NUMERIC(10,7),
    precisao_metros     NUMERIC(10,2),
    distancia_metros    NUMERIC(10,2),
    status              VARCHAR(20)   NOT NULL DEFAULT 'PENDENTE' CHECK (status IN ('PENDENTE','EM_REVISAO','APROVADA','RECUSADA','ESTORNADA')),
    suspeita            BOOLEAN       NOT NULL DEFAULT FALSE,
    motivos_suspeita    VARCHAR(1000),
    ip_origem           VARCHAR(64),
    user_agent          VARCHAR(300),
    pontos_creditados   INT           NOT NULL DEFAULT 0,
    criado_em           TIMESTAMPTZ   NOT NULL DEFAULT now(),
    atualizado_em       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uk_entrega_idempotencia UNIQUE (usuario_id, chave_idempotencia)
);
CREATE INDEX ix_entregas_usuario ON entregas(usuario_id, criado_em);
CREATE INDEX ix_entregas_ponto ON entregas(ponto_id, criado_em);
CREATE INDEX ix_entregas_status ON entregas(status);

CREATE TABLE entrega_itens (
    id                   BIGSERIAL PRIMARY KEY,
    entrega_id           BIGINT        NOT NULL REFERENCES entregas(id) ON DELETE CASCADE,
    material_id          BIGINT        NOT NULL REFERENCES materiais(id),
    quantidade_declarada NUMERIC(12,3) NOT NULL CHECK (quantidade_declarada > 0),
    quantidade_validada  NUMERIC(12,3) CHECK (quantidade_validada >= 0),
    pontos               INT           NOT NULL DEFAULT 0,
    CONSTRAINT uk_entrega_item_material UNIQUE (entrega_id, material_id)
);

CREATE TABLE validacoes_entrega (
    id              BIGSERIAL PRIMARY KEY,
    entrega_id      BIGINT       NOT NULL REFERENCES entregas(id),
    validador_id    BIGINT       NOT NULL REFERENCES usuarios(id),
    decisao         VARCHAR(20)  NOT NULL CHECK (decisao IN ('APROVADA','RECUSADA','EM_REVISAO','ESTORNADA')),
    justificativa   VARCHAR(1000),
    criado_em       TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_validacoes_entrega ON validacoes_entrega(entrega_id);

CREATE TABLE pesagens (
    id             BIGSERIAL PRIMARY KEY,
    entrega_id     BIGINT        REFERENCES entregas(id),
    ponto_id       BIGINT        REFERENCES pontos_entrega(id),
    material_id    BIGINT        NOT NULL REFERENCES materiais(id),
    peso_kg        NUMERIC(12,3) NOT NULL CHECK (peso_kg >= 0),
    responsavel_id BIGINT        NOT NULL REFERENCES usuarios(id),
    equipamento    VARCHAR(120),
    observacao     VARCHAR(500),
    criado_em      TIMESTAMPTZ   NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------
-- Recompensas
-- ---------------------------------------------------------------------
CREATE TABLE parceiros (
    id          BIGSERIAL PRIMARY KEY,
    nome        VARCHAR(150) NOT NULL,
    cnpj        VARCHAR(18)  UNIQUE,
    contato     VARCHAR(150),
    telefone    VARCHAR(20),
    email       VARCHAR(180),
    endereco    VARCHAR(255),
    ativo       BOOLEAN      NOT NULL DEFAULT TRUE,
    dado_demonstracao BOOLEAN NOT NULL DEFAULT FALSE,
    criado_em   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE recompensas (
    id              BIGSERIAL PRIMARY KEY,
    nome            VARCHAR(150) NOT NULL,
    descricao       VARCHAR(1000),
    tipo            VARCHAR(30)  NOT NULL CHECK (tipo IN ('SELO','CERTIFICADO','BRINDE','DESCONTO_PARCEIRO','BENEFICIO_MUNICIPAL')),
    custo_pontos    INT          NOT NULL CHECK (custo_pontos > 0),
    estoque         INT CHECK (estoque IS NULL OR estoque >= 0),
    limite_por_usuario INT CHECK (limite_por_usuario IS NULL OR limite_por_usuario > 0),
    parceiro_id     BIGINT REFERENCES parceiros(id),
    imagem_url      VARCHAR(500),
    requer_regulamentacao BOOLEAN NOT NULL DEFAULT FALSE,
    regulamentacao_ref VARCHAR(255),
    ativa           BOOLEAN      NOT NULL DEFAULT TRUE,
    dado_demonstracao BOOLEAN    NOT NULL DEFAULT FALSE,
    criado_em       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_beneficio_municipal CHECK (tipo <> 'BENEFICIO_MUNICIPAL' OR requer_regulamentacao = TRUE)
);

CREATE TABLE resgates (
    id              BIGSERIAL PRIMARY KEY,
    codigo          VARCHAR(40)  NOT NULL UNIQUE,
    usuario_id      BIGINT       NOT NULL REFERENCES usuarios(id),
    recompensa_id   BIGINT       NOT NULL REFERENCES recompensas(id),
    custo_pontos    INT          NOT NULL CHECK (custo_pontos > 0),
    status          VARCHAR(20)  NOT NULL DEFAULT 'SOLICITADO' CHECK (status IN ('SOLICITADO','APROVADO','ENTREGUE','CANCELADO')),
    justificativa   VARCHAR(1000),
    analisado_por_id BIGINT REFERENCES usuarios(id),
    analisado_em    TIMESTAMPTZ,
    criado_em       TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------
-- Livro de movimentações de pontos (append-only)
-- ---------------------------------------------------------------------
CREATE TABLE movimentacoes_pontos (
    id               BIGSERIAL PRIMARY KEY,
    usuario_id       BIGINT       NOT NULL REFERENCES usuarios(id),
    tipo             VARCHAR(20)  NOT NULL CHECK (tipo IN ('CREDITO','DEBITO','ESTORNO','EXPIRACAO')),
    pontos           INT          NOT NULL CHECK (pontos <> 0),
    origem_tipo      VARCHAR(30)  NOT NULL CHECK (origem_tipo IN ('ENTREGA','CAMPANHA','RESGATE','ATIVIDADE','AJUSTE')),
    origem_id        BIGINT,
    regra_id         BIGINT REFERENCES regras_pontuacao(id),
    material_id      BIGINT REFERENCES materiais(id),
    movimentacao_referencia_id BIGINT REFERENCES movimentacoes_pontos(id),
    descricao        VARCHAR(500) NOT NULL,
    expira_em        TIMESTAMPTZ,
    criado_por_id    BIGINT REFERENCES usuarios(id),
    criado_em        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_sinal_movimentacao CHECK (
        (tipo = 'CREDITO' AND pontos > 0) OR (tipo IN ('DEBITO','EXPIRACAO') AND pontos < 0) OR (tipo = 'ESTORNO')
    )
);
CREATE INDEX ix_mov_usuario ON movimentacoes_pontos(usuario_id, criado_em);
-- Um mesmo evento de origem (ex.: uma entrega) só pode gerar um crédito por material
CREATE UNIQUE INDEX uk_mov_credito_origem ON movimentacoes_pontos(origem_tipo, origem_id, COALESCE(material_id, 0))
    WHERE tipo = 'CREDITO' AND origem_id IS NOT NULL;
-- Um mesmo resgate só gera um débito
CREATE UNIQUE INDEX uk_mov_debito_origem ON movimentacoes_pontos(origem_tipo, origem_id)
    WHERE tipo = 'DEBITO' AND origem_id IS NOT NULL;
-- Um lançamento só pode ser estornado / expirado uma vez
CREATE UNIQUE INDEX uk_mov_estorno_ref ON movimentacoes_pontos(movimentacao_referencia_id)
    WHERE movimentacao_referencia_id IS NOT NULL;

CREATE OR REPLACE FUNCTION fn_bloquear_alteracao_movimentacao() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'movimentacoes_pontos é um livro imutável: utilize lançamentos de estorno';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_movimentacoes_imutaveis
    BEFORE UPDATE OR DELETE ON movimentacoes_pontos
    FOR EACH ROW EXECUTE FUNCTION fn_bloquear_alteracao_movimentacao();

-- ---------------------------------------------------------------------
-- Conteúdo: notícias
-- ---------------------------------------------------------------------
CREATE TABLE noticias (
    id             BIGSERIAL PRIMARY KEY,
    titulo         VARCHAR(200) NOT NULL,
    slug           VARCHAR(200) NOT NULL UNIQUE,
    resumo         VARCHAR(500),
    conteudo       TEXT         NOT NULL,
    imagem_url     VARCHAR(500),
    categoria      VARCHAR(40)  NOT NULL DEFAULT 'NOTICIA' CHECK (categoria IN ('NOTICIA','EDUCACAO','INICIATIVA','COMUNICADO')),
    destaque_home  BOOLEAN      NOT NULL DEFAULT FALSE,
    status         VARCHAR(20)  NOT NULL DEFAULT 'RASCUNHO' CHECK (status IN ('RASCUNHO','PUBLICADA','ARQUIVADA')),
    publicado_em   TIMESTAMPTZ,
    dado_demonstracao BOOLEAN   NOT NULL DEFAULT FALSE,
    autor_id       BIGINT REFERENCES usuarios(id),
    criado_em      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------
-- Solicitações / ocorrências
-- ---------------------------------------------------------------------
CREATE SEQUENCE seq_protocolo START 1;

CREATE TABLE solicitacoes (
    id              BIGSERIAL PRIMARY KEY,
    protocolo       VARCHAR(30)  NOT NULL UNIQUE,
    usuario_id      BIGINT       NOT NULL REFERENCES usuarios(id),
    tipo            VARCHAR(40)  NOT NULL CHECK (tipo IN ('DESCARTE_IRREGULAR','PROBLEMA_PONTO','SOLICITAR_RECOLHIMENTO','SUGERIR_PONTO','SUGESTAO')),
    titulo          VARCHAR(200) NOT NULL,
    descricao       TEXT         NOT NULL,
    bairro_id       BIGINT REFERENCES bairros(id),
    ponto_id        BIGINT REFERENCES pontos_entrega(id),
    endereco        VARCHAR(255),
    latitude        NUMERIC(10,7),
    longitude       NUMERIC(10,7),
    prioridade      VARCHAR(20)  NOT NULL DEFAULT 'NORMAL' CHECK (prioridade IN ('BAIXA','NORMAL','ALTA','URGENTE')),
    classificacao   VARCHAR(100),
    status          VARCHAR(20)  NOT NULL DEFAULT 'ABERTA' CHECK (status IN ('ABERTA','EM_ANALISE','EM_ANDAMENTO','RESOLVIDA','INDEFERIDA','CANCELADA')),
    responsavel_id  BIGINT REFERENCES usuarios(id),
    criado_em       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    atualizado_em   TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_solicitacoes_usuario ON solicitacoes(usuario_id);
CREATE INDEX ix_solicitacoes_status ON solicitacoes(status);

CREATE TABLE solicitacao_historico (
    id              BIGSERIAL PRIMARY KEY,
    solicitacao_id  BIGINT       NOT NULL REFERENCES solicitacoes(id) ON DELETE CASCADE,
    autor_id        BIGINT       NOT NULL REFERENCES usuarios(id),
    status_anterior VARCHAR(20),
    status_novo     VARCHAR(20),
    mensagem        TEXT,
    visivel_cidadao BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em       TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE anexos (
    id              BIGSERIAL PRIMARY KEY,
    entidade        VARCHAR(40)  NOT NULL CHECK (entidade IN ('SOLICITACAO','ENTREGA','NOTICIA','CAMPANHA')),
    entidade_id     BIGINT       NOT NULL,
    nome_original   VARCHAR(255) NOT NULL,
    nome_armazenado VARCHAR(100) NOT NULL UNIQUE,
    content_type    VARCHAR(100) NOT NULL,
    tamanho_bytes   BIGINT       NOT NULL CHECK (tamanho_bytes > 0),
    sha256          VARCHAR(64)  NOT NULL,
    publico         BOOLEAN      NOT NULL DEFAULT FALSE,
    enviado_por_id  BIGINT       NOT NULL REFERENCES usuarios(id),
    criado_em       TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_anexos_entidade ON anexos(entidade, entidade_id);

CREATE TABLE notificacoes (
    id          BIGSERIAL PRIMARY KEY,
    usuario_id  BIGINT       NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    titulo      VARCHAR(200) NOT NULL,
    mensagem    VARCHAR(1000) NOT NULL,
    link        VARCHAR(300),
    lida        BOOLEAN      NOT NULL DEFAULT FALSE,
    criado_em   TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_notificacoes_usuario ON notificacoes(usuario_id, lida);

-- ---------------------------------------------------------------------
-- Auditoria
-- ---------------------------------------------------------------------
CREATE TABLE auditoria (
    id           BIGSERIAL PRIMARY KEY,
    usuario_id   BIGINT REFERENCES usuarios(id),
    usuario_email VARCHAR(180),
    acao         VARCHAR(60)  NOT NULL,
    entidade     VARCHAR(60)  NOT NULL,
    entidade_id  VARCHAR(60),
    detalhes     TEXT,
    ip_origem    VARCHAR(64),
    criado_em    TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_auditoria_entidade ON auditoria(entidade, entidade_id);
CREATE INDEX ix_auditoria_data ON auditoria(criado_em);

-- ---------------------------------------------------------------------
-- Importação (staging)
-- ---------------------------------------------------------------------
CREATE TABLE importacoes (
    id               BIGSERIAL PRIMARY KEY,
    lote             VARCHAR(40)  NOT NULL UNIQUE,
    tipo             VARCHAR(40)  NOT NULL,
    nome_arquivo     VARCHAR(255) NOT NULL,
    hash_arquivo     VARCHAR(64)  NOT NULL,
    modo             VARCHAR(20)  NOT NULL CHECK (modo IN ('UPSERT','SOMENTE_NOVOS')),
    status           VARCHAR(20)  NOT NULL CHECK (status IN ('ANALISADA','IMPORTADA','CANCELADA','FALHOU')),
    mapeamento       TEXT,
    total_linhas     INT NOT NULL DEFAULT 0,
    inseridos        INT NOT NULL DEFAULT 0,
    atualizados      INT NOT NULL DEFAULT 0,
    ignorados        INT NOT NULL DEFAULT 0,
    rejeitados       INT NOT NULL DEFAULT 0,
    conflitos        INT NOT NULL DEFAULT 0,
    mensagem         VARCHAR(1000),
    responsavel_id   BIGINT       NOT NULL REFERENCES usuarios(id),
    criado_em        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    concluido_em     TIMESTAMPTZ
);
-- O mesmo arquivo não pode ser importado duas vezes para o mesmo tipo
CREATE UNIQUE INDEX uk_importacao_hash_concluida ON importacoes(tipo, hash_arquivo) WHERE status = 'IMPORTADA';

CREATE TABLE itens_importacao (
    id              BIGSERIAL PRIMARY KEY,
    importacao_id   BIGINT       NOT NULL REFERENCES importacoes(id) ON DELETE CASCADE,
    linha           INT          NOT NULL,
    chave_negocio   VARCHAR(120),
    dados           TEXT         NOT NULL,
    acao            VARCHAR(20)  NOT NULL CHECK (acao IN ('NOVO','ATUALIZAR','IGNORAR','INVALIDO','CONFLITO')),
    erros           TEXT,
    resultado       VARCHAR(20),
    CONSTRAINT uk_item_linha UNIQUE (importacao_id, linha)
);
CREATE INDEX ix_itens_importacao ON itens_importacao(importacao_id, acao);
