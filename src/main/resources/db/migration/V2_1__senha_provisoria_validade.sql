ALTER TABLE usuarios
    ADD COLUMN senha_provisoria_expira_em TIMESTAMPTZ;

ALTER TABLE usuarios
    ADD CONSTRAINT ck_usuarios_validade_provisoria
    CHECK (senha_provisoria OR senha_provisoria_expira_em IS NULL);
