-- HU-31: faturamento pelo recebimento; vigencia por limite e data de abertura do MEI parametrizadas.
ALTER TABLE limites_mei ADD COLUMN vigencia_inicio DATE;

CREATE TABLE configuracao_mei (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    ativo             BOOLEAN     NOT NULL DEFAULT true,
    unico             BOOLEAN     NOT NULL DEFAULT true,
    data_abertura     DATE,
    CONSTRAINT uk_configuracao_mei_unico UNIQUE (unico),
    CONSTRAINT ck_configuracao_mei_unico CHECK (unico)
);
