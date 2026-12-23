package br.com.artevidros.business.auth;

import br.com.artevidros.business.usuarios.IUsuarioService;
import br.com.artevidros.business.usuarios.UsuarioService;
import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.exceptions.CamposInvalidosException;
import br.com.artevidros.core.exceptions.HttpException;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecuperacaoSenhaService {
    static final String MSG_EMAIL = "Informe um e-mail válido.";
    static final String MSG_LINK = "Este link não é mais válido. Peça um novo link.";

    private final RecuperacaoSenhaPedido pedido;
    private final IRecuperacaoSenhaRepository pedidos;
    private final ISessaoRepository sessoes;
    private final IUsuarioService usuarios;
    private final Clock clock;

    public RecuperacaoSenhaService(RecuperacaoSenhaPedido pedido, IRecuperacaoSenhaRepository pedidos,
            ISessaoRepository sessoes, IUsuarioService usuarios, Clock clock) {
        this.pedido = pedido;
        this.pedidos = pedidos;
        this.sessoes = sessoes;
        this.usuarios = usuarios;
        this.clock = clock;
    }

    /** Valida só o formato e entrega o resto ao processamento assíncrono; a resposta nunca depende da conta. */
    public void solicitar(String email) {
        String normalizado = UsuarioService.normalizarEmail(email);
        if (normalizado == null || normalizado.length() > 254 || !AuthService.EMAIL.matcher(normalizado).matches()) {
            throw new CamposInvalidosException(MSG_EMAIL, List.of(new ErroCampo("email", MSG_EMAIL)));
        }
        pedido.processar(normalizado);
    }

    public void validarLink(String token) {
        buscarValido(token);
    }

    @Transactional
    public void redefinir(String token, String senhaNova, String confirmacao) {
        RecuperacaoSenhaModel p = buscarValido(token);
        if (!usuarios.redefinirSenha(p.getUsuarioId(), senhaNova, confirmacao)) {
            throw linkInvalido();
        }
        OffsetDateTime agora = OffsetDateTime.now(clock);
        pedidos.marcarUsado(p.getId(), agora);
        pedidos.invalidarPendentes(p.getUsuarioId());
        sessoes.revogarTodasDoUsuario(p.getUsuarioId(), agora);
    }

    private RecuperacaoSenhaModel buscarValido(String token) {
        if (token == null || token.isBlank() || token.length() > 200) {
            throw linkInvalido();
        }
        return pedidos.buscarValidoPorHash(AuthService.hash(token.trim()), OffsetDateTime.now(clock))
                .orElseThrow(RecuperacaoSenhaService::linkInvalido);
    }

    private static HttpException linkInvalido() {
        return new HttpException(HttpStatus.GONE, MSG_LINK);
    }
}
