CREATE TABLE projeto_3d_ambientes (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao TIMESTAMPTZ  NOT NULL DEFAULT now(),
    ativo             BOOLEAN      NOT NULL DEFAULT true,
    orcamento_id      BIGINT       NOT NULL REFERENCES orcamentos (id),
    caminho           VARCHAR(200) NOT NULL,
    largura_px        INTEGER      NOT NULL,
    altura_px         INTEGER      NOT NULL,
    item_id           BIGINT       REFERENCES orcamento_itens (id),
    pos_x             NUMERIC(6,5),
    pos_y             NUMERIC(6,5),
    largura_rel       NUMERIC(6,5),
    rotacao_graus     NUMERIC(5,1),
    giro_graus        NUMERIC(5,1),
    CONSTRAINT uk_projeto_3d_ambiente UNIQUE (orcamento_id),
    CONSTRAINT ck_projeto_3d_posicao CHECK (
        (item_id IS NULL AND pos_x IS NULL AND pos_y IS NULL AND largura_rel IS NULL AND rotacao_graus IS NULL AND giro_graus IS NULL)
        OR (item_id IS NOT NULL AND pos_x BETWEEN 0 AND 1 AND pos_y BETWEEN 0 AND 1 AND largura_rel > 0 AND largura_rel <= 1
            AND rotacao_graus BETWEEN -45 AND 45 AND giro_graus BETWEEN -60 AND 60))
);
