-- HU-30: desconto em reais, forma de pagamento e data de conclusao. valor_total ja sai liquido do desconto.
ALTER TABLE orcamentos
    ADD COLUMN desconto        NUMERIC(14,2) NOT NULL DEFAULT 0,
    ADD COLUMN forma_pagamento VARCHAR(20),
    ADD COLUMN data_conclusao  DATE,
    ADD CONSTRAINT ck_orcamentos_desconto CHECK (desconto >= 0 AND desconto <= valor_itens + valor_instalacao),
    ADD CONSTRAINT ck_orcamentos_pagamento CHECK (forma_pagamento IS NULL OR forma_pagamento IN
        ('PIX','DINHEIRO','CARTAO_DEBITO','CARTAO_CREDITO','BOLETO','TRANSFERENCIA')),
    ADD CONSTRAINT ck_orcamentos_conclusao CHECK (data_conclusao IS NULL OR status = 'APROVADO');
