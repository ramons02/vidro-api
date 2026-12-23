CREATE TABLE cores_aluminio (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora_criacao  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    ativo              BOOLEAN      NOT NULL DEFAULT true,
    nome               VARCHAR(60)  NOT NULL,
    CONSTRAINT uk_cores_aluminio_nome UNIQUE (nome)
);
INSERT INTO cores_aluminio (nome) VALUES ('Branco'), ('Preto'), ('Bronze'), ('Natural anodizado');
