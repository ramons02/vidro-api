ALTER TABLE orcamentos
    ADD COLUMN enviado_em TIMESTAMPTZ,
    ADD COLUMN valido_ate DATE,
    ADD CONSTRAINT ck_orcamentos_envio CHECK (status = 'RASCUNHO' OR (enviado_em IS NOT NULL AND valido_ate IS NOT NULL));
