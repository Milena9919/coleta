-- Executado automaticamente pelo PostgreSQL na primeira vez que o container sobe.
-- Um banco só (como no diagrama), mas cada consumidor tem as SUAS tabelas.

-- Comum: controle de idempotência. Chave (consumidor, event_id) => cada consumidor
-- aplica o efeito de um evento no máximo UMA vez.
CREATE TABLE eventos_processados (
    consumidor     VARCHAR(40)  NOT NULL,
    event_id       VARCHAR(64)  NOT NULL,
    instancia      VARCHAR(40)  NOT NULL,
    processado_em  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    PRIMARY KEY (consumidor, event_id)
);

-- 1. Operação de coleta
CREATE TABLE operacao_coletas_encerradas (
    event_id            VARCHAR(64) PRIMARY KEY,
    coleta_id           VARCHAR(40),
    rota                VARCHAR(40),
    ponto_recolhimento  VARCHAR(120),
    regiao              VARCHAR(40),
    peso_kg             NUMERIC(10,1),
    encerrada_em        TIMESTAMPTZ,
    registrado_em       TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 2. Comunicação municipal
CREATE TABLE comunicacao_avisos (
    id             SERIAL PRIMARY KEY,
    event_id       VARCHAR(64) NOT NULL,
    tipo           VARCHAR(60) NOT NULL,
    mensagem       TEXT        NOT NULL,
    registrado_em  TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 3. Central de triagem
CREATE TABLE triagem_resultados (
    id             SERIAL PRIMARY KEY,
    event_id       VARCHAR(64) NOT NULL,
    lote_id        VARCHAR(40),
    coleta_id      VARCHAR(40),
    material       VARCHAR(40),
    resultado      VARCHAR(40) NOT NULL,
    motivo         TEXT,
    registrado_em  TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 4. Auditoria municipal (consultável por id, tipo e horário -> índices)
CREATE TABLE auditoria_eventos (
    event_id     VARCHAR(64) PRIMARY KEY,
    tipo         VARCHAR(60) NOT NULL,
    ocorrido_em  TIMESTAMPTZ NOT NULL,
    recebido_em  TIMESTAMPTZ NOT NULL DEFAULT now(),
    payload      JSONB       NOT NULL
);
CREATE INDEX idx_auditoria_tipo ON auditoria_eventos (tipo);
CREATE INDEX idx_auditoria_ocorrido ON auditoria_eventos (ocorrido_em);

-- 5. Indicadores ambientais
CREATE TABLE indicadores_peso_regiao (
    regiao              VARCHAR(40) PRIMARY KEY,
    peso_total_kg       NUMERIC(12,1) NOT NULL,
    quantidade_coletas  INTEGER       NOT NULL,
    atualizado_em       TIMESTAMPTZ   NOT NULL DEFAULT now()
);
