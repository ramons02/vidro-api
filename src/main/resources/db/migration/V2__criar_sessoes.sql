CREATE TABLE sessoes (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao  TIMESTAMPTZ NOT NULL DEFAULT now(),
    ativo              BOOLEAN     NOT NULL DEFAULT true,
    usuario_id         BIGINT      NOT NULL REFERENCES usuarios (id),
    token_hash         CHAR(64)    NOT NULL,
    manter_conectado   BOOLEAN     NOT NULL DEFAULT false,
    expira_em          TIMESTAMPTZ NOT NULL,
    revogada_em        TIMESTAMPTZ,
    CONSTRAINT uk_sessoes_token UNIQUE (token_hash)
);

CREATE INDEX ix_sessoes_usuario ON sessoes (usuario_id) WHERE revogada_em IS NULL;
