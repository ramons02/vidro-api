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

    @Test
    void indicesTrazemChaveAtualEAnterior() {
        CifradorCampo trocado = new CifradorCampo(OUTRA, CHAVE);
        java.util.List<String> indices = trocado.indices("usuario.email", "a@b.com");
        assertThat(indices).hasSize(2);
        assertThat(indices.get(0)).isEqualTo(trocado.indice("usuario.email", "a@b.com"));
        assertThat(indices.get(1)).isEqualTo(cifrador.indice("usuario.email", "a@b.com"));
        assertThat(cifrador.indices("usuario.email", "a@b.com")).hasSize(1);
        assertThat(cifrador.indices("usuario.email", null)).isEmpty();
    }

    @Test
    void bytesIdaEVoltaComIdentificadorDaChave() {
        byte[] original = "conteudo do arquivo".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] cifrado = cifrador.cifrarBytes(original);
        assertThat(new String(cifrado, java.nio.charset.StandardCharsets.ISO_8859_1)).doesNotContain("conteudo");
        assertThat(cifrador.decifrarBytes(cifrado)).isEqualTo(original);
        assertThat(new CifradorCampo(OUTRA, CHAVE).decifrarBytes(cifrado)).isEqualTo(original);
        assertThat(new CifradorCampo(OUTRA, "").idChave()).isNotEqualTo(cifrador.idChave());
        assertThat(cifrador.idChave()).hasSize(8);
    }

    @Test
    void bytesAdulteradosOuComChaveDesconhecidaFalhamSemVazarConteudo() {
        byte[] cifrado = cifrador.cifrarBytes("segredo-do-arquivo".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        byte[] adulterado = cifrado.clone();
        adulterado[adulterado.length - 1] ^= 1;
        assertThatThrownBy(() -> cifrador.decifrarBytes(adulterado)).isInstanceOf(IllegalStateException.class)
                .hasMessageNotContaining("segredo");
        assertThatThrownBy(() -> new CifradorCampo(OUTRA, "").decifrarBytes(cifrado))
                .isInstanceOf(IllegalStateException.class).hasMessageNotContaining("segredo");
    }

    @Test
    void identificaAChaveDoValorEAUsoDaAtual() {
        String antigo = cifrador.cifrar("x");
        CifradorCampo novo = new CifradorCampo(OUTRA, CHAVE);
        assertThat(novo.idDoValor(antigo)).isEqualTo(cifrador.idChave());
        assertThat(novo.usaChaveAtual(antigo)).isFalse();
        assertThat(novo.usaChaveAtual(novo.cifrar("x"))).isTrue();
        assertThat(novo.usaChaveAtual(null)).isTrue();
    }

    @Test
    void lerUsaOCifradoEEmReservaOClaro() {
        assertThat(cifrador.ler(cifrador.cifrar("novo"), "velho")).isEqualTo("novo");
        assertThat(cifrador.ler(null, "velho")).isEqualTo("velho");
        assertThat(cifrador.ler(null, null)).isNull();
    }
}
