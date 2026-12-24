CREATE TABLE fornecedores (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    ativo              BOOLEAN      NOT NULL DEFAULT true,
    nome               VARCHAR(120) NOT NULL,
    telefone           VARCHAR(11),
    whatsapp           VARCHAR(11),
    descricao          VARCHAR(200),
    prazo_medio_dias   INTEGER      NOT NULL DEFAULT 0,
    CONSTRAINT ck_fornecedores_nome_nao_vazio CHECK (length(btrim(nome)) > 0),
    CONSTRAINT ck_fornecedores_prazo CHECK (prazo_medio_dias BETWEEN 0 AND 365),
    CONSTRAINT ck_fornecedores_contato CHECK (telefone IS NOT NULL OR whatsapp IS NOT NULL),
    CONSTRAINT ck_fornecedores_telefone CHECK (telefone IS NULL OR telefone ~ '^[0-9]{10,11}$'),
    CONSTRAINT ck_fornecedores_whatsapp CHECK (whatsapp IS NULL OR whatsapp ~ '^[0-9]{10,11}$')
);
CREATE UNIQUE INDEX uk_fornecedores_nome_ativo ON fornecedores (lower(btrim(nome))) WHERE ativo;

CREATE TABLE fornecedor_categorias (
    fornecedor_id BIGINT      NOT NULL REFERENCES fornecedores (id),
    categoria     VARCHAR(20) NOT NULL,
    PRIMARY KEY (fornecedor_id, categoria),
    CONSTRAINT ck_fornecedor_categoria CHECK (categoria IN ('VIDRO','ALUMINIO','FERRAGEM','ACESSORIO'))
);
