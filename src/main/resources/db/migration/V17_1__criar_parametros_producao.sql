CREATE TABLE parametros_producao (
    id                    BIGINT       PRIMARY KEY DEFAULT 1,
    data_hora_criacao     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    ativo                 BOOLEAN      NOT NULL DEFAULT true,
    comprimento_barra_cm  NUMERIC(6,1) NOT NULL DEFAULT 600.0,
    perda_serra_cm        NUMERIC(3,1) NOT NULL DEFAULT 0.3,
    atualizado_em         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_parametros_unico CHECK (id = 1),
    CONSTRAINT ck_parametros_barra CHECK (comprimento_barra_cm > 0 AND comprimento_barra_cm <= 1200),
    CONSTRAINT ck_parametros_serra CHECK (perda_serra_cm >= 0 AND perda_serra_cm <= 1.0)
);

INSERT INTO parametros_producao (id) VALUES (1);
