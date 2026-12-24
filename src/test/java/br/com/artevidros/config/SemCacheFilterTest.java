package br.com.artevidros.config;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/** FR-014: toda resposta da API sai com no-store. */
class SemCacheFilterTest {
    private final SemCacheFilter filtro = new SemCacheFilter();

    private String cabecalho(String caminho) throws Exception {
        MockHttpServletResponse res = new MockHttpServletResponse();
        FilterChain cadeia = (rq, rs) -> { };
        filtro.doFilter(new MockHttpServletRequest("GET", caminho), res, cadeia);
        return res.getHeader("Cache-Control");
    }

    @Test
    void rotasComDadoPessoalSaemSemCache() throws Exception {
        for (String c : new String[] {"/api/clientes", "/api/fornecedores/3", "/api/privacidade/situacao",
                "/api/orcamentos/1", "/api/agendamentos", "/api/contratos/2", "/api/recibos/2", "/api/financeiro/resumo",
                "/api/usuarios", "/api/resumo-fiscal/1"}) {
            assertThat(cabecalho(c)).as(c).isEqualTo("no-store");
        }
    }

    @Test
    void foraDeApiNaoMexe() throws Exception {
        assertThat(cabecalho("/outra")).isNull();
    }
}
