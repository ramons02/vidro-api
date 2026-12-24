package br.com.artevidros.fornecedores;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

/** HU-21 (T004): tabelas, restrições, índice único e chaves estrangeiras criadas pelas migrações. */
class MigracaoFornecedoresTest extends FornecedorTesteBase {

    private boolean existe(String sql, Object... args) {
        return Boolean.TRUE.equals(jdbc.queryForObject(sql, Boolean.class, args));
    }

    @Test
    void criaTabelasColunasEIndice() {
        assertThat(existe("SELECT to_regclass('fornecedores') IS NOT NULL")).isTrue();
        assertThat(existe("SELECT to_regclass('fornecedor_categorias') IS NOT NULL")).isTrue();
        assertThat(existe("SELECT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'materiais'"
                + " AND column_name = 'fornecedor_id')")).isTrue();
        assertThat(existe("SELECT EXISTS (SELECT 1 FROM pg_indexes WHERE indexname = 'uk_fornecedores_nome_ativo')")).isTrue();
        assertThat(existe("SELECT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_envios_tempera_fornecedor')")).isTrue();
    }

    @Test
    void restricoesDeCategoriaPrazoEContato() {
        long id = jdbc.queryForObject("INSERT INTO fornecedores (nome, telefone_cif) VALUES ('F', ?) RETURNING id",
                Long.class, cif("3133334444"));
        assertThatThrownBy(() -> jdbc.update("INSERT INTO fornecedor_categorias VALUES (?, 'MADEIRA')", id))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("INSERT INTO fornecedores (nome, telefone_cif, prazo_medio_dias)"
                + " VALUES ('G', ?, 366)", cif("3133334444"))).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("INSERT INTO fornecedores (nome, telefone_cif, prazo_medio_dias)"
                + " VALUES ('H', ?, -1)", cif("3133334444"))).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("INSERT INTO fornecedores (nome, telefone_cif) VALUES ('  ', ?)",
                cif("3133334444")))
                .isInstanceOf(DataIntegrityViolationException.class);
        jdbc.update("INSERT INTO fornecedor_categorias VALUES (?, 'VIDRO')", id);
        assertThatThrownBy(() -> jdbc.update("INSERT INTO fornecedor_categorias VALUES (?, 'VIDRO')", id))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void envioDeTemperaExigeFornecedorExistente() {
        assertThat(existe("SELECT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_envios_tempera_fornecedor'"
                + " AND contype = 'f' AND confrelid = 'fornecedores'::regclass)")).isTrue();
    }
}
