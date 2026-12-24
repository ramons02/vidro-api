package br.com.artevidros.guiaobra;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

/** HU-18 (T013): restrições CHECK, UNIQUE e chaves das migrações V18_1 e V18_2 com PostgreSQL real. FR-002 e FR-007. */
class MigracoesTest extends GuiaObraTesteBase {
    private static final String INSERE_ETAPA =
            "INSERT INTO guia_etapas (orcamento_id, lista, ordem, descricao, concluida, concluida_em) VALUES (?, ?, ?, 'x', ?, ?::timestamptz)";

    @Test
    void etapaNaoRepeteOrcamentoListaEOrdem() throws Exception {
        long o = comEsquadria();
        jdbc.update(INSERE_ETAPA, o, "INSTALADOR", 1, false, null);
        assertThatThrownBy(() -> jdbc.update(INSERE_ETAPA, o, "INSTALADOR", 1, false, null))
                .isInstanceOf(DataIntegrityViolationException.class);
        jdbc.update(INSERE_ETAPA, o, "CLIENTE", 1, false, null);
        jdbc.update(INSERE_ETAPA, o, "INSTALADOR", 2, false, null);
    }

    @Test
    void listaPrecisaSerInstaladorOuCliente() throws Exception {
        long o = comEsquadria();
        assertThatThrownBy(() -> jdbc.update(INSERE_ETAPA, o, "OUTRA", 1, false, null))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void conclusaoExigeDataEPendenteNaoTem() throws Exception {
        long o = comEsquadria();
        assertThatThrownBy(() -> jdbc.update(INSERE_ETAPA, o, "CLIENTE", 1, true, null))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update(INSERE_ETAPA, o, "CLIENTE", 2, false, "2026-12-23T10:00:00-03:00"))
                .isInstanceOf(DataIntegrityViolationException.class);
        jdbc.update(INSERE_ETAPA, o, "CLIENTE", 3, true, "2026-12-23T10:00:00-03:00");
    }

    @Test
    void etapaExigeOrcamentoExistente() {
        assertThatThrownBy(() -> jdbc.update(INSERE_ETAPA, 987654L, "CLIENTE", 1, false, null))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void entregaTemUmaPorOrcamentoETamanhoLimitado() throws Exception {
        long o = comEsquadria();
        long usuario = jdbc.queryForObject("SELECT id FROM usuarios LIMIT 1", Long.class);
        // o tamanho da imagem é validado pela aplicação (a coluna só guarda o valor cifrado); no banco ficam a unicidade,
        // as chaves estrangeiras e a obrigatoriedade da coluna cifrada
        String sql = "INSERT INTO entregas_obra (orcamento_id, assinatura_cif, usuario_id) VALUES (?, ?, ?)";
        assertThatThrownBy(() -> jdbc.update(sql, o, null, usuario)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update(sql, 987654L, cif("AAAA"), usuario)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update(sql, o, cif("AAAA"), 987654L)).isInstanceOf(DataIntegrityViolationException.class);
        jdbc.update(sql, o, cif("AAAA"), usuario);
        assertThatThrownBy(() -> jdbc.update(sql, o, cif("AAAA"), usuario)).isInstanceOf(DataIntegrityViolationException.class);
    }
}
