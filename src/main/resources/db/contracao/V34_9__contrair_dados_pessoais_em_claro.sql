-- HU-32 (contrair): apaga as colunas em claro e deixa so as cifradas, com o nome original.
-- ESTE SCRIPT NAO FICA EM db/migration DE PROPOSITO: nao roda sozinho. So entra na versao final (lancamento C), depois de
-- `verificar` com zero divergencia (fase VERIFICADO), da observacao de ate 7 dias e da copia unica fora da VPS
-- (research.md D15). Nao tem volta. Procedimento em vidro-docs, specs/032, quickstart.md e plan.md (ordem segura).
-- Para ativar: copiar este arquivo para db/migration junto com a versao do codigo que so le e grava as colunas cifradas.
DO $$
BEGIN
    IF (SELECT fase FROM lgpd_controle WHERE unico) <> 'VERIFICADO' THEN
        RAISE EXCEPTION 'Contracao recusada: rode o comando verificar sem divergencia antes (fase VERIFICADO).';
    END IF;
END $$;

-- clientes
DROP INDEX IF EXISTS ix_clientes_nome_busca;
DROP INDEX IF EXISTS ix_clientes_telefone;
ALTER TABLE clientes
    DROP COLUMN nome, DROP COLUMN nome_busca, DROP COLUMN telefone, DROP COLUMN email, DROP COLUMN endereco;
ALTER TABLE clientes RENAME COLUMN nome_cif TO nome;
ALTER TABLE clientes RENAME COLUMN telefone_cif TO telefone;
ALTER TABLE clientes RENAME COLUMN email_cif TO email;
ALTER TABLE clientes RENAME COLUMN endereco_cif TO endereco;
ALTER TABLE clientes ADD CONSTRAINT ck_clientes_nome_cif CHECK (nome IS NOT NULL);

-- usuarios
ALTER TABLE usuarios DROP CONSTRAINT IF EXISTS uk_usuarios_email;
ALTER TABLE usuarios DROP CONSTRAINT IF EXISTS ck_usuarios_email_minusculo;
ALTER TABLE usuarios DROP COLUMN email;
ALTER TABLE usuarios RENAME COLUMN email_cif TO email;
ALTER TABLE usuarios ADD CONSTRAINT ck_usuarios_email_cif CHECK (email IS NOT NULL);

-- fornecedores (as CHECK de formato caem com as colunas em claro)
ALTER TABLE fornecedores DROP COLUMN telefone, DROP COLUMN whatsapp;
ALTER TABLE fornecedores RENAME COLUMN telefone_cif TO telefone;
ALTER TABLE fornecedores RENAME COLUMN whatsapp_cif TO whatsapp;
ALTER TABLE fornecedores ADD CONSTRAINT ck_fornecedores_contato CHECK (telefone IS NOT NULL OR whatsapp IS NOT NULL);

-- agendamentos
ALTER TABLE agendamentos DROP COLUMN endereco, DROP COLUMN observacao;
ALTER TABLE agendamentos RENAME COLUMN endereco_cif TO endereco;
ALTER TABLE agendamentos RENAME COLUMN observacao_cif TO observacao;
ALTER TABLE agendamentos ADD CONSTRAINT ck_agend_endereco_cif CHECK (endereco IS NOT NULL);

-- contratos
ALTER TABLE contratos DROP COLUMN contratante_nome, DROP COLUMN contratante_complemento, DROP COLUMN texto;
ALTER TABLE contratos RENAME COLUMN contratante_nome_cif TO contratante_nome;
ALTER TABLE contratos RENAME COLUMN contratante_complemento_cif TO contratante_complemento;
ALTER TABLE contratos RENAME COLUMN texto_cif TO texto;
ALTER TABLE contratos ADD CONSTRAINT ck_contratos_cif CHECK (contratante_nome IS NOT NULL AND texto IS NOT NULL);

-- recibos
ALTER TABLE recibos DROP COLUMN cliente_nome, DROP COLUMN referencia;
ALTER TABLE recibos RENAME COLUMN cliente_nome_cif TO cliente_nome;
ALTER TABLE recibos RENAME COLUMN referencia_cif TO referencia;
ALTER TABLE recibos ADD CONSTRAINT ck_recibos_cif CHECK (cliente_nome IS NOT NULL AND referencia IS NOT NULL);

-- assinaturas_proposta (o gatilho aceita a mudanca porque so as colunas de dado pessoal mudam; DROP COLUMN nao e UPDATE)
ALTER TABLE assinaturas_proposta DROP COLUMN assinado_por, DROP COLUMN ip, DROP COLUMN aparelho, DROP COLUMN imagem_png;
ALTER TABLE assinaturas_proposta RENAME COLUMN assinado_por_cif TO assinado_por;
ALTER TABLE assinaturas_proposta RENAME COLUMN ip_cif TO ip;
ALTER TABLE assinaturas_proposta RENAME COLUMN aparelho_cif TO aparelho;
ALTER TABLE assinaturas_proposta RENAME COLUMN imagem_cif TO imagem;
ALTER TABLE assinaturas_proposta ADD CONSTRAINT ck_assinaturas_cif
    CHECK (assinado_por IS NOT NULL AND ip IS NOT NULL AND aparelho IS NOT NULL AND imagem IS NOT NULL);
CREATE OR REPLACE FUNCTION bloquear_alteracao_assinatura() RETURNS trigger AS $$
BEGIN
    IF TG_OP = 'UPDATE'
       AND (to_jsonb(NEW) - 'assinado_por' - 'ip' - 'aparelho' - 'imagem')
         = (to_jsonb(OLD) - 'assinado_por' - 'ip' - 'aparelho' - 'imagem') THEN
        RETURN NEW;
    END IF;
    RAISE EXCEPTION 'Assinatura registrada não pode ser alterada nem excluída.';
END;
$$ LANGUAGE plpgsql;

-- entregas_obra
ALTER TABLE entregas_obra DROP COLUMN assinatura_png;
ALTER TABLE entregas_obra RENAME COLUMN assinatura_cif TO assinatura;
ALTER TABLE entregas_obra ADD CONSTRAINT ck_entregas_obra_cif CHECK (assinatura IS NOT NULL);

-- textos livres
ALTER TABLE orcamentos DROP COLUMN descricao;
ALTER TABLE orcamentos RENAME COLUMN descricao_cif TO descricao;
ALTER TABLE orcamentos ADD CONSTRAINT ck_orcamentos_descricao_cif CHECK (descricao IS NOT NULL);
ALTER TABLE lancamentos_financeiros DROP COLUMN descricao;
ALTER TABLE lancamentos_financeiros RENAME COLUMN descricao_cif TO descricao;
ALTER TABLE vendas_externas DROP COLUMN descricao;
ALTER TABLE vendas_externas RENAME COLUMN descricao_cif TO descricao;
ALTER TABLE vendas_externas ADD CONSTRAINT ck_vendas_externas_descricao_cif CHECK (descricao IS NOT NULL);

-- respostas da sincronizacao
ALTER TABLE sincronizacao_operacoes DROP COLUMN resposta;
ALTER TABLE sincronizacao_operacoes RENAME COLUMN resposta_cif TO resposta;
ALTER TABLE sincronizacao_operacoes ADD CONSTRAINT ck_sincronizacao_resposta_cif CHECK (resposta IS NOT NULL);

UPDATE lgpd_controle SET fase = 'CONTRAIDO' WHERE unico;
