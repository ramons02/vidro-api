package br.com.artevidros.tipologias;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

/** HU-08 (T004): migrações V8_1 e V8_2. FR-007 e SC-004. */
class TipologiaMigracaoTest extends TipologiaTesteBase {

    private static final String INSERT_BASE = "INSERT INTO tipologias (nome, categoria, folhas, modelo, propria,"
            + " linha_aluminio_id, trespasse_cm, desconto_altura_cm, meia_esquadria) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

    @Test
    void biblioteca_inicial_tem_12_tipologias_nao_proprias_e_ativas() {
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tipologias WHERE NOT propria AND ativo", Integer.class))
                .isEqualTo(12);
    }

    @Test
    void as_tres_categorias_estao_presentes_com_a_contagem_esperada() {
        assertThat(contar("VIDRO_TEMPERADO")).isEqualTo(6);
        assertThat(contar("VIDRO_COMUM")).isEqualTo(2);
        assertThat(contar("ALUMINIO")).isEqualTo(4);
    }

    @Test
    void folhas_entre_1_e_8_e_nomes_unicos() {
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tipologias WHERE folhas NOT BETWEEN 1 AND 8",
                Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(DISTINCT lower(nome)) FROM tipologias WHERE NOT propria",
                Integer.class)).isEqualTo(12);
    }

    @Test
    void aluminio_da_biblioteca_usa_meia_esquadria_e_nao_guarda_linha() {
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tipologias WHERE categoria = 'ALUMINIO' AND NOT propria"
                + " AND meia_esquadria AND linha_aluminio_id IS NULL AND trespasse_cm IS NULL"
                + " AND desconto_altura_cm IS NULL", Integer.class)).isEqualTo(4);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tipologias WHERE categoria <> 'ALUMINIO'"
                + " AND meia_esquadria IS NOT NULL", Integer.class)).isZero();
    }

    @Test
    void nomes_de_amostra_esperados() {
        List<String> nomes = jdbc.queryForList("SELECT nome FROM tipologias WHERE NOT propria ORDER BY id",
                String.class);
        assertThat(nomes).contains("Box frontal 2 folhas", "Box de canto", "Porta pivotante",
                "Porta de correr 2 folhas", "Sacada 6 folhas", "Guarda-corpo", "Espelho lapidado", "Tampo de mesa",
                "Janela 2 folhas", "Janela 4 folhas", "Porta de correr", "Maxim-ar");
    }

    @Test
    void restricoes_rejeitam_dados_invalidos() {
        assertRejeita("X", "OUTRA", 1, "BOX", false, null, null, null, null);
        assertRejeita("X", "VIDRO_COMUM", 0, "BOX", false, null, null, null, null);
        assertRejeita("X", "VIDRO_COMUM", 9, "BOX", false, null, null, null, null);
        assertRejeita("X", "VIDRO_COMUM", 1, "ARCO", false, null, null, null, null);
        assertRejeita("   ", "VIDRO_COMUM", 1, "BOX", false, null, null, null, null);
        // alumínio exige meia esquadria definida
        assertRejeita("X", "ALUMINIO", 1, "JANELA", false, null, null, null, null);
        // vidro não aceita campos de alumínio
        assertRejeita("X", "VIDRO_COMUM", 1, "BOX", false, null, null, null, true);
        // trespasse sem desconto
        assertRejeita("X", "ALUMINIO", 1, "JANELA", false, null, "3.0", null, true);
        // própria de alumínio exige linha e valores
        assertRejeita("X", "ALUMINIO", 1, "JANELA", true, null, null, null, true);
    }

    @Test
    void chave_estrangeira_aponta_para_linhas_aluminio() {
        assertRejeita("X", "ALUMINIO", 1, "JANELA", true, 999999L, "3.0", "4.0", true);
        long linha = jdbc.queryForObject("INSERT INTO linhas_aluminio (nome, preco_metro, trespasse_cm,"
                + " desconto_altura_cm) VALUES ('Linha Fk', 10, 3, 4) RETURNING id", Long.class);
        try {
            jdbc.update(INSERT_BASE, "Propria FK", "ALUMINIO", 2, "JANELA", true, linha, new java.math.BigDecimal("3.0"),
                    new java.math.BigDecimal("4.0"), true);
            assertThatThrownBy(() -> jdbc.update("DELETE FROM linhas_aluminio WHERE id = ?", linha))
                    .isInstanceOf(DataIntegrityViolationException.class);
        } finally {
            jdbc.update("DELETE FROM tipologias WHERE propria");
            jdbc.update("DELETE FROM linhas_aluminio WHERE id = ?", linha);
        }
    }

    private int contar(String categoria) {
        return jdbc.queryForObject("SELECT count(*) FROM tipologias WHERE NOT propria AND categoria = ?",
                Integer.class, categoria);
    }

    private void assertRejeita(String nome, String categoria, int folhas, String modelo, boolean propria,
            Long linha, String trespasse, String desconto, Boolean meia) {
        assertThatThrownBy(() -> jdbc.update(INSERT_BASE, nome, categoria, folhas, modelo, propria, linha,
                trespasse == null ? null : new java.math.BigDecimal(trespasse),
                desconto == null ? null : new java.math.BigDecimal(desconto), meia))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
