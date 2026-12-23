package br.com.artevidros.business.auth;

import br.com.artevidros.business.usuarios.IUsuarioRepository;
import br.com.artevidros.business.usuarios.UsuarioModel;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Processa o pedido de recuperação depois de a resposta ter sido devolvida, para que o tempo de resposta não revele se
 * a conta existe: consulta a conta, aplica o limite, grava o pedido e envia o e-mail. Nada é registrado em log além da
 * classe da falha (nunca e-mail, link ou token).
 */
@Component
public class RecuperacaoSenhaPedido {
    private static final Logger LOG = LoggerFactory.getLogger(RecuperacaoSenhaPedido.class);
    static final int LIMITE_POR_HORA = 3;
    static final long VALIDADE_MINUTOS = 30;

    private final IUsuarioRepository usuarios;
    private final IRecuperacaoSenhaRepository pedidos;
    private final EnviadorEmail enviador;
    private final Clock clock;
    private final String urlPublica;
    private final SecureRandom random = new SecureRandom();

    public RecuperacaoSenhaPedido(IUsuarioRepository usuarios, IRecuperacaoSenhaRepository pedidos,
            EnviadorEmail enviador, Clock clock, @Value("${app.url-publica}") String urlPublica) {
        this.usuarios = usuarios;
        this.pedidos = pedidos;
        this.enviador = enviador;
        this.clock = clock;
        this.urlPublica = urlPublica;
    }

    @Async
    @Transactional
    public void processar(String emailNormalizado) {
        try {
            UsuarioModel u = usuarios.buscarPorEmail(emailNormalizado).filter(UsuarioModel::isAtivo).orElse(null);
            if (u == null || pedidos.contarNaUltimaHora(u.getId()) >= LIMITE_POR_HORA) {
                return;
            }
            byte[] bytes = new byte[32];
            random.nextBytes(bytes);
            String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            pedidos.invalidarPendentes(u.getId());
            RecuperacaoSenhaModel p = new RecuperacaoSenhaModel();
            p.setUsuarioId(u.getId());
            p.setTokenHash(AuthService.hash(token));
            p.setExpiraEm(OffsetDateTime.now(clock).plusMinutes(VALIDADE_MINUTOS));
            pedidos.salvar(p);
            enviador.enviar(TextoEmailRecuperacao.montar(u.getEmail(), u.getNome(), urlPublica, token));
        } catch (Exception e) {
            LOG.error("Falha ao processar pedido de recuperação de senha ({})", e.getClass().getSimpleName());
        }
    }
}
