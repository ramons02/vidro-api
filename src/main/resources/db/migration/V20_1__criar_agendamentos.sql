CREATE TABLE agendamentos (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    ativo              BOOLEAN      NOT NULL DEFAULT true,
    tipo               VARCHAR(10)  NOT NULL,
    cliente_id         BIGINT       NOT NULL REFERENCES clientes (id),
    orcamento_id       BIGINT       REFERENCES orcamentos (id),
    data               DATE         NOT NULL,
    hora               TIME         NOT NULL,
    endereco           VARCHAR(200) NOT NULL,
    observacao         VARCHAR(200),
    situacao           VARCHAR(10)  NOT NULL DEFAULT 'AGENDADO',
    cancelado_em       TIMESTAMPTZ,
    usuario_id         BIGINT       NOT NULL REFERENCES usuarios (id),
    CONSTRAINT ck_agend_tipo      CHECK (tipo IN ('MEDICAO','INSTALACAO')),
    CONSTRAINT ck_agend_situacao  CHECK (situacao IN ('AGENDADO','CANCELADO')),
    CONSTRAINT ck_agend_cancelado CHECK ((situacao = 'CANCELADO') = (cancelado_em IS NOT NULL)),
    CONSTRAINT ck_agend_endereco  CHECK (length(btrim(endereco)) > 0)
);
CREATE INDEX ix_agend_data_hora ON agendamentos (data, hora, id) WHERE ativo;
CREATE INDEX ix_agend_orcamento ON agendamentos (orcamento_id) WHERE ativo AND orcamento_id IS NOT NULL;
