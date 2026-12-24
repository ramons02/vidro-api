-- HU-31: vendas feitas fora do sistema, que entram no faturamento do ano. Exclusao logica.
CREATE TABLE vendas_externas (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao TIMESTAMPTZ   NOT NULL DEFAULT now(),
    ativo             BOOLEAN       NOT NULL DEFAULT true,
    data_venda        DATE          NOT NULL,
    valor             NUMERIC(14,2) NOT NULL,
    descricao         VARCHAR(120)  NOT NULL,
    usuario_id        BIGINT        NOT NULL REFERENCES usuarios (id),
    CONSTRAINT ck_vendas_externas_valor CHECK (valor > 0)
);
CREATE INDEX ix_vendas_externas_data ON vendas_externas (data_venda) WHERE ativo;
