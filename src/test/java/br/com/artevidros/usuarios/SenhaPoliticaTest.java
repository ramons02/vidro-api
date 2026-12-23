package br.com.artevidros.usuarios;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.usuarios.SenhaPolitica;
import br.com.artevidros.core.dtos.ErroCampo;
import java.util.List;
import org.junit.jupiter.api.Test;

class SenhaPoliticaTest {

    private List<ErroCampo> validar(String nova, String confirmacao, boolean igualAAtual) {
        return SenhaPolitica.validar(nova, confirmacao, igualAAtual);
    }

    @Test
    void senhaValidaNaoTemErros() {
        assertThat(validar("Senha1234", "Senha1234", false)).isEmpty();
    }

    @Test
    void menosDeOitoCaracteres() {
        assertThat(validar("Ab1", "Ab1", false)).containsExactly(
                new ErroCampo("senhaNova", "A senha deve ter pelo menos 8 caracteres."));
    }

    @Test
    void maisDeCentoEVinteEOitoCaracteres() {
        String longa = "a1".repeat(65);
        assertThat(validar(longa, longa, false)).containsExactly(
                new ErroCampo("senhaNova", "A senha deve ter no máximo 128 caracteres."));
        String limite = "a1".repeat(64);
        assertThat(validar(limite, limite, false)).isEmpty();
    }

    @Test
    void semNumeroOuSemLetra() {
        var msg = new ErroCampo("senhaNova", "A senha deve ter ao menos 1 letra e 1 número.");
        assertThat(validar("SomenteLetras", "SomenteLetras", false)).containsExactly(msg);
        assertThat(validar("123456789", "123456789", false)).containsExactly(msg);
    }

    @Test
    void igualAAtualEConfirmacaoDiferente() {
        assertThat(validar("Senha1234", "Outra1234", true)).containsExactly(
                new ErroCampo("senhaNova", "A nova senha deve ser diferente da senha provisória."),
                new ErroCampo("confirmacao", "A confirmação deve ser igual à nova senha."));
    }

    @Test
    void nulosContamComoVazios() {
        assertThat(validar(null, null, false)).extracting(ErroCampo::campo).containsExactly("senhaNova");
    }
}
