package br.com.artevidros.orcamentos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;

/** HU-15 (T006): a decisão grava data, hora e usuário; o banco impõe a regra. FR-005, SC-005, CA-5. */
class RegistroDecisaoTest extends AcompanhamentoTesteBase {

    @Test
    void aprovarGravaDataEUsuarioDaSessaoESomaVersao() throws Exception {
        long id = enviadoDe("Ana Souza", "Janela");
        int versaoAntes = jdbc.queryForObject("SELECT versao FROM orcamentos WHERE id = ?", Integer.class, id);
        OffsetDateTime antes = OffsetDateTime.now().minusSeconds(2);
        aprovarBruto(id);
        var o = jdbc.queryForMap("SELECT decidido_em, decidido_por, versao FROM orcamentos WHERE id = ?", id);
        OffsetDateTime em = jdbc.queryForObject("SELECT decidido_em FROM orcamentos WHERE id = ?", OffsetDateTime.class, id);
        assertThat(Duration.between(antes, em).abs()).isLessThan(Duration.ofMinutes(1));
        Long dono = jdbc.queryForObject("SELECT id FROM usuarios WHERE email = ?", Long.class, DONO);
        assertThat(((Number) o.get("decidido_por")).longValue()).isEqualTo(dono);
        assertThat(((Number) o.get("versao")).intValue()).isEqualTo(versaoAntes + 1);
    }

    @Test
    void respostaTrazOResumoComADecisao() throws Exception {
        long id = enviadoDe("Ana Souza", "Janela");
        var d = corpo(recusarBruto(id)).get("dados");
        assertThat(d.get("id").asLong()).isEqualTo(id);
        assertThat(d.get("clienteNome").asString()).isEqualTo("Ana Souza");
        assertThat(d.get("decididoEm").isNull()).isFalse();
        assertThat(d.get("status").asString()).isEqualTo("RECUSADO");
    }

    @Test
    void restricaoDoBancoExigeDecisaoSoParaAprovadoERecusado() throws Exception {
        long id = enviadoDe("Ana Souza", "Janela");
        assertThatThrownBy(() -> jdbc.update("UPDATE orcamentos SET status = 'APROVADO' WHERE id = ?", id))
                .hasMessageContaining("ck_orcamentos_decisao");
        assertThatThrownBy(() -> jdbc.update("UPDATE orcamentos SET decidido_em = now(), decidido_por = (SELECT min(id) FROM usuarios) WHERE id = ?", id))
                .hasMessageContaining("ck_orcamentos_decisao");
        assertThatThrownBy(() -> jdbc.update("UPDATE orcamentos SET status = 'APROVADO', decidido_em = now() WHERE id = ?", id))
                .hasMessageContaining("ck_orcamentos_decisao");
        assertThat(statusDe(id)).isEqualTo("ENVIADO");
    }
}
