package br.com.artevidros.config;

import br.com.artevidros.business.usuarios.IUsuarioService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Cria o administrador padrão a partir de variáveis de ambiente: ADMIN_INICIAL_SENHA (obrigatória, senha provisória) e
 * ADMIN_INICIAL_EMAIL (padrão admin@artevidros.com). Sem a senha, ou se o e-mail já estiver cadastrado, não cria nada.
 * Os donos criam os seus logins pela tela de usuários e devem desativar este login em seguida, pois o e-mail é previsível.
 */
@Component
public class CargaInicialAdministradores implements ApplicationRunner {
    static final String EMAIL_PADRAO = "admin@artevidros.com";
    static final String NOME_PADRAO = "Administrador";
    private static final Logger LOG = LoggerFactory.getLogger(CargaInicialAdministradores.class);

    private final Environment env;
    private final IUsuarioService usuarios;

    public CargaInicialAdministradores(Environment env, IUsuarioService usuarios) {
        this.env = env;
        this.usuarios = usuarios;
    }

    @Override
    public void run(ApplicationArguments args) {
        String senha = env.getProperty("ADMIN_INICIAL_SENHA");
        if (senha == null || senha.isBlank()) {
            LOG.info("Administrador padrão não criado: ADMIN_INICIAL_SENHA não definida");
            return;
        }
        String email = env.getProperty("ADMIN_INICIAL_EMAIL");
        if (email == null || email.isBlank()) {
            email = EMAIL_PADRAO;
        }
        if (usuarios.buscarPorEmail(email).isPresent()) {
            return;
        }
        usuarios.criarAdministrador(NOME_PADRAO, email, senha);
        LOG.info("Administrador padrão criado");
    }
}
