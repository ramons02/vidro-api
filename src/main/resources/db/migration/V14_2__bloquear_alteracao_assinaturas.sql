CREATE FUNCTION bloquear_alteracao_assinatura() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'Assinatura registrada não pode ser alterada nem excluída.';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER tg_assinaturas_imutavel
    BEFORE UPDATE OR DELETE ON assinaturas_proposta
    FOR EACH ROW EXECUTE FUNCTION bloquear_alteracao_assinatura();
