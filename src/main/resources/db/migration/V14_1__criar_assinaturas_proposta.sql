CREATE TABLE assinaturas_proposta (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    ativo               BOOLEAN      NOT NULL DEFAULT true,
    orcamento_id        BIGINT       NOT NULL REFERENCES orcamentos (id),
    imagem_png          BYTEA        NOT NULL,
    imagem_sha256       CHAR(64)     NOT NULL,
    documento_hash      CHAR(64)     NOT NULL,
    assinado_em         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    assinado_por        VARCHAR(120) NOT NULL,
    ip                  VARCHAR(45)  NOT NULL,
    aparelho            VARCHAR(300) NOT NULL,
    codigo_verificacao  CHAR(16)     NOT NULL,
    CONSTRAINT uk_assinaturas_orcamento UNIQUE (orcamento_id),
    CONSTRAINT ck_assinaturas_tamanho CHECK (octet_length(imagem_png) <= 204800)
);
