-- HU-29: pedido de nota fiscal no orcamento. Orcamentos existentes ficam desmarcados.
ALTER TABLE orcamentos ADD COLUMN solicitar_nf BOOLEAN NOT NULL DEFAULT false;
