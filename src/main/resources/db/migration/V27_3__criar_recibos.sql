CREATE SEQUENCE recibos_numero_seq START 1;

CREATE TABLE recibos (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    ativo              BOOLEAN       NOT NULL DEFAULT true,
    numero             INTEGER       NOT NULL DEFAULT nextval('recibos_numero_seq'),
    orcamento_id       BIGINT        NOT NULL REFERENCES orcamentos (id),
    numero_orcamento   VARCHAR(20)   NOT NULL,
    cliente_nome       VARCHAR(200)  NOT NULL,
    valor              NUMERIC(14,2) NOT NULL,
    referencia         VARCHAR(200)  NOT NULL,
    data_recebimento   DATE          NOT NULL,
    usuario_id         BIGINT        NOT NULL REFERENCES usuarios (id),
    CONSTRAINT uk_recibos_numero UNIQUE (numero),
    CONSTRAINT ck_recibos_valor CHECK (valor > 0)
);
CREATE INDEX ix_recibos_orcamento ON recibos (orcamento_id) WHERE ativo;
