package br.com.artevidros.contratos;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.contratos.ContratoRenderizador;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** HU-27 (T008): substituição dos campos do modelo por função pura. FR-011, FR-014, SC-004. */
class ContratoRenderizadorTest {

    private static Map<String, String> todos() {
        Map<String, String> m = new HashMap<>();
        for (String c : ContratoRenderizador.CAMPOS) {
            m.put(c, "<" + c + ">");
        }
        return m;
    }

    @Test
    void listaFechadaTemOsOnzeCampos() {
        assertThat(ContratoRenderizador.CAMPOS).containsExactly("contratada", "contratante", "objeto", "valor",
                "entrada", "restante", "entrada_percentual", "prazo_dias_uteis", "garantia_meses",
                "numero_orcamento", "data");
    }

    @Test
    void substituiCadaCampoEMantemOResto() {
        String r = ContratoRenderizador.renderizar("A {{contratada}} e {{contratante}}: {{valor}} em {{prazo_dias_uteis}} dias.",
                todos());
        assertThat(r).isEqualTo("A <contratada> e <contratante>: <valor> em <prazo_dias_uteis> dias.");
    }

    @Test
    void campoRepetidoEEspacosInternosSaoAceitos() {
        String r = ContratoRenderizador.renderizar("{{ valor }} e {{valor}}", todos());
        assertThat(r).isEqualTo("<valor> e <valor>");
    }

    @Test
    void valorComChavesDuplasNaoDeixaMarcadorNoTexto() {
        Map<String, String> m = todos();
        m.put("contratante", "Fulano {{xyz}}");
        String r = ContratoRenderizador.renderizar("Contratante: {{contratante}}", m);
        assertThat(r).doesNotContain("{{");
    }

    @Test
    void reconheceCamposDesconhecidosEMarcadorMalFormado() {
        assertThat(ContratoRenderizador.camposDesconhecidos("{{valor}} {{xyz}} {{ abc }}")).containsExactly("xyz", "abc");
        assertThat(ContratoRenderizador.camposDesconhecidos("{{valor}} e {{entrada")).isNotEmpty();
        assertThat(ContratoRenderizador.camposDesconhecidos("{{valor}} {{data}}")).isEmpty();
    }

    @Test
    void formataMoedaEDataNoPadraoBrasileiro() {
        assertThat(ContratoRenderizador.moeda(new java.math.BigDecimal("4600"))).isEqualTo("R$ 4.600,00");
        assertThat(ContratoRenderizador.data(java.time.LocalDate.of(2026, 12, 3))).isEqualTo("03/12/2026");
    }
}
