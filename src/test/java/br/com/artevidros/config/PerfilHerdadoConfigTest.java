package br.com.artevidros.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.context.SecurityContextHolder;

class PerfilHerdadoConfigTest {

    static class Base {
        public String herdada() {
            return "ok";
        }

        public String sobrescrita() {
            return "base";
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    static class SoAdmin extends Base {
        @Override
        @PreAuthorize("hasRole('GESTOR')")
        public String sobrescrita() {
            return "ok";
        }
    }

    @EnableMethodSecurity
    static class Seguranca {}

    private AnnotationConfigApplicationContext contexto;
    private SoAdmin controller;

    @BeforeEach
    void iniciar() {
        contexto = new AnnotationConfigApplicationContext(Seguranca.class, PerfilHerdadoConfig.class, SoAdmin.class);
        controller = contexto.getBean(SoAdmin.class);
    }

    @AfterEach
    void encerrar() {
        SecurityContextHolder.clearContext();
        contexto.close();
    }

    private void logarComo(String perfil) {
        SecurityContextHolder.getContext()
                .setAuthentication(new TestingAuthenticationToken("ana", null, "ROLE_" + perfil));
    }

    @Test
    void rotaHerdadaSegueOPerfilDoController() {
        logarComo("ADMIN");
        assertThat(controller.herdada()).isEqualTo("ok");
        logarComo("GESTOR");
        assertThatThrownBy(controller::herdada).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void anotacaoDoMetodoValeSobreADaClasse() {
        logarComo("GESTOR");
        assertThat(controller.sobrescrita()).isEqualTo("ok");
        logarComo("ADMIN");
        assertThatThrownBy(controller::sobrescrita).isInstanceOf(AccessDeniedException.class);
    }
}
