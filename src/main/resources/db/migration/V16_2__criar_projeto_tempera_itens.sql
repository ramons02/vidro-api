CREATE TABLE projeto_tempera_itens (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    ativo               BOOLEAN      NOT NULL DEFAULT true,
    orcamento_item_id   BIGINT       NOT NULL REFERENCES orcamento_itens (id),
    lapidacao           VARCHAR(10)  NOT NULL DEFAULT 'RETA',
    furos_quantidade    INTEGER      NOT NULL DEFAULT 0,
    furo_diametro_mm    NUMERIC(5,1),
    observacao          VARCHAR(200),
    desconto_vidro_largura_cm NUMERIC(5,1),
    desconto_vidro_altura_cm  NUMERIC(5,1),
    folgas_guardadas_em TIMESTAMPTZ,
    atualizado_em       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_projeto_tempera_item UNIQUE (orcamento_item_id),
    CONSTRAINT ck_tempera_lapidacao CHECK (lapidacao IN ('RETA','POLIDA','BISOTE')),
    CONSTRAINT ck_tempera_furos CHECK (furos_quantidade >= 0 AND furos_quantidade <= 50),
    CONSTRAINT ck_tempera_diametro CHECK (
        (furos_quantidade = 0 AND furo_diametro_mm IS NULL)
        OR (furos_quantidade > 0 AND furo_diametro_mm IS NOT NULL AND furo_diametro_mm > 0)),
    CONSTRAINT ck_tempera_folgas CHECK (
        (desconto_vidro_largura_cm IS NULL AND desconto_vidro_altura_cm IS NULL AND folgas_guardadas_em IS NULL)
        OR (desconto_vidro_largura_cm IS NOT NULL AND desconto_vidro_largura_cm >= 0
            AND desconto_vidro_altura_cm IS NOT NULL AND desconto_vidro_altura_cm >= 0
            AND folgas_guardadas_em IS NOT NULL))
);
