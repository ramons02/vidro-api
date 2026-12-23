package br.com.artevidros.materiais;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.materiais.MaterialRequest;
import br.com.artevidros.business.materiais.MaterialValidation;
import br.com.artevidros.core.dtos.ErroCampo;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/** HU-06 (T004): preço sem arredondamento errado. FR-004, CA-6, SC-002. */
class PrecoValidacaoTest {
    private static final String MSG_FORMATO = "Informe o preço com vírgula e até 2 casas decimais.";
    private static final String MSG_FAIXA = "O preço deve ser de R$ 0,01 até R$ 999.999,99.";
    private final MaterialValidation validation = new MaterialValidation();

    private List<ErroCampo> erros(String preco) {
        return validation.validarRequest(new MaterialRequest("Vidro", "VIDRO", "M2", preco));
    }

    @Test
    void milValoresValidosSaoLidosExatamenteSemPerdaDeCentavo() {
        for (int i = 0; i < 1000; i++) {
            long centavos = 1 + (i * 999_999L * 100 / 1000) + (i % 7);
            BigDecimal esperado = BigDecimal.valueOf(centavos, 2);
            String texto = switch (i % 3) {
                case 0 -> esperado.toPlainString();
                case 1 -> esperado.stripTrailingZeros().scale() <= 0 ? esperado.toBigInteger().toString()
                        : esperado.toPlainString();
                default -> esperado.setScale(2).toPlainString();
            };
            assertThat(erros(texto)).as(texto).isEmpty();
            assertThat(MaterialValidation.lerPreco(texto)).as(texto).isEqualByComparingTo(esperado);
            assertThat(MaterialValidation.lerPreco(texto).scale()).isEqualTo(2);
        }
    }

    @Test
    void aceitaOsLimites() {
        assertThat(erros("0.01")).isEmpty();
        assertThat(erros("999999.99")).isEmpty();
        assertThat(MaterialValidation.lerPreco("1234")).isEqualTo(new BigDecimal("1234.00"));
        assertThat(MaterialValidation.lerPreco("12.5")).isEqualTo(new BigDecimal("12.50"));
    }

    @Test
    void recusaForaDaFaixaComAMensagemDaFaixa() {
        for (String valor : new String[] {"0", "0.00", "-1", "-0.01", "1000000", "1000000.00"}) {
            List<ErroCampo> e = erros(valor);
            assertThat(e).as(valor).hasSize(1);
            assertThat(e.get(0).campo()).isEqualTo("preco");
            assertThat(e.get(0).mensagem()).as(valor).isEqualTo(MSG_FAIXA);
        }
    }

    @Test
    void maisDeDuasCasasEFormatoInvalidoSaoRecusadosSemArredondar() {
        for (String valor : new String[] {"12.345", "0.001", "12.500", "1,5", "1.234,56", "12.", ".5", "abc", "1e3", "1 000", "R$ 10"}) {
            List<ErroCampo> e = erros(valor);
            assertThat(e).as(valor).hasSize(1);
            assertThat(e.get(0).mensagem()).as(valor).isEqualTo(MSG_FORMATO);
        }
    }

    @Test
    void vazioPedeOPreco() {
        for (String valor : new String[] {null, "", "   "}) {
            assertThat(erros(valor)).hasSize(1);
            assertThat(erros(valor).get(0).mensagem()).isEqualTo("Informe o preço.");
        }
    }
}
