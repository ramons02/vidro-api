CREATE TABLE linhas_aluminio (
    id                      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    data_hora_atualizacao   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    ativo                   BOOLEAN      NOT NULL DEFAULT true,
    nome                    VARCHAR(80)  NOT NULL,
    preco_metro             NUMERIC(7,2) NOT NULL,
    trespasse_cm            NUMERIC(4,1) NOT NULL,
    desconto_altura_cm      NUMERIC(4,1) NOT NULL,
    CONSTRAINT ck_linhas_nome_preenchido CHECK (length(btrim(nome)) > 0),
    CONSTRAINT ck_linhas_preco CHECK (preco_metro > 0),
    CONSTRAINT ck_linhas_trespasse CHECK (trespasse_cm >= 0 AND trespasse_cm <= 99.9),
    CONSTRAINT ck_linhas_desconto CHECK (desconto_altura_cm >= 0 AND desconto_altura_cm <= 99.9)
);
CREATE UNIQUE INDEX uk_linhas_aluminio_nome ON linhas_aluminio (lower(nome));
