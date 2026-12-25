package br.com.artevidros.business.auth;

import br.com.artevidros.business.usuarios.IUsuarioRepository;
import br.com.artevidros.business.usuarios.IUsuarioService;
import br.com.artevidros.business.usuarios.UsuarioModel;
import br.com.artevidros.business.usuarios.UsuarioService;
import br.com.artevidros.core.exceptions.HttpException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    static final String MSG_CREDENCIAIS = "E-mail ou senha inválidos.";
    static final String MSG_MUITAS = "Muitas tentativas. Aguarde alguns minutos e tente novamente.";
    static final String MSG_EMAIL = "Informe um e-mail válido.";
    static final String MSG_DESATIVADO = "Usuário desativado. Fale com um administrador.";
    static final String MSG_VENCIDA = "Senha provisória vencida. Peça a um administrador para redefinir a senha.";
    static final String MSG_SESSAO = "Sessão expirada. Entre novamente.";
    static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}");

    /** Resultado de login ou renovação: dados da resposta e o token de renovação para o cookie. */
    public record Resultado(LoginDTO login, String tokenRenovacao, Duration validadeRenovacao) {}

    private final IUsuarioRepository usuarios;
    private final IUsuarioService usuarioService;
    private final ISessaoRepository sessoes;
    private final JwtService jwt;
    private final PasswordEncoder encoder;
    private final AuthProperties props;
    private final Clock clock;
    private final ControleTentativasLogin controle;
    private final SecureRandom random = new SecureRandom();
    private final String hashFalso;

    public AuthService(IUsuarioRepository usuarios, IUsuarioService usuarioService, ISessaoRepository sessoes, JwtService jwt, PasswordEncoder encoder,
            AuthProperties props, Clock clock, ControleTentativasLogin controle) {
        this.usuarios = usuarios;
        this.usuarioService = usuarioService;
        this.sessoes = sessoes;
        this.jwt = jwt;
        this.encoder = encoder;
        this.props = props;
        this.clock = clock;
        this.controle = controle;
        this.hashFalso = encoder.encode("senha-falsa-para-igualar-o-tempo");
    }

    /**
     * Login com controle por origem. Respostas de credencial inválida são idênticas para e-mail existente, inexistente
     * e conta limitada (mesma mensagem, mesmo status, mesmo custo de hash); só o limite por IP responde 429 com
     * Retry-After, o que não revela nada sobre contas.
     */
    @Transactional(noRollbackFor = HttpException.class)
    public Resultado login(LoginRequest req, String ip) {
        String email = UsuarioService.normalizarEmail(req == null ? null : req.email());
        if (email == null || !EMAIL.matcher(email).matches() || email.length() > 254) {
            throw new HttpException(HttpStatus.BAD_REQUEST, MSG_EMAIL);
        }
        String senha = req.senha() == null ? "" : req.senha();
        long espera = controle.segundosBloqueioIp(ip);
        if (espera > 0) {
            controle.registrarFalhaIp(ip);
            throw new HttpException(HttpStatus.TOO_MANY_REQUESTS, MSG_MUITAS, null,
                    Map.of("Retry-After", Long.toString(espera)));
        }
        dormir(controle.atrasoMs(email));
        OffsetDateTime agora = OffsetDateTime.now(clock);
        Optional<UsuarioModel> achado = usuarios.buscarPorEmail(email);
        if (controle.contaBloqueada(email, ip)) {
            encoder.matches(senha, hashFalso);
            controle.registrarFalhaIp(ip);
            throw new HttpException(HttpStatus.UNAUTHORIZED, MSG_CREDENCIAIS);
        }
        if (achado.isEmpty()) {
            encoder.matches(senha, hashFalso);
            controle.registrarFalha(email, ip);
            throw new HttpException(HttpStatus.UNAUTHORIZED, MSG_CREDENCIAIS);
        }
        UsuarioModel u = achado.get();
        if (!encoder.matches(senha, u.getSenhaHash())) {
            controle.registrarFalha(email, ip);
            throw new HttpException(HttpStatus.UNAUTHORIZED, MSG_CREDENCIAIS);
        }
        if (!u.isAtivo()) {
            throw new HttpException(HttpStatus.FORBIDDEN, MSG_DESATIVADO);
        }
        if (u.isSenhaProvisoria() && u.getSenhaProvisoriaExpiraEm() != null
                && !u.getSenhaProvisoriaExpiraEm().isAfter(agora)) {
            throw new HttpException(HttpStatus.FORBIDDEN, MSG_VENCIDA);
        }
        controle.registrarSucesso(email, ip);
        usuarios.zerarFalhas(u.getId());
        return abrirSessao(u, req.manter());
    }

    private static void dormir(long ms) {
        if (ms <= 0) {
            return;
        }
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Troca a senha provisória, revoga todas as sessões da conta e abre uma sessão completa nova. */
    @Transactional
    public Resultado trocarSenha(long usuarioId, TrocarSenhaRequest req) {
        usuarioService.trocarSenha(usuarioId, req == null ? null : req.senhaNova(), req == null ? null : req.confirmacao());
        sessoes.revogarTodasDoUsuario(usuarioId, OffsetDateTime.now(clock));
        UsuarioModel u = usuarios.buscarPorId(usuarioId)
                .orElseThrow(() -> new HttpException(HttpStatus.UNAUTHORIZED, MSG_SESSAO));
        return abrirSessao(u, false);
    }

    @Transactional(noRollbackFor = HttpException.class)
    public Resultado renovar(String tokenRenovacao) {
        if (tokenRenovacao == null || tokenRenovacao.isBlank()) {
            throw new HttpException(HttpStatus.UNAUTHORIZED, MSG_SESSAO);
        }
        OffsetDateTime agora = OffsetDateTime.now(clock);
        SessaoModel s = sessoes.buscarPorHash(hash(tokenRenovacao))
                .orElseThrow(() -> new HttpException(HttpStatus.UNAUTHORIZED, MSG_SESSAO));
        if (s.getRevogadaEm() != null) {
            sessoes.revogarTodasDoUsuario(s.getUsuarioId(), agora);
            throw new HttpException(HttpStatus.UNAUTHORIZED, MSG_SESSAO);
        }
        if (!s.getExpiraEm().isAfter(agora)) {
            throw new HttpException(HttpStatus.UNAUTHORIZED, MSG_SESSAO);
        }
        UsuarioModel u = usuarios.buscarPorId(s.getUsuarioId())
                .orElseThrow(() -> new HttpException(HttpStatus.UNAUTHORIZED, MSG_SESSAO));
        if (!u.isAtivo()) {
            sessoes.revogarTodasDoUsuario(u.getId(), agora);
            throw new HttpException(HttpStatus.FORBIDDEN, MSG_DESATIVADO);
        }
        sessoes.revogar(s.getId(), agora);
        return abrirSessao(u, s.isManterConectado());
    }

    @Transactional
    public void sair(String tokenRenovacao) {
        if (tokenRenovacao == null || tokenRenovacao.isBlank()) {
            return;
        }
        sessoes.buscarPorHash(hash(tokenRenovacao)).ifPresent(s -> sessoes.revogar(s.getId(), OffsetDateTime.now(clock)));
    }

    public UsuarioResumoDTO eu(long usuarioId) {
        UsuarioModel u = usuarios.buscarPorId(usuarioId)
                .orElseThrow(() -> new HttpException(HttpStatus.UNAUTHORIZED, MSG_SESSAO));
        return resumo(u);
    }

    private Resultado abrirSessao(UsuarioModel u, boolean manter) {
        Duration validade = manter ? Duration.ofDays(props.renovacaoMantemDias) : Duration.ofHours(props.renovacaoHoras);
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        SessaoModel s = new SessaoModel();
        s.setUsuarioId(u.getId());
        s.setTokenHash(hash(token));
        s.setManterConectado(manter);
        s.setExpiraEm(OffsetDateTime.now(clock).plus(validade));
        sessoes.salvar(s);
        JwtService.Token acesso = jwt.emitir(u.getId(), u.getPerfil().name(), u.isSenhaProvisoria());
        LoginDTO dto = new LoginDTO(acesso.valor(), OffsetDateTime.ofInstant(acesso.expiraEm(), clock.getZone()),
                u.isSenhaProvisoria(), resumo(u));
        return new Resultado(dto, token, validade);
    }

    private static UsuarioResumoDTO resumo(UsuarioModel u) {
        return new UsuarioResumoDTO(u.getId(), u.getNome(), u.getEmail(), u.getPerfil().name());
    }

    static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
