CREATE TABLE estoque_movimentos (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    ativo              BOOLEAN       NOT NULL DEFAULT true,
    estoque_item_id    BIGINT        NOT NULL REFERENCES estoque_itens (id),
    tipo               VARCHAR(10)   NOT NULL,
    quantidade         NUMERIC(14,3) NOT NULL,
    saldo_apos         NUMERIC(14,3) NOT NULL,
    data_movimento     DATE          NOT NULL,
    observacao         VARCHAR(200),
    usuario_id         BIGINT        NOT NULL REFERENCES usuarios (id),
    CONSTRAINT ck_estoque_mov_tipo CHECK (tipo IN ('ENTRADA', 'SAIDA')),
    CONSTRAINT ck_estoque_mov_quantidade CHECK (quantidade > 0),
    CONSTRAINT ck_estoque_mov_saldo CHECK (saldo_apos >= 0)
);
CREATE INDEX ix_estoque_mov_item ON estoque_movimentos (estoque_item_id, data_movimento DESC, id DESC);
