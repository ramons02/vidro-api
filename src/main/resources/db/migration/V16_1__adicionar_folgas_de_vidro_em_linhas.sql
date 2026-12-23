ALTER TABLE linhas_aluminio
    ADD COLUMN desconto_vidro_largura_cm NUMERIC(5,1),
    ADD COLUMN desconto_vidro_altura_cm  NUMERIC(5,1),
    ADD CONSTRAINT ck_linhas_desc_vidro_largura CHECK (desconto_vidro_largura_cm IS NULL OR desconto_vidro_largura_cm >= 0),
    ADD CONSTRAINT ck_linhas_desc_vidro_altura  CHECK (desconto_vidro_altura_cm  IS NULL OR desconto_vidro_altura_cm  >= 0);

ALTER TABLE materiais
    ADD COLUMN espessura_mm SMALLINT,
    ADD COLUMN temperado    BOOLEAN NOT NULL DEFAULT false,
    ADD CONSTRAINT ck_materiais_espessura CHECK (espessura_mm IS NULL OR (espessura_mm BETWEEN 2 AND 30)),
    ADD CONSTRAINT ck_materiais_vidro_atributos CHECK (categoria = 'VIDRO' OR (espessura_mm IS NULL AND NOT temperado));
