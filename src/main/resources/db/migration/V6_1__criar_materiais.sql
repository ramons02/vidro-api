CREATE TABLE materiais (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    ativo                 BOOLEAN       NOT NULL DEFAULT true,
    nome                  VARCHAR(120)  NOT NULL,
    nome_busca            VARCHAR(120)  NOT NULL,
    categoria             VARCHAR(10)   NOT NULL,
    unidade               VARCHAR(5)    NOT NULL,
    preco                 NUMERIC(12,2) NOT NULL,
    preco_atualizado_em   TIMESTAMPTZ   NOT NULL DEFAULT now(),
    atualizado_em         TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uk_materiais_nome_busca UNIQUE (nome_busca),
    CONSTRAINT ck_materiais_nome_nao_vazio CHECK (length(btrim(nome)) > 0),
    CONSTRAINT ck_materiais_categoria CHECK (categoria IN ('VIDRO','FERRAGEM','PERFIL','ACESSORIO')),
    CONSTRAINT ck_materiais_unidade CHECK (unidade IN ('M2','UN','KIT','BARRA')),
    CONSTRAINT ck_materiais_categoria_unidade CHECK (
        (categoria = 'VIDRO' AND unidade = 'M2') OR (categoria <> 'VIDRO' AND unidade <> 'M2')),
    CONSTRAINT ck_materiais_preco CHECK (preco >= 0.01 AND preco <= 999999.99)
);
CREATE INDEX ix_materiais_categoria ON materiais (categoria) WHERE ativo;
