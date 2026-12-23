CREATE TABLE sincronizacao_operacoes (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao  TIMESTAMPTZ NOT NULL DEFAULT now(),
    ativo              BOOLEAN     NOT NULL DEFAULT true,
    chave              UUID        NOT NULL,
    dispositivo_id     UUID        NOT NULL,
    tipo               VARCHAR(30) NOT NULL,
    orcamento_id       BIGINT      REFERENCES orcamentos (id),
    resultado          VARCHAR(30) NOT NULL,
    mensagem           VARCHAR(255),
    editado_em         TIMESTAMPTZ NOT NULL,
    resposta           JSONB       NOT NULL,
    CONSTRAINT uk_sincronizacao_chave UNIQUE (chave),
    CONSTRAINT ck_sincronizacao_tipo CHECK (tipo IN ('CRIAR_ORCAMENTO','EDITAR_ORCAMENTO','CRIAR_CLIENTE')),
    CONSTRAINT ck_sincronizacao_resultado CHECK (resultado IN
        ('APLICADA','APLICADA_COM_AVISO','DESCARTADA_POR_CONFLITO','REJEITADA'))
);
CREATE INDEX ix_sincronizacao_orcamento ON sincronizacao_operacoes (orcamento_id);
