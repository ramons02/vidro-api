-- HU-31: limite anual de faturamento do MEI, editavel por ano, com carga inicial (LC 238/2026, a confirmar com a contadora).
CREATE TABLE limites_mei (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao TIMESTAMPTZ   NOT NULL DEFAULT now(),
    ativo             BOOLEAN       NOT NULL DEFAULT true,
    ano               INTEGER       NOT NULL,
    valor             NUMERIC(14,2) NOT NULL,
    CONSTRAINT uk_limites_mei_ano UNIQUE (ano),
    CONSTRAINT ck_limites_mei_valor CHECK (valor > 0)
);
INSERT INTO limites_mei (ano, valor) VALUES (2026, 81000.00), (2027, 110000.00), (2028, 140000.00);
