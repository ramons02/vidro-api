package br.com.artevidros.business.auth;

import br.com.artevidros.business.usuarios.IUsuarioRepository;
import br.com.artevidros.business.usuarios.UsuarioModel;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Autentica pelo token de acesso e consulta o usuário a cada requisição: desativado ou com a situação de senha
 * diferente da do token perde o acesso na hora. Token de senha provisória recebe só a autoridade de troca de senha.
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {
    private final JwtService jwt;
    private final IUsuarioRepository usuarios;

    public JwtAuthFilter(JwtService jwt, IUsuarioRepository usuarios) {
        this.jwt = jwt;
        this.usuarios = usuarios;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String cabecalho = req.getHeader("Authorization");
        if (cabecalho != null && cabecalho.startsWith("Bearer ")) {
            jwt.validar(cabecalho.substring(7)).ifPresent(dados -> autenticar(dados));
        }
        chain.doFilter(req, res);
    }

    private void autenticar(JwtService.Dados dados) {
        Optional<UsuarioModel> achado = usuarios.buscarPorId(dados.usuarioId());
        if (achado.isEmpty() || !achado.get().isAtivo()) {
            return;
        }
        boolean restrita = JwtService.ESCOPO_TROCA_SENHA.equals(dados.escopo());
        if (restrita != achado.get().isSenhaProvisoria()) {
            return;
        }
        String papel = restrita ? "ROLE_TROCA_SENHA" : "ROLE_" + achado.get().getPerfil().name();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                String.valueOf(achado.get().getId()), null, List.of(new SimpleGrantedAuthority(papel))));
    }
}
