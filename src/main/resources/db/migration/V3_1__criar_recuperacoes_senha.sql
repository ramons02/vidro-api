CREATE TABLE recuperacoes_senha (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao  TIMESTAMPTZ NOT NULL DEFAULT now(),
    ativo              BOOLEAN     NOT NULL DEFAULT true,
    usuario_id         BIGINT      NOT NULL REFERENCES usuarios (id),
    token_hash         CHAR(64)    NOT NULL,
    expira_em          TIMESTAMPTZ NOT NULL,
    usado_em           TIMESTAMPTZ,
    CONSTRAINT uk_recuperacoes_token UNIQUE (token_hash)
);

CREATE INDEX ix_recuperacoes_usuario ON recuperacoes_senha (usuario_id, data_hora_criacao DESC);
