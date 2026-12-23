package br.com.artevidros.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Impede o cache das respostas dos módulos com dados sensíveis, inclusive 401 e 403 (HU-04, HU-05, HU-06). */
@Component
public class SemCacheFilter extends OncePerRequestFilter {
    private static final List<String> PREFIXOS = List.of("/api/usuarios", "/api/clientes", "/api/materiais");

    @Override
    protected boolean shouldNotFilter(HttpServletRequest req) {
        String caminho = req.getRequestURI();
        return PREFIXOS.stream().noneMatch(caminho::startsWith);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        res.setHeader("Cache-Control", "no-store");
        chain.doFilter(req, res);
    }
}
