-- Registro das remoções físicas de clientes, materiais, linhas e tipologias, para a base incremental informar os ids.
CREATE TABLE sincronizacao_removidos (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    entidade     VARCHAR(20) NOT NULL,
    entidade_id  BIGINT      NOT NULL,
    removido_em  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_sincronizacao_removidos_entidade CHECK (entidade IN ('clientes','materiais','linhas','tipologias'))
);
CREATE INDEX ix_sincronizacao_removidos ON sincronizacao_removidos (entidade, removido_em);

CREATE FUNCTION registrar_remocao_sincronizacao() RETURNS trigger AS $$
BEGIN
    INSERT INTO sincronizacao_removidos (entidade, entidade_id) VALUES (TG_ARGV[0], OLD.id);
    RETURN OLD;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER tg_clientes_removidos AFTER DELETE ON clientes
    FOR EACH ROW EXECUTE FUNCTION registrar_remocao_sincronizacao('clientes');
CREATE TRIGGER tg_materiais_removidos AFTER DELETE ON materiais
    FOR EACH ROW EXECUTE FUNCTION registrar_remocao_sincronizacao('materiais');
CREATE TRIGGER tg_linhas_removidas AFTER DELETE ON linhas_aluminio
    FOR EACH ROW EXECUTE FUNCTION registrar_remocao_sincronizacao('linhas');
CREATE TRIGGER tg_tipologias_removidas AFTER DELETE ON tipologias
    FOR EACH ROW EXECUTE FUNCTION registrar_remocao_sincronizacao('tipologias');
