CREATE TABLE entregas_obra (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao  TIMESTAMPTZ NOT NULL DEFAULT now(),
    ativo              BOOLEAN     NOT NULL DEFAULT true,
    orcamento_id       BIGINT      NOT NULL REFERENCES orcamentos (id),
    assinatura_png     BYTEA       NOT NULL,
    assinado_em        TIMESTAMPTZ NOT NULL DEFAULT now(),
    usuario_id         BIGINT      NOT NULL REFERENCES usuarios (id),
    CONSTRAINT uk_entregas_obra_orcamento UNIQUE (orcamento_id),
    CONSTRAINT ck_entregas_obra_tamanho CHECK (octet_length(assinatura_png) BETWEEN 1 AND 204800)
);
