ALTER TABLE materiais ADD COLUMN fornecedor_id BIGINT REFERENCES fornecedores (id);
CREATE INDEX ix_materiais_fornecedor ON materiais (fornecedor_id) WHERE fornecedor_id IS NOT NULL;

ALTER TABLE envios_tempera
    ADD CONSTRAINT fk_envios_tempera_fornecedor FOREIGN KEY (fornecedor_id) REFERENCES fornecedores (id);
