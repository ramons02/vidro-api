package br.com.artevidros.business.auth;

import br.com.artevidros.core.controllers.response.ApiResponse;
import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Público de propósito: login e renovação; eu e sair declaram a permissão no método. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    static final String COOKIE = "av_renovacao";

    private final AuthService service;
    private final AuthProperties props;
    private final ClienteIp clienteIp;

    public AuthController(AuthService service, AuthProperties props, ClienteIp clienteIp) {
        this.service = service;
        this.props = props;
        this.clienteIp = clienteIp;
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginDTO>> login(@RequestBody LoginRequest req,
            jakarta.servlet.http.HttpServletRequest http) {
        return resposta(service.login(req, clienteIp.resolver(http)), "Login realizado.");
    }

    @PostMapping("/renovar")
    public ResponseEntity<ApiResponse<LoginDTO>> renovar(@CookieValue(name = COOKIE, required = false) String token) {
        return resposta(service.renovar(token), "Sessão renovada.");
    }

    @PostMapping("/trocar-senha")
    @PreAuthorize("hasRole('TROCA_SENHA')")
    public ResponseEntity<ApiResponse<LoginDTO>> trocarSenha(@RequestBody TrocarSenhaRequest req, Authentication auth) {
        AuthService.Resultado r = service.trocarSenha(Long.parseLong(auth.getName()), req);
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header(HttpHeaders.SET_COOKIE, cookie(r.tokenRenovacao(), r.validadeRenovacao()).toString())
                .body(new ApiResponse<>(true, "Senha alterada com sucesso.", r.login(), null));
    }

    @PostMapping("/sair")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Void>> sair(@CookieValue(name = COOKIE, required = false) String token) {
        service.sair(token);
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString())
                .body(new ApiResponse<>(true, "Sessão encerrada.", null, null));
    }

    @GetMapping("/eu")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UsuarioResumoDTO>> eu(Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok(service.eu(Long.parseLong(auth.getName()))));
    }

    private ResponseEntity<ApiResponse<LoginDTO>> resposta(AuthService.Resultado r, String mensagem) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie(r.tokenRenovacao(), r.validadeRenovacao()).toString())
                .body(new ApiResponse<>(true, mensagem, r.login(), null));
    }

    private ResponseCookie cookie(String valor, Duration validade) {
        return ResponseCookie.from(COOKIE, valor).httpOnly(true).secure(props.cookieSeguro).sameSite("Strict")
                .path("/api/auth").maxAge(validade).build();
    }
}
