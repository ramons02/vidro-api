CREATE TABLE propostas_pdf (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    ativo              BOOLEAN      NOT NULL DEFAULT true,
    orcamento_id       BIGINT       NOT NULL REFERENCES orcamentos (id),
    versao             INTEGER      NOT NULL,
    caminho            VARCHAR(300) NOT NULL,
    tamanho_bytes      BIGINT       NOT NULL,
    hash_sha256        CHAR(64)     NOT NULL,
    assinada           BOOLEAN      NOT NULL DEFAULT false,
    gerado_em          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_propostas_pdf_versao UNIQUE (orcamento_id, versao)
);
CREATE INDEX ix_propostas_pdf_orcamento ON propostas_pdf (orcamento_id) WHERE ativo;
