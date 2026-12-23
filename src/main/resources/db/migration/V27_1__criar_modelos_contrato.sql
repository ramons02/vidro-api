CREATE TABLE modelos_contrato (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    ativo                 BOOLEAN      NOT NULL DEFAULT true,
    versao                INTEGER      NOT NULL,
    titulo                VARCHAR(120) NOT NULL,
    texto                 TEXT         NOT NULL,
    entrada_percentual    NUMERIC(5,2) NOT NULL DEFAULT 50,
    prazo_dias_uteis      INTEGER      NOT NULL DEFAULT 15,
    garantia_meses        INTEGER      NOT NULL DEFAULT 12,
    exemplo               BOOLEAN      NOT NULL DEFAULT false,
    usuario_id            BIGINT REFERENCES usuarios (id),
    CONSTRAINT uk_modelos_contrato_versao UNIQUE (versao),
    CONSTRAINT ck_modelos_texto CHECK (char_length(texto) BETWEEN 1 AND 20000),
    CONSTRAINT ck_modelos_entrada CHECK (entrada_percentual BETWEEN 0 AND 100),
    CONSTRAINT ck_modelos_prazo CHECK (prazo_dias_uteis BETWEEN 1 AND 365),
    CONSTRAINT ck_modelos_garantia CHECK (garantia_meses BETWEEN 0 AND 120)
);
CREATE UNIQUE INDEX ux_modelos_contrato_vigente ON modelos_contrato ((true)) WHERE ativo;

INSERT INTO modelos_contrato (versao, titulo, texto, exemplo) VALUES (
  1, 'Contrato de prestação de serviços',
  '1. Objeto: {{objeto}}.' || E'\n' ||
  '2. Valor: {{valor}}, sendo {{entrada_percentual}}% de entrada ({{entrada}}) e o restante ({{restante}}) na entrega.' || E'\n' ||
  '3. Prazo: {{prazo_dias_uteis}} dias úteis após a medição final.' || E'\n' ||
  '4. Garantia: {{garantia_meses}} meses contra defeitos de instalação.',
  true);
