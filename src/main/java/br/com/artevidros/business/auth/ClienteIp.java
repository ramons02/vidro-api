package br.com.artevidros.business.auth;

import jakarta.servlet.http.HttpServletRequest;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Descobre o IP do cliente. O cabeçalho {@code X-Forwarded-For} só vale quando o par da conexão é um proxy conhecido
 * (lista configurável, por padrão só faixas privadas e loopback, onde fica o Caddy da VPS). Lê a lista da direita para a
 * esquerda e fica com o primeiro endereço que não é proxy conhecido, assim valores inventados pelo cliente, que ficam à
 * esquerda, nunca são escolhidos. O IP só é usado em memória para o controle de tentativas de login (nunca gravado nem
 * registrado em log).
 */
@Component
public class ClienteIp {
    private static final Pattern LITERAL = Pattern.compile("[0-9a-fA-F:.]{2,45}");
    private final List<Faixa> proxies = new ArrayList<>();

    public ClienteIp(@Value("${app.auth.proxies-confiaveis:127.0.0.0/8,::1/128,10.0.0.0/8,172.16.0.0/12,192.168.0.0/16,fc00::/7}") String proxies) {
        for (String f : proxies.split(",")) {
            if (!f.isBlank()) {
                this.proxies.add(Faixa.de(f.trim()));
            }
        }
    }

    public String resolver(HttpServletRequest req) {
        String par = req.getRemoteAddr();
        InetAddress enderecoPar = literal(par);
        if (enderecoPar == null || !confiavel(enderecoPar)) {
            return par == null ? "desconhecido" : par;
        }
        String cabecalho = req.getHeader("X-Forwarded-For");
        if (cabecalho != null && !cabecalho.isBlank() && cabecalho.length() <= 1000) {
            String[] partes = cabecalho.split(",");
            for (int i = partes.length - 1; i >= 0; i--) {
                InetAddress a = literal(partes[i].trim());
                if (a == null) {
                    break;
                }
                if (!confiavel(a)) {
                    return a.getHostAddress();
                }
            }
        }
        return enderecoPar.getHostAddress();
    }

    private boolean confiavel(InetAddress a) {
        return proxies.stream().anyMatch(f -> f.contem(a));
    }

    /** Só aceita endereço numérico: nunca consulta DNS com texto vindo do cliente. */
    static InetAddress literal(String texto) {
        if (texto == null || !LITERAL.matcher(texto).matches() || (texto.indexOf('.') < 0 && texto.indexOf(':') < 0)) {
            return null;
        }
        try {
            return InetAddress.getByName(texto);
        } catch (UnknownHostException e) {
            return null;
        }
    }

    private record Faixa(byte[] base, int bits) {
        static Faixa de(String texto) {
            String[] p = texto.split("/");
            InetAddress a = literal(p[0]);
            if (a == null) {
                throw new IllegalStateException("Faixa de proxy inválida em app.auth.proxies-confiaveis.");
            }
            byte[] b = a.getAddress();
            int bits = p.length > 1 ? Integer.parseInt(p[1]) : b.length * 8;
            return new Faixa(b, bits);
        }

        boolean contem(InetAddress a) {
            byte[] x = a.getAddress();
            if (x.length != base.length) {
                return false;
            }
            for (int i = 0; i < bits; i++) {
                int mascara = 0x80 >> (i % 8);
                if ((x[i / 8] & mascara) != (base[i / 8] & mascara)) {
                    return false;
                }
            }
            return true;
        }
    }
}
