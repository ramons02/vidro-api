-- HU-30: dados fiscais do cliente. Dados pessoais ficam cifrados por campo (AES-256-GCM, LGPD), por isso TEXT sem
-- CHECK de formato (a validacao e da aplicacao). O documento tem indice cego HMAC para busca. UF nao identifica a pessoa.
ALTER TABLE clientes
    ADD COLUMN documento     TEXT,
    ADD COLUMN documento_idx CHAR(64),
    ADD COLUMN numero        TEXT,
    ADD COLUMN bairro        TEXT,
    ADD COLUMN uf            CHAR(2),
    ADD COLUMN cep           TEXT;

CREATE INDEX ix_clientes_documento_idx ON clientes (documento_idx) WHERE documento_idx IS NOT NULL;
