package br.com.artevidros.clientes;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.clientes.NormalizacaoCliente;
import org.junit.jupiter.api.Test;

/** HU-05 (T004): normalização de nome, busca, telefone e e-mail. Os mesmos casos valem no app. */
class NormalizacaoClienteTest {

    @Test
    void nomeTiraEspacosDasPontasEUnificaOsInternos() {
        assertThat(NormalizacaoCliente.nome("  João   Batista  ")).isEqualTo("João Batista");
        assertThat(NormalizacaoCliente.nome("   ")).isEmpty();
    }

    @Test
    void textoVazioViraNulo() {
        assertThat(NormalizacaoCliente.textoOpcional("   ")).isNull();
        assertThat(NormalizacaoCliente.textoOpcional(null)).isNull();
        assertThat(NormalizacaoCliente.textoOpcional("  Rua Exemplo, 100 ")).isEqualTo("Rua Exemplo, 100");
    }

    @Test
    void buscaIgnoraAcentoCaixaEEspacos() {
        assertThat(NormalizacaoCliente.paraBusca("  João Batista ")).isEqualTo("joao batista");
        assertThat(NormalizacaoCliente.paraBusca("ÇÃO é")).isEqualTo("cao e");
        assertThat(NormalizacaoCliente.paraBusca("joao")).isEqualTo(NormalizacaoCliente.paraBusca("JOÃO"));
    }

    @Test
    void telefoneGuardaSoDigitosEVazioViraNulo() {
        assertThat(NormalizacaoCliente.telefone("(31) 98822-1010")).isEqualTo("31988221010");
        assertThat(NormalizacaoCliente.telefone("31 3322 1010")).isEqualTo("3133221010");
        assertThat(NormalizacaoCliente.telefone("")).isNull();
        assertThat(NormalizacaoCliente.telefone(null)).isNull();
    }

    @Test
    void emailFicaEmMinusculasSemEspacos() {
        assertThat(NormalizacaoCliente.email("  Maria@Exemplo.COM.br ")).isEqualTo("maria@exemplo.com.br");
        assertThat(NormalizacaoCliente.email(" ")).isNull();
    }

    @Test
    void termoDeBuscaSoComNumerosPesquisaTelefone() {
        assertThat(NormalizacaoCliente.digitosDaBusca("(31) 9882")).isEqualTo("319882");
        assertThat(NormalizacaoCliente.digitosDaBusca("joao 2")).isNull();
        assertThat(NormalizacaoCliente.digitosDaBusca("")).isNull();
    }
}
