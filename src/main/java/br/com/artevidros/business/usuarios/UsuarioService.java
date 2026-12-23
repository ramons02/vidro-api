package br.com.artevidros.business.usuarios;

import br.com.artevidros.core.services.GenericService;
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
public class UsuarioService extends GenericService<UsuarioModel, UsuarioDTO, IUsuarioRepository>
        implements IUsuarioService {

    static final String MSG_NAO_AGUARDA_TROCA = "Esta conta não está aguardando a troca de senha.";

    private final UsuarioMapper mapper;
    private final IUsuarioValidation validation;
    private final PasswordEncoder encoder;
    private final Clock clock;
    private final long diasValidadeProvisoria;

    public UsuarioService(IUsuarioRepository repository, UsuarioMapper mapper, IUsuarioValidation validation,
            PasswordEncoder encoder, Clock clock,
            @Value("${app.auth.senha-provisoria-dias}") long diasValidadeProvisoria) {
        super(repository, "Usuário");
        this.mapper = mapper;
        this.validation = validation;
        this.encoder = encoder;
        this.clock = clock;
        this.diasValidadeProvisoria = diasValidadeProvisoria;
    }

    @Override
    protected UsuarioDTO toDTO(UsuarioModel model) {
        return mapper.toDto(model);
    }

    @Override
    protected Map<String, String> mensagensDeDuplicidade() {
        return Map.of("uk_usuarios_email", "Já existe um usuário com este e-mail.");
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
        return true;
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
