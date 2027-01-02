-- HU-36: produto, modelo, folhas e cor das ferragens do item de vidro. Anuláveis: itens antigos não têm produto.
ALTER TABLE orcamento_itens
    ADD COLUMN produto      VARCHAR(20),
    ADD COLUMN modelo_peca  VARCHAR(30),
    ADD COLUMN num_folhas   SMALLINT,
    ADD COLUMN cor_ferragem VARCHAR(10);

ALTER TABLE orcamento_itens
    ADD CONSTRAINT ck_itens_produto_completo
        CHECK (num_nulls(produto, modelo_peca, num_folhas, cor_ferragem) IN (0, 4)),
    ADD CONSTRAINT ck_itens_produto_so_vidro
        CHECK (tipo = 'VIDRO' OR produto IS NULL),
    ADD CONSTRAINT ck_itens_num_folhas
        CHECK (num_folhas BETWEEN 1 AND 8),
    ADD CONSTRAINT ck_itens_cor_ferragem
        CHECK (cor_ferragem IN ('CROMADO', 'PRETO', 'BRANCO', 'BRONZE'));
