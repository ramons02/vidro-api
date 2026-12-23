package br.com.artevidros.orcamentos.calculo;

import static br.com.artevidros.orcamentos.calculo.VetoresEsquadria.d;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.orcamentos.calculo.ParametrosEsquadria;
import br.com.artevidros.business.orcamentos.calculo.ResultadoEsquadria;
import org.junit.jupiter.api.Test;

/** HU-12 (T005): troca de linha e precedência entre linha e tipologia. FR-007, CA-6, D3. */
class CalculoEsquadriaTrocaLinhaTest {

    @Test
    void v8TrocaOsParametrosEMantemOsMetros() throws Exception {
        var v1 = VetoresEsquadria.caso("V1");
        var v8 = VetoresEsquadria.caso("V8");
        ResultadoEsquadria antes = CalculoEsquadriaCortesTest.calcular(v1);
        ResultadoEsquadria depois = CalculoEsquadriaCortesTest.calcular(v8);
        assertThat(depois.cortes().get(2).medidaCm()).isEqualTo(d("54.0"));
        assertThat(depois.cortes().get(3).medidaCm()).isEqualTo(d("115.0"));
        assertThat(depois.perfilTotalM()).isEqualTo(antes.perfilTotalM());
        assertThat(depois.valorPerfil()).isEqualTo(d("1274.88"));
        assertThat(depois.valorItem()).isEqualTo(d("2186.88"));
    }

    @Test
    void bibliotecaSemValoresPropriosUsaOsDaLinhaEscolhida() {
        ParametrosEsquadria p = ParametrosEsquadria.resolver(4, true, 2L, "Suprema 25", d("38.00"), d("3.0"), d("4.0"), null,
                null, null);
        assertThat(p.trespasseCm()).isEqualTo(d("3.0"));
        assertThat(p.descontoAlturaCm()).isEqualTo(d("4.0"));
        assertThat(p.precoMetro()).isEqualTo(d("38.00"));
    }

    @Test
    void tipologiaPropriaVale_soQuandoALinhaEAMesmaDaTipologia() {
        ParametrosEsquadria mesma = ParametrosEsquadria.resolver(2, true, 2L, "Suprema 25", d("38.00"), d("3.0"), d("4.0"), 2L,
                d("3.5"), d("4.5"));
        assertThat(mesma.trespasseCm()).isEqualTo(d("3.5"));
        assertThat(mesma.descontoAlturaCm()).isEqualTo(d("4.5"));
        assertThat(mesma.precoMetro()).isEqualTo(d("38.00"));
        ParametrosEsquadria outra = ParametrosEsquadria.resolver(2, true, 3L, "Gold 30", d("52.00"), d("3.5"), d("4.5"), 2L,
                d("9.0"), d("9.0"));
        assertThat(outra.trespasseCm()).isEqualTo(d("3.5"));
        assertThat(outra.descontoAlturaCm()).isEqualTo(d("4.5"));
        assertThat(outra.precoMetro()).isEqualTo(d("52.00"));
        assertThat(outra.linhaNome()).isEqualTo("Gold 30");
    }

    @Test
    void folhasEMeiaEsquadriaVemSempreDaTipologia() {
        ParametrosEsquadria p = ParametrosEsquadria.resolver(3, false, 2L, "X", d("1.00"), d("1.0"), d("1.0"), null, null, null);
        assertThat(p.folhas()).isEqualTo(3);
        assertThat(p.meiaEsquadria()).isFalse();
    }
}
