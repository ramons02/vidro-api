-- HU-30: cadastro unico da vidracaria. Campos de identificacao e contato cifrados por campo (LGPD); sem carga inicial.
CREATE TABLE dados_vidracaria (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao TIMESTAMPTZ  NOT NULL DEFAULT now(),
    ativo             BOOLEAN      NOT NULL DEFAULT true,
    unico             BOOLEAN      NOT NULL DEFAULT true,
    nome              VARCHAR(120) NOT NULL,
    cnpj              TEXT         NOT NULL,
    logradouro        TEXT         NOT NULL,
    numero            TEXT         NOT NULL,
    bairro            TEXT         NOT NULL,
    cidade            VARCHAR(80)  NOT NULL,
    uf                CHAR(2)      NOT NULL,
    cep               TEXT         NOT NULL,
    telefone          TEXT         NOT NULL,
    email             TEXT,
    atualizado_em     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_dados_vidracaria_unico UNIQUE (unico),
    CONSTRAINT ck_dados_vidracaria_unico CHECK (unico)
);
