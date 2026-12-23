package br.com.artevidros.config;

import br.com.artevidros.business.usuarios.IUsuarioService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Cria os administradores iniciais a partir de variáveis de ambiente (ADMIN_1_NOME, ADMIN_1_EMAIL, ADMIN_1_SENHA,
 * ADMIN_2_...), com senha provisória. Não faz nada se a variável não existir ou se o e-mail já estiver cadastrado.
 */
@Component
public class CargaInicialAdministradores implements ApplicationRunner {
    private static final Logger LOG = LoggerFactory.getLogger(CargaInicialAdministradores.class);

    private final Environment env;
    private final IUsuarioService usuarios;

    public CargaInicialAdministradores(Environment env, IUsuarioService usuarios) {
        this.env = env;
        this.usuarios = usuarios;
    }

    @Override
    public void run(ApplicationArguments args) {
        for (int i = 1; i <= 2; i++) {
            String email = env.getProperty("ADMIN_" + i + "_EMAIL");
            String senha = env.getProperty("ADMIN_" + i + "_SENHA");
            if (email == null || email.isBlank() || senha == null || senha.isBlank()) {
                continue;
            }
            if (usuarios.buscarPorEmail(email).isPresent()) {
                continue;
            }
            usuarios.criarAdministrador(env.getProperty("ADMIN_" + i + "_NOME", "Administrador " + i), email, senha);
            LOG.info("Administrador inicial {} criado", i);
        }
    }
}
