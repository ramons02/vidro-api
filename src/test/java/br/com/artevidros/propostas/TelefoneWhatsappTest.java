package br.com.artevidros.propostas;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.propostas.TelefoneWhatsapp;
import org.junit.jupiter.api.Test;

/** HU-13 (T001): normalização do telefone para o formato internacional. FR-007, D7. */
class TelefoneWhatsappTest {

    @Test
    void onzeDigitosRecebemPrefixo55() {
        assertThat(TelefoneWhatsapp.normalizar("(31) 98822-1010")).isEqualTo("5531988221010");
        assertThat(TelefoneWhatsapp.normalizar("31988221010")).isEqualTo("5531988221010");
    }

    @Test
    void dezDigitosRecebemPrefixo55() {
        assertThat(TelefoneWhatsapp.normalizar("3133445566")).isEqualTo("553133445566");
        assertThat(TelefoneWhatsapp.normalizar("(31) 3344-5566")).isEqualTo("553133445566");
    }

    @Test
    void dozeETrezeDigitosComecandoPor55SaoMantidos() {
        assertThat(TelefoneWhatsapp.normalizar("+55 31 98822-1010")).isEqualTo("5531988221010");
        assertThat(TelefoneWhatsapp.normalizar("553133445566")).isEqualTo("553133445566");
    }

    @Test
    void dozeOuTrezeDigitosSemPrefix55SaoInvalidos() {
        assertThat(TelefoneWhatsapp.normalizar("123456789012")).isNull();
        assertThat(TelefoneWhatsapp.normalizar("1234567890123")).isNull();
    }

    @Test
    void outrosTamanhosSaoInvalidos() {
        assertThat(TelefoneWhatsapp.normalizar("988221010")).isNull();
        assertThat(TelefoneWhatsapp.normalizar("12345")).isNull();
        assertThat(TelefoneWhatsapp.normalizar("55319882210101")).isNull();
    }

    @Test
    void vazioOuSemDigitosEInvalido() {
        assertThat(TelefoneWhatsapp.normalizar(null)).isNull();
        assertThat(TelefoneWhatsapp.normalizar("")).isNull();
        assertThat(TelefoneWhatsapp.normalizar("   ")).isNull();
        assertThat(TelefoneWhatsapp.normalizar("abc")).isNull();
    }

    @Test
    void estaVazioReconheceAusenciaDeTelefone() {
        assertThat(TelefoneWhatsapp.semTelefone(null)).isTrue();
        assertThat(TelefoneWhatsapp.semTelefone(" ")).isTrue();
        assertThat(TelefoneWhatsapp.semTelefone("12345")).isFalse();
    }
}
