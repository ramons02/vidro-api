package br.com.artevidros.business.usuarios;

import br.com.artevidros.core.services.GenericService;
import java.util.Map;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UsuarioService extends GenericService<UsuarioModel, UsuarioDTO, IUsuarioRepository>
        implements IUsuarioService {

    private final UsuarioMapper mapper;
    private final IUsuarioValidation validation;
    private final PasswordEncoder encoder;

    public UsuarioService(IUsuarioRepository repository, UsuarioMapper mapper, IUsuarioValidation validation,
            PasswordEncoder encoder) {
        super(repository, "Usuário");
        this.mapper = mapper;
        this.validation = validation;
        this.encoder = encoder;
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
        u.setPerfil(PerfilUsuario.ADMIN);
        validation.validar(u);
        return executarComTratamentoDuplicidade(() -> repository.salvar(u));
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
