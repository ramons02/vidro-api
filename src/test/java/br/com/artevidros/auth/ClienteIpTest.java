package br.com.artevidros.auth;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.auth.ClienteIp;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class ClienteIpTest {
    private final ClienteIp ip = new ClienteIp("127.0.0.0/8,10.0.0.0/8,172.16.0.0/12,fc00::/7");

    private String de(String par, String xff) {
        MockHttpServletRequest r = new MockHttpServletRequest();
        r.setRemoteAddr(par);
        if (xff != null) {
            r.addHeader("X-Forwarded-For", xff);
        }
        return ip.resolver(r);
    }

    @Test
    void cabecalhoDeQuemNaoEProxyConhecidoEIgnorado() {
        assertThat(de("203.0.113.5", "1.2.3.4")).isEqualTo("203.0.113.5");
    }

    @Test
    void proxyConhecidoValeEOValorInventadoNaEsquerdaNaoEscolhido() {
        assertThat(de("172.18.0.5", "198.51.100.7")).isEqualTo("198.51.100.7");
        assertThat(de("172.18.0.5", "9.9.9.9, 198.51.100.7")).isEqualTo("198.51.100.7");
        assertThat(de("172.18.0.5", "9.9.9.9, 198.51.100.7, 10.1.1.1")).isEqualTo("198.51.100.7");
    }

    @Test
    void lixoNoCabecalhoCaiNoParDaConexao() {
        assertThat(de("172.18.0.5", "nao-e-ip.example.com")).isEqualTo("172.18.0.5");
        assertThat(de("172.18.0.5", null)).isEqualTo("172.18.0.5");
    }
}
