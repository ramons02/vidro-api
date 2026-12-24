-- HU-32 (D6): a assinatura continua imutavel (HU-14), mas o UPDATE passa a ser aceito quando muda somente as colunas
-- de dado pessoal (em claro ou cifradas). DELETE e qualquer outra mudanca seguem barrados.
CREATE OR REPLACE FUNCTION bloquear_alteracao_assinatura() RETURNS trigger AS $$
BEGIN
    IF TG_OP = 'UPDATE'
       AND (to_jsonb(NEW) - 'assinado_por' - 'ip' - 'aparelho' - 'imagem_png'
                          - 'assinado_por_cif' - 'ip_cif' - 'aparelho_cif' - 'imagem_cif')
         = (to_jsonb(OLD) - 'assinado_por' - 'ip' - 'aparelho' - 'imagem_png'
                          - 'assinado_por_cif' - 'ip_cif' - 'aparelho_cif' - 'imagem_cif') THEN
        RETURN NEW;
    END IF;
    RAISE EXCEPTION 'Assinatura registrada não pode ser alterada nem excluída.';
END;
$$ LANGUAGE plpgsql;
