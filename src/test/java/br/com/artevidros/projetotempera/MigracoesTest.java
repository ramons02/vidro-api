package br.com.artevidros.projetotempera;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

/** HU-16 (T019): restrições CHECK das migrações V16_1, V16_2 e V16_3 com PostgreSQL real. FR-004, FR-006 e FR-007. */
class MigracoesTest extends TemperaTesteBase {

    private long itemId() throws Exception {
        return itensDe(aprovado(itemAvulso())).get(0);
    }

    @Test
    void folgaNegativaNaLinhaEhRecusada() {
        assertThatThrownBy(() -> jdbc.update("UPDATE linhas_aluminio SET desconto_vidro_largura_cm = -1 WHERE id = ?", suprema))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("UPDATE linhas_aluminio SET desconto_vidro_altura_cm = -0.1 WHERE id = ?", suprema))
                .isInstanceOf(DataIntegrityViolationException.class);
        jdbc.update("UPDATE linhas_aluminio SET desconto_vidro_altura_cm = 0 WHERE id = ?", suprema);
    }

    @Test
    void furosSemDiametroSaoRecusados() throws Exception {
        long item = itemId();
        assertThatThrownBy(() -> jdbc.update("INSERT INTO projeto_tempera_itens (orcamento_item_id, furos_quantidade)"
                + " VALUES (?, 2)", item)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("INSERT INTO projeto_tempera_itens (orcamento_item_id, furos_quantidade,"
                + " furo_diametro_mm) VALUES (?, 0, 10)", item)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("INSERT INTO projeto_tempera_itens (orcamento_item_id, furos_quantidade,"
                + " furo_diametro_mm) VALUES (?, 51, 10)", item)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("INSERT INTO projeto_tempera_itens (orcamento_item_id, lapidacao)"
                + " VALUES (?, 'XYZ')", item)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void folgasGuardadasPrecisamDeAsDuasEDaData() throws Exception {
        long item = itemId();
        assertThatThrownBy(() -> jdbc.update("INSERT INTO projeto_tempera_itens (orcamento_item_id,"
                + " desconto_vidro_largura_cm) VALUES (?, 6)", item)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("INSERT INTO projeto_tempera_itens (orcamento_item_id,"
                + " desconto_vidro_largura_cm, desconto_vidro_altura_cm) VALUES (?, 6, 7)", item))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void umRegistroPorItem() throws Exception {
        long item = itemId();
        jdbc.update("INSERT INTO projeto_tempera_itens (orcamento_item_id) VALUES (?)", item);
        assertThatThrownBy(() -> jdbc.update("INSERT INTO projeto_tempera_itens (orcamento_item_id) VALUES (?)", item))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void espessuraETemperadoSoParaVidro() {
        long ferragem = jdbc.queryForObject("INSERT INTO materiais (nome, nome_busca, categoria, unidade, preco)"
                + " VALUES ('Dobradiça', 'dobradica', 'FERRAGEM', 'UN', 10) RETURNING id", Long.class);
        assertThatThrownBy(() -> jdbc.update("UPDATE materiais SET espessura_mm = 8 WHERE id = ?", ferragem))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("UPDATE materiais SET temperado = true WHERE id = ?", ferragem))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("UPDATE materiais SET espessura_mm = 1 WHERE id = ?", vidroId))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("UPDATE materiais SET espessura_mm = 31 WHERE id = ?", vidroId))
                .isInstanceOf(DataIntegrityViolationException.class);
        jdbc.update("UPDATE materiais SET espessura_mm = 30 WHERE id = ?", vidroId);
        assertThat(jdbc.queryForObject("SELECT espessura_mm FROM materiais WHERE id = ?", Integer.class, vidroId))
                .isEqualTo(30);
    }

    @Test
    void canalDoEnvioPrecisaSerPdfOuWhatsapp() throws Exception {
        long orcamento = aprovado(itemAvulso());
        long usuario = jdbc.queryForObject("SELECT id FROM usuarios LIMIT 1", Long.class);
        assertThatThrownBy(() -> jdbc.update("INSERT INTO envios_tempera (orcamento_id, canal, usuario_id)"
                + " VALUES (?, 'EMAIL', ?)", orcamento, usuario)).isInstanceOf(DataIntegrityViolationException.class);
        jdbc.update("INSERT INTO envios_tempera (orcamento_id, canal, usuario_id) VALUES (?, 'PDF', ?)", orcamento, usuario);
    }
}
