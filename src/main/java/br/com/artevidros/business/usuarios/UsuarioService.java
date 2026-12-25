package br.com.artevidros.business.usuarios;

import br.com.artevidros.business.auth.ISessaoRepository;
import br.com.artevidros.core.exceptions.HttpException;
import br.com.artevidros.core.services.GenericService;
import java.util.List;
import org.springframework.http.HttpStatus;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.com.artevidros.core.exceptions.CamposInvalidosException;
import br.com.artevidros.core.exceptions.NegocioException;

@Service
public class UsuarioService extends GenericService<UsuarioModel, UsuarioListaDTO, IUsuarioRepository>
        implements IUsuarioService {

    static final String MSG_NAO_AGUARDA_TROCA = "Esta conta não está aguardando a troca de senha.";

    private final UsuarioMapper mapper;
    private final IUsuarioValidation validation;
    private final PasswordEncoder encoder;
    private final ISessaoRepository sessoes;
    private final Clock clock;
    private final br.com.artevidros.business.auth.ControleTentativasLogin tentativas;
    private final long diasValidadeProvisoria;

    public UsuarioService(IUsuarioRepository repository, UsuarioMapper mapper, IUsuarioValidation validation,
            PasswordEncoder encoder, ISessaoRepository sessoes, Clock clock,
            br.com.artevidros.business.auth.ControleTentativasLogin tentativas,
            @Value("${app.auth.senha-provisoria-dias}") long diasValidadeProvisoria) {
        super(repository, "Usuário");
        this.mapper = mapper;
        this.validation = validation;
        this.encoder = encoder;
        this.tentativas = tentativas;
        this.sessoes = sessoes;
        this.clock = clock;
        this.diasValidadeProvisoria = diasValidadeProvisoria;
    }

    @Override
    protected UsuarioListaDTO toDTO(UsuarioModel model) {
        return mapper.toDto(model);
    }

    @Override
    protected Map<String, String> mensagensDeDuplicidade() {
        return Map.of("uk_usuarios_email", "Já existe um usuário com esse e-mail.", "uk_usuarios_email_idx",
                "Já existe um usuário com esse e-mail.");
    }

    @Override
    public UsuarioModel criarAdministrador(String nome, String email, String senhaProvisoria) {
        UsuarioModel u = new UsuarioModel();
        u.setNome(nome == null ? null : nome.trim());
        u.setEmail(normalizarEmail(email));
        u.setSenhaHash(senhaProvisoria == null || senhaProvisoria.isBlank() ? null : encoder.encode(senhaProvisoria));
        u.setSenhaProvisoria(true);
        u.setSenhaProvisoriaExpiraEm(OffsetDateTime.now(clock).plusDays(diasValidadeProvisoria));
        u.setPerfil(PerfilUsuario.ADMIN);
        validation.validar(u);
        return executarComTratamentoDuplicidade(() -> repository.salvar(u));
    }

    @Override
    @Transactional
    public void trocarSenha(Long id, String senhaNova, String confirmacao) {
        UsuarioModel u = repository.buscarPorId(id).orElseThrow(() -> new NegocioException(MSG_NAO_AGUARDA_TROCA));
        if (!u.isSenhaProvisoria()) {
            throw new NegocioException(MSG_NAO_AGUARDA_TROCA);
        }
        boolean igualAAtual = senhaNova != null && !senhaNova.isEmpty() && encoder.matches(senhaNova, u.getSenhaHash());
        var erros = SenhaPolitica.validar(senhaNova, confirmacao, igualAAtual);
        if (!erros.isEmpty()) {
            throw new CamposInvalidosException(erros);
        }
        repository.definirSenha(id, encoder.encode(senhaNova), false, null);
    }

    @Override
    @Transactional
    public boolean redefinirSenha(Long id, String senhaNova, String confirmacao) {
        Optional<UsuarioModel> achado = repository.buscarPorId(id).filter(UsuarioModel::isAtivo);
        if (achado.isEmpty()) {
            return false;
        }
        var erros = SenhaPolitica.validar(senhaNova, confirmacao, false);
        if (!erros.isEmpty()) {
            throw new CamposInvalidosException(erros);
        }
        repository.definirSenha(id, encoder.encode(senhaNova), false, null);
        tentativas.limparConta(achado.get().getEmail());
        return true;
    }

    @Override
    public List<UsuarioListaDTO> listarParaGestao(Long logadoId) {
        return repository.listarParaGestao(logadoId).stream().map(m -> mapper.toDto(m, logadoId)).toList();
    }

    @Override
    public UsuarioListaDTO buscarParaGestao(Long logadoId, Long id) {
        return mapper.toDto(buscarOuNaoEncontrado(id), logadoId);
    }

    @Override
    public UsuarioListaDTO criar(Long logadoId, UsuarioCriarRequest req) {
        var erros = validation.validarNovoAdministrador(req.nome(), req.email(), req.senhaProvisoria());
        if (!erros.isEmpty()) {
            throw new CamposInvalidosException(erros.get(0).mensagem(), erros);
        }
        return mapper.toDto(criarAdministrador(req.nome(), req.email(), req.senhaProvisoria()), logadoId);
    }

    @Override
    @Transactional
    public SenhaRedefinida redefinirSenhaProvisoria(Long logadoId, Long id) {
        if (id != null && id.equals(logadoId)) {
            throw new NegocioException("Para trocar a sua própria senha, use Esqueci minha senha no login.");
        }
        UsuarioModel u = buscarOuNaoEncontrado(id);
        String senha = GeradorSenhaProvisoria.gerar();
        repository.definirSenha(id, encoder.encode(senha), true,
                OffsetDateTime.now(clock).plusDays(diasValidadeProvisoria));
        sessoes.revogarTodasDoUsuario(id, OffsetDateTime.now(clock));
        tentativas.limparConta(u.getEmail());
        return new SenhaRedefinida(u.getNome(), new SenhaProvisoriaDTO(senha));
    }

    @Override
    @Transactional
    public UsuarioListaDTO desativar(Long logadoId, Long id) {
        if (id != null && id.equals(logadoId)) {
            throw new NegocioException("Você não pode desativar a si mesmo.");
        }
        UsuarioModel u = buscarOuNaoEncontrado(id);
        repository.definirAtivo(id, false);
        sessoes.revogarTodasDoUsuario(id, OffsetDateTime.now(clock));
        u.setAtivo(false);
        return mapper.toDto(u, logadoId);
    }

    @Override
    @Transactional
    public UsuarioListaDTO reativar(Long logadoId, Long id) {
        UsuarioModel u = buscarOuNaoEncontrado(id);
        repository.definirAtivo(id, true);
        repository.zerarFalhas(id);
        tentativas.limparConta(u.getEmail());
        u.setAtivo(true);
        return mapper.toDto(u, logadoId);
    }

    @Override
    @Transactional
    public void alternarSituacao(Long logadoId, Long id) {
        if (buscarOuNaoEncontrado(id).isAtivo()) {
            desativar(logadoId, id);
        } else {
            reativar(logadoId, id);
        }
    }

    /** Usuário nunca é excluído: só desativado. */
    @Override
    public void deletar(Long id) {
        throw new NegocioException("Usuário não pode ser excluído; desative a conta.");
    }

    /** O alternar genérico não conhece o usuário logado; use {@link #alternarSituacao}. */
    @Override
    public void toggleStatus(Long id) {
        throw new NegocioException("Use desativar ou reativar o usuário.");
    }

    private UsuarioModel buscarOuNaoEncontrado(Long id) {
        return repository.buscarPorId(id).orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, "Usuário não encontrado."));
    }

    @Override
    public Optional<UsuarioModel> buscarPorEmail(String email) {
        return repository.buscarPorEmail(normalizarEmail(email));
    }

    @Override
    public Optional<UsuarioModel> buscarModel(Long id) {
        return repository.buscarPorId(id);
    }

    public static String normalizarEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
