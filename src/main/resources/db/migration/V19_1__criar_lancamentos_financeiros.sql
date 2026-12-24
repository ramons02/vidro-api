CREATE TABLE lancamentos_financeiros (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    ativo              BOOLEAN       NOT NULL DEFAULT true,
    orcamento_id       BIGINT        NOT NULL REFERENCES orcamentos (id),
    tipo               VARCHAR(10)   NOT NULL,
    situacao           VARCHAR(10)   NOT NULL,
    data_lancamento    DATE,
    vencimento         DATE,
    valor              NUMERIC(14,2) NOT NULL,
    descricao          VARCHAR(120),
    usuario_id         BIGINT        NOT NULL REFERENCES usuarios (id),
    CONSTRAINT ck_lanc_tipo      CHECK (tipo IN ('RECEITA','DESPESA')),
    CONSTRAINT ck_lanc_situacao  CHECK (situacao IN ('PREVISTO','REALIZADO')),
    CONSTRAINT ck_lanc_valor     CHECK (valor > 0),
    CONSTRAINT ck_lanc_previsto  CHECK (situacao <> 'PREVISTO' OR (tipo = 'RECEITA' AND vencimento IS NOT NULL AND data_lancamento IS NULL)),
    CONSTRAINT ck_lanc_realizado CHECK (situacao <> 'REALIZADO' OR data_lancamento IS NOT NULL)
);
CREATE INDEX ix_lanc_orcamento ON lancamentos_financeiros (orcamento_id) WHERE ativo;
CREATE INDEX ix_lanc_data ON lancamentos_financeiros (data_lancamento) WHERE ativo AND situacao = 'REALIZADO';
