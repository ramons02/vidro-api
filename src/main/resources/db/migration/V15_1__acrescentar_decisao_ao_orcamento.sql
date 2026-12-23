ALTER TABLE orcamentos
    ADD COLUMN decidido_em  TIMESTAMPTZ,
    ADD COLUMN decidido_por BIGINT REFERENCES usuarios (id),
    ADD CONSTRAINT ck_orcamentos_decisao CHECK (
        (status IN ('APROVADO', 'RECUSADO')) = (decidido_em IS NOT NULL AND decidido_por IS NOT NULL)
    );

CREATE INDEX ix_orcamentos_decidido_em ON orcamentos (decidido_em) WHERE decidido_em IS NOT NULL;
