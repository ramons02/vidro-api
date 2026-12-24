-- HU-32 (expandir): colunas cifradas dos demais dados pessoais. As colunas em claro que eram obrigatorias passam a
-- aceitar nulo, para a versao final deixar de grava-las antes da contracao (a obrigatoriedade passa a ser da aplicacao).
ALTER TABLE fornecedores
    ADD COLUMN telefone_cif TEXT,
    ADD COLUMN whatsapp_cif TEXT;
ALTER TABLE agendamentos
    ADD COLUMN endereco_cif   TEXT,
    ADD COLUMN observacao_cif TEXT;
ALTER TABLE agendamentos ALTER COLUMN endereco DROP NOT NULL;
ALTER TABLE contratos
    ADD COLUMN contratante_nome_cif        TEXT,
    ADD COLUMN contratante_complemento_cif TEXT,
    ADD COLUMN texto_cif                   TEXT;
ALTER TABLE contratos
    ALTER COLUMN contratante_nome DROP NOT NULL,
    ALTER COLUMN texto DROP NOT NULL;
ALTER TABLE recibos
    ADD COLUMN cliente_nome_cif TEXT,
    ADD COLUMN referencia_cif   TEXT;
ALTER TABLE recibos
    ALTER COLUMN cliente_nome DROP NOT NULL,
    ALTER COLUMN referencia DROP NOT NULL;
ALTER TABLE assinaturas_proposta
    ADD COLUMN assinado_por_cif TEXT,
    ADD COLUMN ip_cif           TEXT,
    ADD COLUMN aparelho_cif     TEXT,
    ADD COLUMN imagem_cif       TEXT;
ALTER TABLE assinaturas_proposta
    ALTER COLUMN imagem_png DROP NOT NULL,
    ALTER COLUMN assinado_por DROP NOT NULL,
    ALTER COLUMN ip DROP NOT NULL,
    ALTER COLUMN aparelho DROP NOT NULL;
ALTER TABLE entregas_obra
    ADD COLUMN assinatura_cif TEXT;
ALTER TABLE entregas_obra ALTER COLUMN assinatura_png DROP NOT NULL;
ALTER TABLE orcamentos
    ADD COLUMN descricao_cif TEXT;
ALTER TABLE orcamentos ALTER COLUMN descricao DROP NOT NULL;
ALTER TABLE lancamentos_financeiros
    ADD COLUMN descricao_cif TEXT;
ALTER TABLE vendas_externas
    ADD COLUMN descricao_cif TEXT;
ALTER TABLE vendas_externas ALTER COLUMN descricao DROP NOT NULL;
ALTER TABLE sincronizacao_operacoes
    ADD COLUMN resposta_cif TEXT;
ALTER TABLE sincronizacao_operacoes ALTER COLUMN resposta DROP NOT NULL;
