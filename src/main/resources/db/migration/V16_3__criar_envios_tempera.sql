CREATE TABLE envios_tempera (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao  TIMESTAMPTZ NOT NULL DEFAULT now(),
    ativo              BOOLEAN     NOT NULL DEFAULT true,
    orcamento_id       BIGINT      NOT NULL REFERENCES orcamentos (id),
    fornecedor_id      BIGINT,
    canal              VARCHAR(10) NOT NULL,
    enviado_em         TIMESTAMPTZ NOT NULL DEFAULT now(),
    usuario_id         BIGINT      NOT NULL REFERENCES usuarios (id),
    CONSTRAINT ck_envios_tempera_canal CHECK (canal IN ('PDF','WHATSAPP'))
);
CREATE INDEX ix_envios_tempera_orcamento ON envios_tempera (orcamento_id);
