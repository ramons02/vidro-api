CREATE TABLE tipologias (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    ativo               BOOLEAN      NOT NULL DEFAULT true,
    nome                VARCHAR(80)  NOT NULL,
    categoria           VARCHAR(20)  NOT NULL,
    folhas              SMALLINT     NOT NULL,
    modelo              VARCHAR(12)  NOT NULL,
    propria             BOOLEAN      NOT NULL DEFAULT false,
    linha_aluminio_id   BIGINT       REFERENCES linhas_aluminio (id),
    trespasse_cm        NUMERIC(4,1),
    desconto_altura_cm  NUMERIC(4,1),
    meia_esquadria      BOOLEAN,
    CONSTRAINT ck_tipologias_nome CHECK (length(btrim(nome)) > 0),
    CONSTRAINT ck_tipologias_categoria CHECK (categoria IN ('VIDRO_TEMPERADO', 'VIDRO_COMUM', 'ALUMINIO')),
    CONSTRAINT ck_tipologias_folhas CHECK (folhas BETWEEN 1 AND 8),
    CONSTRAINT ck_tipologias_modelo CHECK (modelo IN ('JANELA', 'PORTA', 'BOX', 'VIDRO_FIXO')),
    CONSTRAINT ck_tipologias_valores_par CHECK ((trespasse_cm IS NULL) = (desconto_altura_cm IS NULL)),
    CONSTRAINT ck_tipologias_faixa CHECK (
        (trespasse_cm IS NULL OR (trespasse_cm >= 0 AND trespasse_cm <= 99.9))
        AND (desconto_altura_cm IS NULL OR (desconto_altura_cm >= 0 AND desconto_altura_cm <= 99.9))),
    CONSTRAINT ck_tipologias_aluminio_campos CHECK (
        (categoria = 'ALUMINIO' AND meia_esquadria IS NOT NULL)
        OR (categoria <> 'ALUMINIO' AND meia_esquadria IS NULL AND linha_aluminio_id IS NULL
            AND trespasse_cm IS NULL AND desconto_altura_cm IS NULL)),
    CONSTRAINT ck_tipologias_propria_aluminio CHECK (
        NOT (propria AND categoria = 'ALUMINIO')
        OR (linha_aluminio_id IS NOT NULL AND trespasse_cm IS NOT NULL))
);
CREATE INDEX ix_tipologias_categoria ON tipologias (categoria) WHERE ativo;
