CREATE TABLE projeto_3d_links (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao  TIMESTAMPTZ NOT NULL DEFAULT now(),
    ativo              BOOLEAN     NOT NULL DEFAULT true,
    orcamento_id       BIGINT      NOT NULL REFERENCES orcamentos (id),
    token              VARCHAR(64) NOT NULL,
    usuario_id         BIGINT      NOT NULL REFERENCES usuarios (id),
    revogado_em        TIMESTAMPTZ,
    CONSTRAINT uk_projeto_3d_token UNIQUE (token),
    CONSTRAINT ck_projeto_3d_token_tamanho CHECK (char_length(token) = 43),
    CONSTRAINT ck_projeto_3d_revogado CHECK ((ativo AND revogado_em IS NULL) OR (NOT ativo AND revogado_em IS NOT NULL))
);

CREATE UNIQUE INDEX ux_projeto_3d_vigente ON projeto_3d_links (orcamento_id) WHERE ativo;
