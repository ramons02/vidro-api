package br.com.artevidros.contratos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-27 (T009): validação do modelo de contrato. FR-003 e FR-011. */
class ModeloValidacaoTest extends DocumentosTesteBase {

    private String mensagem(MvcResult r) throws Exception {
        return corpo(r).get("mensagem").asString();
    }

    @Test
    void campoDesconhecidoERecusado() throws Exception {
        MvcResult r = salvarModeloBruto("Valor {{valor}} e {{xyz}}");
        assertThat(status(r)).isEqualTo(400);
        assertThat(mensagem(r)).isEqualTo("Campo desconhecido: {{xyz}}.");
    }

    @Test
    void textoVazioOuLongoDemaisERecusado() throws Exception {
        for (String texto : new String[] {"", "   ", "a".repeat(20001)}) {
            MvcResult r = salvarModeloBruto(texto);
            assertThat(status(r)).isEqualTo(400);
            assertThat(mensagem(r)).isEqualTo("O texto do modelo deve ter de 1 a 20000 caracteres.");
        }
        assertThat(status(salvarModeloBruto("a".repeat(20000)))).isEqualTo(200);
    }

    @Test
    void faixasDeEntradaPrazoEGarantia() throws Exception {
        MvcResult entrada = salvarModeloBruto("T", "Texto", "100.5", "15", "12");
        assertThat(status(entrada)).isEqualTo(400);
        assertThat(mensagem(entrada)).isEqualTo("A entrada deve ficar entre 0 e 100.");
        assertThat(status(salvarModeloBruto("T", "Texto", "-1", "15", "12"))).isEqualTo(400);
        MvcResult prazo = salvarModeloBruto("T", "Texto", "50", "366", "12");
        assertThat(status(prazo)).isEqualTo(400);
        assertThat(mensagem(prazo)).isEqualTo("O prazo deve ficar entre 1 e 365 dias úteis.");
        assertThat(status(salvarModeloBruto("T", "Texto", "50", "0", "12"))).isEqualTo(400);
        MvcResult garantia = salvarModeloBruto("T", "Texto", "50", "15", "121");
        assertThat(status(garantia)).isEqualTo(400);
        assertThat(mensagem(garantia)).isEqualTo("A garantia deve ficar entre 0 e 120 meses.");
        assertThat(status(salvarModeloBruto("T", "Texto", "0", "1", "0"))).isEqualTo(200);
        assertThat(status(salvarModeloBruto("T", "Texto", "100", "365", "120"))).isEqualTo(200);
    }

    @Test
    void tituloObrigatorio() throws Exception {
        MvcResult r = salvarModeloBruto("", "Texto", "50", "15", "12");
        assertThat(status(r)).isEqualTo(400);
        assertThat(mensagem(r)).isEqualTo("O título do modelo deve ter de 1 a 120 caracteres.");
    }

    @Test
    void modeloRecusadoNaoCriaVersao() throws Exception {
        salvarModeloBruto("{{xyz}}");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM modelos_contrato", Integer.class)).isEqualTo(1);
    }
}
