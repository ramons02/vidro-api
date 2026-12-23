CREATE TABLE clientes (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    ativo              BOOLEAN      NOT NULL DEFAULT true,
    nome               VARCHAR(120) NOT NULL,
    nome_busca         VARCHAR(120) NOT NULL,
    telefone           VARCHAR(11),
    email              VARCHAR(254),
    endereco           VARCHAR(200),
    cidade             VARCHAR(80),
    id_local           UUID,
    atualizado_em      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_clientes_id_local UNIQUE (id_local),
    CONSTRAINT ck_clientes_telefone CHECK (telefone IS NULL OR telefone ~ '^[0-9]{10,11}$'),
    CONSTRAINT ck_clientes_email_minusculo CHECK (email IS NULL OR email = lower(email)),
    CONSTRAINT ck_clientes_nome_nao_vazio CHECK (length(btrim(nome)) > 0)
);
CREATE INDEX ix_clientes_nome_busca ON clientes (nome_busca);
CREATE INDEX ix_clientes_telefone ON clientes (telefone);
