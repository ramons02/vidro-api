package br.com.artevidros.config;

import br.com.artevidros.core.controllers.response.ApiResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

/**
 * Limite de tamanho do corpo das requisições, por tipo de rota, antes da autenticação (vale também para quem não está
 * logado). Recusa com 413 quando o Content-Length já passa do limite e, sem ele (corpo em pedaços), corta a leitura no
 * limite. A resposta é sempre a mesma e nunca repete o corpo recebido.
 *
 * <ul>
 * <li>Rotas de autenticação e públicas: {@code app.limite-corpo.publico-bytes} (16 KB).</li>
 * <li>Envio da foto do ambiente 3D (multipart; a foto tem até 2 MB): {@code app.limite-corpo.foto-bytes} (3 MB).</li>
 * <li>Demais rotas: {@code app.limite-corpo.padrao-bytes} (1 MB).</li>
 * </ul>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class LimiteCorpoFilter extends OncePerRequestFilter {
    public static final String MENSAGEM = "Requisição grande demais.";
    private static final Pattern FOTO = Pattern.compile("^/api/orcamentos/[^/]+/projeto-3d/foto$");

    /** Lançada ao ler além do limite; o tratador de erros a transforma em 413. */
    public static class CorpoGrandeException extends IOException {
        public CorpoGrandeException() {
            super("Corpo acima do limite");
        }
    }

    private final ObjectMapper json;
    private final long padrao;
    private final long publico;
    private final long foto;

    public LimiteCorpoFilter(ObjectMapper json, @Value("${app.limite-corpo.padrao-bytes:1048576}") long padrao,
            @Value("${app.limite-corpo.publico-bytes:16384}") long publico,
            @Value("${app.limite-corpo.foto-bytes:3145728}") long foto) {
        this.json = json;
        this.padrao = padrao;
        this.publico = publico;
        this.foto = foto;
    }

    public long limiteDe(String caminho) {
        if (caminho.startsWith("/api/auth/") || caminho.startsWith("/api/publico/")) {
            return publico;
        }
        if (FOTO.matcher(caminho).matches()) {
            return foto;
        }
        return padrao;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        long limite = limiteDe(req.getRequestURI());
        if (req.getContentLengthLong() > limite) {
            res.setStatus(413);
            res.setContentType(MediaType.APPLICATION_JSON_VALUE);
            res.setCharacterEncoding("UTF-8");
            res.setHeader("Connection", "close");
            res.getWriter().write(json.writeValueAsString(ApiResponse.erro(MENSAGEM)));
            return;
        }
        chain.doFilter(new Limitada(req, limite), res);
    }

    private static final class Limitada extends HttpServletRequestWrapper {
        private final long limite;
        private ServletInputStream fluxo;

        Limitada(HttpServletRequest req, long limite) {
            super(req);
            this.limite = limite;
        }

        @Override
        public ServletInputStream getInputStream() throws IOException {
            if (fluxo == null) {
                fluxo = new Contado(super.getInputStream(), limite);
            }
            return fluxo;
        }

        @Override
        public BufferedReader getReader() throws IOException {
            String enc = getCharacterEncoding();
            Charset cs = enc == null ? StandardCharsets.UTF_8 : Charset.forName(enc);
            return new BufferedReader(new InputStreamReader(getInputStream(), cs));
        }
    }

    private static final class Contado extends ServletInputStream {
        private final ServletInputStream origem;
        private final long limite;
        private long lidos;

        Contado(ServletInputStream origem, long limite) {
            this.origem = origem;
            this.limite = limite;
        }

        private void contar(long n) throws IOException {
            if (n > 0) {
                lidos += n;
                if (lidos > limite) {
                    throw new CorpoGrandeException();
                }
            }
        }

        @Override
        public int read() throws IOException {
            int b = origem.read();
            if (b >= 0) {
                contar(1);
            }
            return b;
        }

        @Override
        public int read(byte[] buf, int off, int len) throws IOException {
            int n = origem.read(buf, off, len);
            contar(n);
            return n;
        }

        @Override
        public boolean isFinished() {
            return origem.isFinished();
        }

        @Override
        public boolean isReady() {
            return origem.isReady();
        }

        @Override
        public void setReadListener(ReadListener l) {
            origem.setReadListener(l);
        }
    }
}
