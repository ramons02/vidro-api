-- HU-32 (versao final, lancamento C): apaga as colunas em claro dos dados pessoais e deixa so as cifradas (sufixo _cif).
-- A producao nasce com banco vazio, entao nao ha fase de transicao: em banco sem dado em claro este script roda sozinho,
-- sem exigir a fase VERIFICADO. Em banco COM dado em claro ele se recusa a rodar (nunca apaga sem verificacao): so segue se
-- a fase for VERIFICADO e nao houver linha em claro sem o par cifrado (banco legado, que usa o comando de linha
-- preencher/verificar da versao anterior; ver vidro-docs, specs/032, plan.md). Nao tem volta.
DO $$
DECLARE
    par TEXT[];
    pares TEXT[] := ARRAY[
        'clientes:nome:nome_cif:t', 'clientes:telefone:telefone_cif:t', 'clientes:email:email_cif:t',
        'clientes:endereco:endereco_cif:t', 'usuarios:email:email_cif:t', 'fornecedores:telefone:telefone_cif:t',
        'fornecedores:whatsapp:whatsapp_cif:t', 'agendamentos:endereco:endereco_cif:t',
        'agendamentos:observacao:observacao_cif:t', 'contratos:contratante_nome:contratante_nome_cif:t',
        'contratos:contratante_complemento:contratante_complemento_cif:t', 'contratos:texto:texto_cif:t',
        'recibos:cliente_nome:cliente_nome_cif:t', 'recibos:referencia:referencia_cif:t',
        'assinaturas_proposta:assinado_por:assinado_por_cif:t', 'assinaturas_proposta:ip:ip_cif:t',
        'assinaturas_proposta:aparelho:aparelho_cif:t', 'assinaturas_proposta:imagem_png:imagem_cif:b',
        'entregas_obra:assinatura_png:assinatura_cif:b', 'orcamentos:descricao:descricao_cif:t',
        'lancamentos_financeiros:descricao:descricao_cif:t', 'vendas_externas:descricao:descricao_cif:t',
        'sincronizacao_operacoes:resposta:resposta_cif:t'];
    tem_claro BOOLEAN := FALSE;
    sem_par BOOLEAN := FALSE;
    achou BOOLEAN;
    medida TEXT;
    item TEXT;
BEGIN
    FOREACH item IN ARRAY pares LOOP
        par := string_to_array(item, ':');
        medida := CASE WHEN par[4] = 'b' THEN 'octet_length(' || quote_ident(par[2]) || ') > 0'
                       ELSE 'length(' || quote_ident(par[2]) || '::text) > 0' END;
        EXECUTE format('SELECT EXISTS (SELECT 1 FROM %I WHERE %I IS NOT NULL AND %s)', par[1], par[2], medida) INTO achou;
        IF achou THEN
            tem_claro := TRUE;
            EXECUTE format('SELECT EXISTS (SELECT 1 FROM %I WHERE %I IS NULL AND %I IS NOT NULL AND %s)', par[1], par[3],
                    par[2], medida) INTO achou;
            sem_par := sem_par OR achou;
        END IF;
    END LOOP;
    IF tem_claro AND (SELECT fase FROM lgpd_controle WHERE unico) <> 'VERIFICADO' THEN
        RAISE EXCEPTION 'Contracao recusada: ha dado pessoal em claro e a fase nao e VERIFICADO. Rode preencher e verificar (versao anterior) antes.';
    END IF;
    IF sem_par THEN
        RAISE EXCEPTION 'Contracao recusada: ha dado pessoal em claro sem o par cifrado. Rode preencher e verificar antes.';
    END IF;
END $$;

-- clientes
DROP INDEX IF EXISTS ix_clientes_nome_busca;
DROP INDEX IF EXISTS ix_clientes_telefone;
ALTER TABLE clientes
    DROP COLUMN nome, DROP COLUMN nome_busca, DROP COLUMN telefone, DROP COLUMN email, DROP COLUMN endereco;
ALTER TABLE clientes ADD CONSTRAINT ck_clientes_nome_cif CHECK (nome_cif IS NOT NULL);

-- usuarios
ALTER TABLE usuarios DROP CONSTRAINT IF EXISTS uk_usuarios_email;
ALTER TABLE usuarios DROP CONSTRAINT IF EXISTS ck_usuarios_email_minusculo;
ALTER TABLE usuarios DROP COLUMN email;
ALTER TABLE usuarios ADD CONSTRAINT ck_usuarios_email_cif CHECK (email_cif IS NOT NULL);

-- fornecedores (as CHECK de formato caem com as colunas em claro)
ALTER TABLE fornecedores DROP COLUMN telefone, DROP COLUMN whatsapp;
ALTER TABLE fornecedores ADD CONSTRAINT ck_fornecedores_contato CHECK (telefone_cif IS NOT NULL OR whatsapp_cif IS NOT NULL);

-- agendamentos
ALTER TABLE agendamentos DROP COLUMN endereco, DROP COLUMN observacao;
ALTER TABLE agendamentos ADD CONSTRAINT ck_agend_endereco_cif CHECK (endereco_cif IS NOT NULL);

-- contratos
ALTER TABLE contratos DROP COLUMN contratante_nome, DROP COLUMN contratante_complemento, DROP COLUMN texto;
ALTER TABLE contratos ADD CONSTRAINT ck_contratos_cif CHECK (contratante_nome_cif IS NOT NULL AND texto_cif IS NOT NULL);

-- recibos
ALTER TABLE recibos DROP COLUMN cliente_nome, DROP COLUMN referencia;
ALTER TABLE recibos ADD CONSTRAINT ck_recibos_cif CHECK (cliente_nome_cif IS NOT NULL AND referencia_cif IS NOT NULL);

-- assinaturas_proposta (o gatilho da V34_3 ja aceita a mudanca porque so as colunas de dado pessoal mudam)
ALTER TABLE assinaturas_proposta DROP COLUMN assinado_por, DROP COLUMN ip, DROP COLUMN aparelho, DROP COLUMN imagem_png;
ALTER TABLE assinaturas_proposta ADD CONSTRAINT ck_assinaturas_cif
    CHECK (assinado_por_cif IS NOT NULL AND ip_cif IS NOT NULL AND aparelho_cif IS NOT NULL AND imagem_cif IS NOT NULL);

-- entregas_obra
ALTER TABLE entregas_obra DROP COLUMN assinatura_png;
ALTER TABLE entregas_obra ADD CONSTRAINT ck_entregas_obra_cif CHECK (assinatura_cif IS NOT NULL);

-- textos livres
ALTER TABLE orcamentos DROP COLUMN descricao;
ALTER TABLE orcamentos ADD CONSTRAINT ck_orcamentos_descricao_cif CHECK (descricao_cif IS NOT NULL);
ALTER TABLE lancamentos_financeiros DROP COLUMN descricao;
ALTER TABLE vendas_externas DROP COLUMN descricao;
ALTER TABLE vendas_externas ADD CONSTRAINT ck_vendas_externas_descricao_cif CHECK (descricao_cif IS NOT NULL);

-- respostas da sincronizacao
ALTER TABLE sincronizacao_operacoes DROP COLUMN resposta;
ALTER TABLE sincronizacao_operacoes ADD CONSTRAINT ck_sincronizacao_resposta_cif CHECK (resposta_cif IS NOT NULL);

UPDATE lgpd_controle SET fase = 'CONTRAIDO' WHERE unico;
