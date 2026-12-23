CREATE TABLE usuarios (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    ativo              BOOLEAN      NOT NULL DEFAULT true,
    nome               VARCHAR(120) NOT NULL,
    email              VARCHAR(254) NOT NULL,
    senha_hash         VARCHAR(255) NOT NULL,
    senha_provisoria   BOOLEAN      NOT NULL DEFAULT false,
    perfil             VARCHAR(20)  NOT NULL DEFAULT 'ADMIN',
    tentativas_falhas  INTEGER      NOT NULL DEFAULT 0,
    bloqueado_ate      TIMESTAMPTZ,
    CONSTRAINT uk_usuarios_email UNIQUE (email),
    CONSTRAINT ck_usuarios_perfil CHECK (perfil IN ('ADMIN')),
    CONSTRAINT ck_usuarios_email_minusculo CHECK (email = lower(email))
);
