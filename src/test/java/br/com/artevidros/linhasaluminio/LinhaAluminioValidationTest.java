package br.com.artevidros.linhasaluminio;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.linhasaluminio.LinhaAluminioRequest;
import br.com.artevidros.business.linhasaluminio.LinhaAluminioValidation;
import br.com.artevidros.core.dtos.ErroCampo;
import java.util.List;
import org.junit.jupiter.api.Test;

/** HU-07 (T003): validação dos campos. FR-003, FR-004, CA-3, SC-002. */
class LinhaAluminioValidationTest {
    private static final String LIMITE = "Valor fora do limite permitido.";
    private final LinhaAluminioValidation validation = new LinhaAluminioValidation();

    private List<ErroCampo> erros(String nome, String preco, String trespasse, String desconto) {
        return validation.validarRequest(new LinhaAluminioRequest(nome, preco, trespasse, desconto));
    }

    private void unico(List<ErroCampo> e, String campo, String mensagem) {
        assertThat(e).hasSize(1);
        assertThat(e.get(0).campo()).isEqualTo(campo);
        assertThat(e.get(0).mensagem()).isEqualTo(mensagem);
    }

    @Test
    void aceitaValoresValidosELimites() {
        assertThat(erros("Suprema 25", "38.00", "3.5", "4.0")).isEmpty();
        assertThat(erros("n".repeat(80), "99999.99", "99.9", "99.9")).isEmpty();
        assertThat(erros("A", "0.01", "0", "0")).isEmpty();
        assertThat(erros("A", "38,5", "3,5", "4")).isEmpty();
    }

    @Test
    void nomeVazioOuLongo() {
        unico(erros("   ", "1", "1", "1"), "nome", "Informe o nome da linha.");
        unico(erros(null, "1", "1", "1"), "nome", "Informe o nome da linha.");
        unico(erros("n".repeat(81), "1", "1", "1"), "nome", "O nome deve ter no máximo 80 caracteres.");
    }

    @Test
    void precoZeroNegativoOuAusente() {
        for (String v : new String[] {null, "", "0", "0.00", "-1", "-0.01"}) {
            unico(erros("A", v, "1", "1"), "precoMetro", "Informe um preço maior que zero.");
        }
    }

    @Test
    void trespasseEDescontoNegativosSaoRecusados() {
        for (String v : new String[] {"-0.1", "-1", "-99"}) {
            unico(erros("A", "1", v, "1"), "trespasseCm", "O trespasse não pode ser negativo.");
            unico(erros("A", "1", "1", v), "descontoAlturaCm", "O desconto não pode ser negativo.");
        }
    }

    @Test
    void escalaELimiteExcedidosNaoSaoArredondados() {
        unico(erros("A", "10.005", "1", "1"), "precoMetro", LIMITE);
        unico(erros("A", "100000", "1", "1"), "precoMetro", LIMITE);
        unico(erros("A", "abc", "1", "1"), "precoMetro", LIMITE);
        unico(erros("A", "1", "1.25", "1"), "trespasseCm", LIMITE);
        unico(erros("A", "1", "100", "1"), "trespasseCm", LIMITE);
        unico(erros("A", "1", "1", "1.25"), "descontoAlturaCm", LIMITE);
        unico(erros("A", "1", "1", "99.95"), "descontoAlturaCm", LIMITE);
    }

    @Test
    void camposVaziosDeTrespasseEDescontoPedemOValor() {
        unico(erros("A", "1", null, "1"), "trespasseCm", "Informe o trespasse.");
        unico(erros("A", "1", "1", " "), "descontoAlturaCm", "Informe o desconto.");
    }
}
