CREATE TABLE orcamento_itens (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    ativo              BOOLEAN       NOT NULL DEFAULT true,
    orcamento_id       BIGINT        NOT NULL REFERENCES orcamentos (id),
    posicao            SMALLINT      NOT NULL,
    tipo               VARCHAR(10)   NOT NULL DEFAULT 'VIDRO',
    material_id        BIGINT        NOT NULL REFERENCES materiais (id),
    vidro_nome         VARCHAR(120)  NOT NULL,
    vidro_preco_m2     NUMERIC(12,2) NOT NULL,
    largura_cm         NUMERIC(7,1)  NOT NULL,
    altura_cm          NUMERIC(7,1)  NOT NULL,
    quantidade         INTEGER       NOT NULL,
    area_m2            NUMERIC(14,4) NOT NULL,
    valor_vidro        NUMERIC(14,2) NOT NULL,
    valor_item         NUMERIC(14,2) NOT NULL,
    CONSTRAINT ck_itens_tipo    CHECK (tipo IN ('VIDRO','ESQUADRIA')),
    CONSTRAINT ck_itens_medidas CHECK (largura_cm > 0 AND largura_cm <= 1000 AND altura_cm > 0 AND altura_cm <= 1000),
    CONSTRAINT ck_itens_qtd     CHECK (quantidade BETWEEN 1 AND 999)
);
CREATE INDEX ix_itens_orcamento ON orcamento_itens (orcamento_id) WHERE ativo;
CREATE INDEX ix_itens_material  ON orcamento_itens (material_id);
