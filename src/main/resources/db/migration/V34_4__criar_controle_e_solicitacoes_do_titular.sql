-- HU-32: controle da protecao dos dados (canario da chave e fase da migracao) e pedidos dos titulares (LGPD).
CREATE TABLE lgpd_controle (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    ativo             BOOLEAN     NOT NULL DEFAULT true,
    unico             BOOLEAN     NOT NULL DEFAULT true,
    canario           TEXT,
    fase              VARCHAR(20) NOT NULL DEFAULT 'EXPANDIDO',
    verificado_em     TIMESTAMPTZ,
    CONSTRAINT uk_lgpd_controle_unico UNIQUE (unico),
    CONSTRAINT ck_lgpd_controle_fase CHECK (fase IN ('EXPANDIDO','PREENCHIDO','VERIFICADO','CONTRAIDO'))
);
INSERT INTO lgpd_controle DEFAULT VALUES;

CREATE TABLE solicitacoes_titular (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao TIMESTAMPTZ NOT NULL DEFAULT now(),
    ativo             BOOLEAN     NOT NULL DEFAULT true,
    tipo              VARCHAR(12) NOT NULL,
    titular_tipo      VARCHAR(12) NOT NULL,
    titular_id        BIGINT      NOT NULL,
    recebida_em       DATE        NOT NULL,
    atendida_em       TIMESTAMPTZ,
    resultado         VARCHAR(14),
    reter_ate         DATE,
    usuario_id        BIGINT      NOT NULL REFERENCES usuarios (id),
    CONSTRAINT ck_solic_tipo CHECK (tipo IN ('ACESSO','CORRECAO','ELIMINACAO')),
    CONSTRAINT ck_solic_titular CHECK (titular_tipo IN ('CLIENTE','FORNECEDOR','USUARIO')),
    CONSTRAINT ck_solic_resultado CHECK (resultado IS NULL OR resultado IN ('ATENDIDA','ELIMINADO','ANONIMIZADO')),
    CONSTRAINT ck_solic_atendida CHECK ((atendida_em IS NULL) = (resultado IS NULL))
);
CREATE INDEX ix_solic_abertas ON solicitacoes_titular (recebida_em) WHERE atendida_em IS NULL;
