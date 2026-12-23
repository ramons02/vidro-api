CREATE TABLE orcamento_item_cortes (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    ativo              BOOLEAN      NOT NULL DEFAULT true,
    item_id            BIGINT       NOT NULL REFERENCES orcamento_itens (id),
    ordem              SMALLINT     NOT NULL,
    peca               VARCHAR(60)  NOT NULL,
    perfil             VARCHAR(160) NOT NULL,
    quantidade         INTEGER      NOT NULL,
    medida_cm          NUMERIC(8,1) NOT NULL,
    angulo_graus       SMALLINT     NOT NULL,
    CONSTRAINT ck_cortes_qtd    CHECK (quantidade > 0),
    CONSTRAINT ck_cortes_medida CHECK (medida_cm > 0),
    CONSTRAINT ck_cortes_angulo CHECK (angulo_graus IN (45, 90))
);
CREATE INDEX ix_cortes_item ON orcamento_item_cortes (item_id) WHERE ativo;
