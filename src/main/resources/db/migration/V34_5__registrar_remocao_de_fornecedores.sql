-- HU-32: a eliminacao fisica de fornecedor tambem informa a base incremental (mesma funcao da V22_3).
ALTER TABLE sincronizacao_removidos DROP CONSTRAINT ck_sincronizacao_removidos_entidade;
ALTER TABLE sincronizacao_removidos ADD CONSTRAINT ck_sincronizacao_removidos_entidade
    CHECK (entidade IN ('clientes','materiais','linhas','tipologias','fornecedores'));
CREATE TRIGGER tg_fornecedores_removidos AFTER DELETE ON fornecedores
    FOR EACH ROW EXECUTE FUNCTION registrar_remocao_sincronizacao('fornecedores');
