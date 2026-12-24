-- HU-32 (expandir): colunas cifradas e de indice cego para clientes e usuarios. As colunas em claro seguem preenchidas
-- ate a contracao (db/contracao/V34_9). Numerada acima da V33_1 da HU-31, que ja estava na dev.
ALTER TABLE clientes
    ADD COLUMN nome_cif      TEXT,
    ADD COLUMN nome_idx      CHAR(64),
    ADD COLUMN telefone_cif  TEXT,
    ADD COLUMN telefone_idx  CHAR(64),
    ADD COLUMN email_cif     TEXT,
    ADD COLUMN email_idx     CHAR(64),
    ADD COLUMN endereco_cif  TEXT;
CREATE INDEX ix_clientes_nome_idx     ON clientes (nome_idx)     WHERE nome_idx IS NOT NULL;
CREATE INDEX ix_clientes_telefone_idx ON clientes (telefone_idx) WHERE telefone_idx IS NOT NULL;
CREATE INDEX ix_clientes_email_idx    ON clientes (email_idx)    WHERE email_idx IS NOT NULL;
ALTER TABLE clientes
    ALTER COLUMN nome DROP NOT NULL,
    ALTER COLUMN nome_busca DROP NOT NULL;

ALTER TABLE usuarios
    ADD COLUMN email_cif TEXT,
    ADD COLUMN email_idx CHAR(64);
CREATE UNIQUE INDEX uk_usuarios_email_idx ON usuarios (email_idx) WHERE email_idx IS NOT NULL;
ALTER TABLE usuarios ALTER COLUMN email DROP NOT NULL;
