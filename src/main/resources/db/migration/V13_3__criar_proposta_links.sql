CREATE TABLE proposta_links (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao  TIMESTAMPTZ NOT NULL DEFAULT now(),
    ativo              BOOLEAN     NOT NULL DEFAULT true,
    orcamento_id       BIGINT      NOT NULL REFERENCES orcamentos (id),
    token              CHAR(43)    NOT NULL,
    expira_em          TIMESTAMPTZ NOT NULL,
    revogado_em        TIMESTAMPTZ,
    CONSTRAINT uk_proposta_links_token UNIQUE (token),
    CONSTRAINT uk_proposta_links_orcamento UNIQUE (orcamento_id)
);
