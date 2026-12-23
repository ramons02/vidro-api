CREATE TABLE estoque_itens (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    ativo              BOOLEAN       NOT NULL DEFAULT true,
    material_id        BIGINT        NOT NULL REFERENCES materiais (id),
    quantidade         NUMERIC(14,3) NOT NULL DEFAULT 0,
    quantidade_minima  NUMERIC(14,3) NOT NULL DEFAULT 0,
    CONSTRAINT uk_estoque_itens_material UNIQUE (material_id),
    CONSTRAINT ck_estoque_itens_quantidade CHECK (quantidade >= 0),
    CONSTRAINT ck_estoque_itens_minima CHECK (quantidade_minima >= 0)
);
