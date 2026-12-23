CREATE TABLE guia_etapas (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    ativo              BOOLEAN      NOT NULL DEFAULT true,
    orcamento_id       BIGINT       NOT NULL REFERENCES orcamentos (id),
    lista              VARCHAR(10)  NOT NULL,
    ordem              SMALLINT     NOT NULL,
    descricao          VARCHAR(200) NOT NULL,
    concluida          BOOLEAN      NOT NULL DEFAULT false,
    concluida_em       TIMESTAMPTZ,
    CONSTRAINT uk_guia_etapas UNIQUE (orcamento_id, lista, ordem),
    CONSTRAINT ck_guia_etapas_lista CHECK (lista IN ('INSTALADOR','CLIENTE')),
    CONSTRAINT ck_guia_etapas_conclusao CHECK ((concluida AND concluida_em IS NOT NULL) OR (NOT concluida AND concluida_em IS NULL))
);
CREATE INDEX ix_guia_etapas_orcamento ON guia_etapas (orcamento_id);
