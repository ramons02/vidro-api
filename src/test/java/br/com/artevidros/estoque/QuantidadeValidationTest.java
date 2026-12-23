package br.com.artevidros.estoque;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.artevidros.business.estoque.EstoqueValidation;
import br.com.artevidros.business.materiais.UnidadeMaterial;
import br.com.artevidros.core.exceptions.HttpException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** HU-25 (T004): quantidade por unidade. FR-005. */
class QuantidadeValidationTest {
    private final EstoqueValidation validation = new EstoqueValidation();

    private static BigDecimal n(String v) {
        return new BigDecimal(v);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "-0.001", "0.000"})
    void zeroOuNegativoERecusado(String v) {
        assertThatThrownBy(() -> validation.quantidade(n(v), UnidadeMaterial.UN))
                .isInstanceOfSatisfying(HttpException.class, e -> {
                    assertThat(e.getStatus().value()).isEqualTo(400);
                    assertThat(e.getMessage()).isEqualTo("Informe uma quantidade maior que zero.");
                });
    }

    @Test
    void vazioERecusado() {
        assertThatThrownBy(() -> validation.quantidade(null, UnidadeMaterial.M2))
                .hasMessage("Informe uma quantidade maior que zero.");
    }

    @ParameterizedTest
    @ValueSource(strings = {"1.5", "0.1", "2.001"})
    void unidadeInteiraRecusaFracao(String v) {
        for (UnidadeMaterial u : new UnidadeMaterial[] {UnidadeMaterial.UN, UnidadeMaterial.KIT, UnidadeMaterial.BARRA}) {
            assertThatThrownBy(() -> validation.quantidade(n(v), u))
                    .hasMessage("Esta unidade aceita apenas quantidades inteiras.");
        }
    }

    @Test
    void unidadeInteiraAceitaInteiroMesmoComEscala() {
        assertThat(validation.quantidade(n("3.000"), UnidadeMaterial.UN)).isEqualByComparingTo("3");
        assertThat(validation.quantidade(n("10"), UnidadeMaterial.BARRA)).isEqualByComparingTo("10");
    }

    @Test
    void metroQuadradoAceitaAteTresCasas() {
        assertThat(validation.quantidade(n("2.5"), UnidadeMaterial.M2)).isEqualByComparingTo("2.5");
        assertThat(validation.quantidade(n("0.001"), UnidadeMaterial.M2)).isEqualByComparingTo("0.001");
        assertThat(validation.quantidade(n("2.500"), UnidadeMaterial.M2)).isEqualByComparingTo("2.5");
    }

    @Test
    void metroQuadradoRecusaMaisDeTresCasas() {
        assertThatThrownBy(() -> validation.quantidade(n("1.0001"), UnidadeMaterial.M2))
                .isInstanceOfSatisfying(HttpException.class, e -> {
                    assertThat(e.getStatus().value()).isEqualTo(400);
                    assertThat(e.getMessage()).isEqualTo("Use até 3 casas decimais.");
                });
    }

    @Test
    void valorAcimaDoLimiteDaColunaERecusado() {
        assertThatThrownBy(() -> validation.quantidade(n("100000000000"), UnidadeMaterial.UN))
                .hasMessage("Informe uma quantidade válida.");
    }

    @Test
    void minimoAceitaZeroEsegueARegraDaUnidade() {
        assertThat(validation.minimo(null, UnidadeMaterial.UN)).isEqualByComparingTo("0");
        assertThat(validation.minimo(n("0"), UnidadeMaterial.M2)).isEqualByComparingTo("0");
        assertThat(validation.minimo(n("2.5"), UnidadeMaterial.M2)).isEqualByComparingTo("2.5");
        for (String ruim : new String[] {"-1", "1.5"}) {
            assertThatThrownBy(() -> validation.minimo(n(ruim), UnidadeMaterial.UN))
                    .isInstanceOfSatisfying(HttpException.class, e -> {
                        assertThat(e.getStatus().value()).isEqualTo(400);
                        assertThat(e.getMessage()).isEqualTo("Informe um mínimo válido.");
                    });
        }
        assertThatThrownBy(() -> validation.minimo(n("1.0001"), UnidadeMaterial.M2))
                .hasMessage("Informe um mínimo válido.");
    }
}
