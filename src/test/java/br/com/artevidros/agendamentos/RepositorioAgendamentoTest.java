package br.com.artevidros.agendamentos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

/** HU-20 (T016): restrições CHECK do banco e tempo da listagem com 500 compromissos. FR-002 e SC-001. */
class RepositorioAgendamentoTest extends AgendamentoTesteBase {

    private void inserir(String tipo, String situacao, String canceladoEm, String endereco) {
        jdbc.update("INSERT INTO agendamentos (tipo, cliente_id, data, hora, endereco_cif, situacao, cancelado_em, usuario_id)"
                + " VALUES (?, ?, '2026-12-24', '10:00', ?, ?, " + canceladoEm + ", ?)", tipo, clienteId, endereco == null ? null : cif(endereco), situacao,
                jdbc.queryForObject("SELECT id FROM usuarios ORDER BY id LIMIT 1", Long.class));
    }

    @Test
    void aceitaLinhaValida() {
        inserir("MEDICAO", "AGENDADO", "NULL", ENDERECO);
        inserir("INSTALACAO", "CANCELADO", "now()", ENDERECO);
        assertThat(total()).isEqualTo(2);
    }

    @Test
    void rejeitaTipoSituacaoCancelamentoEEnderecoInvalidos() {
        assertThatThrownBy(() -> inserir("VISITA", "AGENDADO", "NULL", ENDERECO)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> inserir("MEDICAO", "FEITO", "NULL", ENDERECO)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> inserir("MEDICAO", "CANCELADO", "NULL", ENDERECO)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> inserir("MEDICAO", "AGENDADO", "now()", ENDERECO)).isInstanceOf(DataIntegrityViolationException.class);
        // endereço sem valor: a coluna cifrada é obrigatória no banco (o tamanho e o branco são validados pela aplicação)
        assertThatThrownBy(() -> inserir("MEDICAO", "AGENDADO", "NULL", null)).isInstanceOf(DataIntegrityViolationException.class);
        assertThat(total()).isZero();
    }

    @Test
    void listaQuinhentosCompromissosEmAteDoisSegundos() throws Exception {
        long usuario = jdbc.queryForObject("SELECT id FROM usuarios ORDER BY id LIMIT 1", Long.class);
        jdbc.update("INSERT INTO agendamentos (tipo, cliente_id, data, hora, endereco_cif, usuario_id)"
                + " SELECT 'MEDICAO', ?, DATE '2026-12-24' + (g / 24), make_time(g % 24, 0, 0), ?, ?"
                + " FROM generate_series(0, 499) g", clienteId, cif("Rua X"), usuario);
        assertThat(total()).isEqualTo(500);
        long inicio = System.nanoTime();
        var l = listar("?limite=500");
        long ms = (System.nanoTime() - inicio) / 1_000_000;
        assertThat(l).hasSize(500);
        assertThat(ms).isLessThan(2000);
    }
}
