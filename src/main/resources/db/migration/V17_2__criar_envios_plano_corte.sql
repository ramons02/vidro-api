CREATE TABLE envios_plano_corte (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao  TIMESTAMPTZ NOT NULL DEFAULT now(),
    ativo              BOOLEAN     NOT NULL DEFAULT true,
    orcamento_id       BIGINT      NOT NULL REFERENCES orcamentos (id),
    enviado_em         TIMESTAMPTZ NOT NULL DEFAULT now(),
    usuario_id         BIGINT      NOT NULL REFERENCES usuarios (id)
);
CREATE INDEX ix_envios_plano_corte_orcamento ON envios_plano_corte (orcamento_id);
