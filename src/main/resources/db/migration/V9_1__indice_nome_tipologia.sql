CREATE UNIQUE INDEX uk_tipologias_nome_ativo ON tipologias (lower(btrim(nome))) WHERE ativo;
