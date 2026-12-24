ALTER TABLE orcamentos
    ADD COLUMN editado_em TIMESTAMPTZ NOT NULL DEFAULT now();

UPDATE orcamentos SET editado_em = atualizado_em;
