package br.com.artevidros.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Impede o cache de toda resposta da API, inclusive 401 e 403 (HU-04, HU-05, HU-06; LGPD, HU-32). A API só devolve dado
 * de negócio ou pessoal, então a regra vale para o prefixo inteiro.
 */
@Component
public class SemCacheFilter extends OncePerRequestFilter {
    private static final String PREFIXO = "/api/";

    @Override
    protected boolean shouldNotFilter(HttpServletRequest req) {
        String caminho = req.getRequestURI();
        return !caminho.startsWith(PREFIXO);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        res.setHeader("Cache-Control", "no-store");
        chain.doFilter(req, res);
    }
}
