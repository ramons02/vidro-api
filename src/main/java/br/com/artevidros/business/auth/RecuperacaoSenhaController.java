package br.com.artevidros.business.auth;

import br.com.artevidros.core.controllers.response.ApiResponse;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Público de propósito: as três rotas da recuperação de senha (pedir, validar o link, redefinir). */
@RestController
@RequestMapping("/api/auth")
public class RecuperacaoSenhaController {
    private final RecuperacaoSenhaService service;

    public RecuperacaoSenhaController(RecuperacaoSenhaService service) {
        this.service = service;
    }

    @PostMapping("/recuperar-senha")
    public ResponseEntity<ApiResponse<Void>> recuperar(@RequestBody RecuperarSenhaRequest req) {
        service.solicitar(req.email());
        return resposta("Se o e-mail estiver cadastrado, você receberá o link em instantes.", null);
    }

    @PostMapping("/redefinir-senha/validar")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> validar(@RequestBody TokenRequest req) {
        service.validarLink(req.token());
        return resposta("Link válido.", Map.of("valido", true));
    }

    @PostMapping("/redefinir-senha")
    public ResponseEntity<ApiResponse<Void>> redefinir(@RequestBody RedefinirSenhaRequest req) {
        service.redefinir(req.token(), req.senhaNova(), req.confirmacao());
        return resposta("Senha alterada com sucesso. Entre com a nova senha.", null);
    }

    private static <T> ResponseEntity<ApiResponse<T>> resposta(String mensagem, T dados) {
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(new ApiResponse<>(true, mensagem, dados, null));
    }
}
