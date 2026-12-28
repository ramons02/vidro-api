package br.com.artevidros.vidracaria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import br.com.artevidros.business.contratos.EmpresaProperties;
import br.com.artevidros.business.vidracaria.DadosVidracariaDTO;
import br.com.artevidros.business.vidracaria.DadosVidracariaService;
import br.com.artevidros.business.vidracaria.EmpresaPdfService;
import br.com.artevidros.core.pdf.EmpresaPdf;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Cabeçalho dos PDFs: dados da tela Vidraçaria, com a configuração da empresa como reserva. */
class EmpresaPdfServiceTest {
    private final DadosVidracariaService vidracaria = mock(DadosVidracariaService.class);
    private final EmpresaProperties props = new EmpresaProperties("Arte Vidros", "CNPJ 99.999.999/0001-99");
    private final EmpresaPdfService servico = new EmpresaPdfService(vidracaria, props, "https://app.exemplo.com.br/");

    private static DadosVidracariaDTO dados(String nome, String cnpj, String telefone, String email) {
        return new DadosVidracariaDTO(nome, cnpj, null, null, null, null, null, null, telefone, email, null, null);
    }

    @Test
    void semCadastroUsaAConfiguracao() {
        when(vidracaria.buscar()).thenReturn(Optional.empty());
        EmpresaPdf e = servico.empresa();
        assertThat(e.nome()).isEqualTo("Arte Vidros");
        assertThat(e.linhaContato()).isEqualTo("CNPJ 99.999.999/0001-99");
    }

    @Test
    void comCadastroUsaOsDadosFormatados() {
        when(vidracaria.buscar()).thenReturn(Optional.of(dados("Vidraçaria Exemplo", "11222333000181", "3133334444",
                "contato@exemplo.com.br")));
        EmpresaPdf e = servico.empresa();
        assertThat(e.nome()).isEqualTo("Vidraçaria Exemplo");
        assertThat(e.linhaContato()).isEqualTo("CNPJ 11.222.333/0001-81 | (31) 3333-4444 | contato@exemplo.com.br");
    }

    @Test
    void campoAusenteNoCadastroCaiNaConfiguracaoOuESomeDoCabecalho() {
        when(vidracaria.buscar()).thenReturn(Optional.of(dados("Vidraçaria Exemplo", " ", null, null)));
        EmpresaPdf e = servico.empresa();
        assertThat(e.linhaContato()).isEqualTo("CNPJ 99.999.999/0001-99").doesNotContain("null");
    }

    @Test
    void falhaAoLerOCadastroNaoQuebraODocumento() {
        when(vidracaria.buscar()).thenThrow(new IllegalStateException("falha"));
        assertThat(servico.empresa().nome()).isEqualTo("Arte Vidros");
    }
}
