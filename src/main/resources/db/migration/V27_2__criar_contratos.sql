CREATE TABLE contratos (
    id                       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    ativo                    BOOLEAN       NOT NULL DEFAULT true,
    orcamento_id             BIGINT        NOT NULL REFERENCES orcamentos (id),
    modelo_id                BIGINT        NOT NULL REFERENCES modelos_contrato (id),
    numero_orcamento         VARCHAR(20)   NOT NULL,
    contratante_nome         VARCHAR(200)  NOT NULL,
    contratante_complemento  VARCHAR(300),
    titulo                   VARCHAR(120)  NOT NULL,
    texto                    TEXT          NOT NULL,
    valor_total              NUMERIC(14,2) NOT NULL,
    entrada_percentual       NUMERIC(5,2)  NOT NULL,
    valor_entrada            NUMERIC(14,2) NOT NULL,
    prazo_dias_uteis         INTEGER       NOT NULL,
    garantia_meses           INTEGER       NOT NULL,
    emitido_em               DATE          NOT NULL DEFAULT current_date,
    usuario_id               BIGINT        NOT NULL REFERENCES usuarios (id),
    CONSTRAINT ck_contratos_valor CHECK (valor_total >= 0 AND valor_entrada >= 0 AND valor_entrada <= valor_total),
    CONSTRAINT ck_contratos_entrada CHECK (entrada_percentual BETWEEN 0 AND 100)
);
CREATE UNIQUE INDEX ux_contratos_orcamento_vigente ON contratos (orcamento_id) WHERE ativo;
