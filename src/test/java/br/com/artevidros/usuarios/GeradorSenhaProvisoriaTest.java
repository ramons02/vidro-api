package br.com.artevidros.usuarios;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.usuarios.GeradorSenhaProvisoria;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GeradorSenhaProvisoriaTest {

    @Test
    void geraDezCaracteresSemAmbiguosComLetraENumero() {
        Set<String> geradas = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            String s = GeradorSenhaProvisoria.gerar();
            assertThat(s).hasSize(10).doesNotContainPattern("[0OIl1]");
            assertThat(s).containsPattern("[A-Za-z]").containsPattern("[0-9]");
            geradas.add(s);
        }
        assertThat(geradas).hasSize(1000);
    }
}
