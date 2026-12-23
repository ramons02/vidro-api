CREATE SEQUENCE orcamento_numero_seq START 1;

CREATE TABLE orcamentos (
    id                     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    ativo                  BOOLEAN       NOT NULL DEFAULT true,
    id_local               UUID          NOT NULL,
    numero                 INTEGER       NOT NULL DEFAULT nextval('orcamento_numero_seq'),
    cliente_id             BIGINT        NOT NULL REFERENCES clientes (id),
    descricao              VARCHAR(200)  NOT NULL,
    status                 VARCHAR(10)   NOT NULL DEFAULT 'RASCUNHO',
    percentual_instalacao  NUMERIC(5,2)  NOT NULL DEFAULT 15.00,
    validade_dias          INTEGER       NOT NULL DEFAULT 15,
    area_total_m2          NUMERIC(14,4) NOT NULL DEFAULT 0,
    valor_itens            NUMERIC(14,2) NOT NULL DEFAULT 0,
    valor_instalacao       NUMERIC(14,2) NOT NULL DEFAULT 0,
    valor_total            NUMERIC(14,2) NOT NULL DEFAULT 0,
    versao                 INTEGER       NOT NULL DEFAULT 1,
    atualizado_em          TIMESTAMPTZ   NOT NULL DEFAULT now(),
    congelado_em           TIMESTAMPTZ,
    CONSTRAINT uk_orcamentos_numero    UNIQUE (numero),
    CONSTRAINT uk_orcamentos_id_local  UNIQUE (id_local),
    CONSTRAINT ck_orcamentos_status    CHECK (status IN ('RASCUNHO','ENVIADO','APROVADO','RECUSADO')),
    CONSTRAINT ck_orcamentos_perc      CHECK (percentual_instalacao >= 0 AND percentual_instalacao <= 100),
    CONSTRAINT ck_orcamentos_validade  CHECK (validade_dias BETWEEN 1 AND 90),
    CONSTRAINT ck_orcamentos_congelado CHECK (status = 'RASCUNHO' OR congelado_em IS NOT NULL)
);
CREATE INDEX ix_orcamentos_cliente ON orcamentos (cliente_id);
CREATE INDEX ix_orcamentos_status  ON orcamentos (status);
