package br.com.artevidros.core.seguranca;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

/** Criptografia por campo (LGPD, Princípio V): AES-256-GCM, índice cego e troca de chave. Chaves só de teste. */
class CifradorCampoTest {
    static final String CHAVE = "chave-de-teste-com-mais-de-trinta-e-dois-caracteres";
    static final String OUTRA = "outra-chave-de-teste-com-mais-de-trinta-e-dois-car";

    private final CifradorCampo cifrador = new CifradorCampo(CHAVE, "");

    @Test
    void cifraEDecifraSemPerda() {
        String protegido = cifrador.cifrar("12345678909");
        assertThat(protegido).doesNotContain("12345678909");
        assertThat(cifrador.decifrar(protegido)).isEqualTo("12345678909");
        assertThat(cifrador.decifrar(cifrador.cifrar("Rua das Flores, 10 ção"))).isEqualTo("Rua das Flores, 10 ção");
    }

    @Test
    void mesmoValorCifraDiferenteACadaVez() {
        assertThat(cifrador.cifrar("abc")).isNotEqualTo(cifrador.cifrar("abc"));
    }

    @Test
    void nuloContinuaNulo() {
        assertThat(cifrador.cifrar(null)).isNull();
        assertThat(cifrador.decifrar(null)).isNull();
        assertThat(cifrador.indice("ctx", null)).isNull();
    }

    @Test
    void valorAdulteradoOuChaveErradaNaoDecifra() {
        String protegido = cifrador.cifrar("segredo");
        String adulterado = protegido.substring(0, protegido.length() - 4) + "AAAA";
        assertThatThrownBy(() -> cifrador.decifrar(adulterado)).isInstanceOf(IllegalStateException.class)
                .hasMessageNotContaining("segredo");
        assertThatThrownBy(() -> new CifradorCampo(OUTRA, "").decifrar(protegido))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void indiceCegoEEstavelPorContextoEComChaveProprias() {
        String a = cifrador.indice("cliente.documento", "12345678909");
        assertThat(a).hasSize(64).isEqualTo(cifrador.indice("cliente.documento", "12345678909"));
        assertThat(a).isNotEqualTo(cifrador.indice("cliente.documento", "12345678900"));
        assertThat(a).isNotEqualTo(cifrador.indice("outro.campo", "12345678909"));
        assertThat(a).isNotEqualTo(new CifradorCampo(OUTRA, "").indice("cliente.documento", "12345678909"));
        assertThat(a).doesNotContain("12345678909");
    }

    @Test
    void trocaDeChaveMantemOsDadosAntigosLegiveis() {
        String antigo = cifrador.cifrar("dado antigo");
        CifradorCampo novo = new CifradorCampo(OUTRA, CHAVE);
        assertThat(novo.decifrar(antigo)).isEqualTo("dado antigo");
        assertThat(novo.decifrar(novo.cifrar("dado novo"))).isEqualTo("dado novo");
    }

    @Test
    void chaveAusenteOuCurtaImpedeASubida() {
        assertThatThrownBy(() -> new CifradorCampo("", "")).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ARTE_VIDROS_CHAVE_DADOS");
        assertThatThrownBy(() -> new CifradorCampo("curta", "")).isInstanceOf(IllegalStateException.class);
    }
}
