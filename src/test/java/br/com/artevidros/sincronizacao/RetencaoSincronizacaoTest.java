package br.com.artevidros.sincronizacao;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.sincronizacao.RetencaoSincronizacao;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** HU-32 (T014, D12): a resposta guardada da sincronização some depois de 30 dias. */
class RetencaoSincronizacaoTest extends SincronizacaoTesteBase {
    @Autowired
    RetencaoSincronizacao retencao;

    private void operacao(int diasAtras) {
        jdbc.update("INSERT INTO sincronizacao_operacoes (chave, dispositivo_id, tipo, resultado, editado_em, resposta_cif,"
                + " data_hora_criacao) VALUES (?, ?, 'CRIAR_CLIENTE', 'APLICADA', now(), ?,"
                + " now() - make_interval(days => ?))", UUID.randomUUID(), UUID.randomUUID(), cif("{}"), diasAtras);
    }

    @Test
    void apagaSoOQuePassouDeTrintaDias() {
        operacao(31);
        operacao(45);
        operacao(29);
        operacao(0);
        assertThat(retencao.apagarVencidas()).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM sincronizacao_operacoes", Long.class)).isEqualTo(2);
        assertThat(retencao.apagarVencidas()).isZero();
    }
}
