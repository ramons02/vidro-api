package br.com.artevidros.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.artevidros.business.usuarios.IUsuarioService;
import br.com.artevidros.business.usuarios.UsuarioModel;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.mock.env.MockEnvironment;

/** Carga inicial: só o administrador padrão, com senha provisória vinda da variável. */
@ExtendWith(OutputCaptureExtension.class)
class CargaInicialAdministradoresTest {
    private final IUsuarioService usuarios = mock(IUsuarioService.class);

    private CargaInicialAdministradores com(MockEnvironment env) {
        return new CargaInicialAdministradores(env, usuarios);
    }

    @Test
    void criaOAdministradorPadraoComEmailPadrao() {
        com(new MockEnvironment().withProperty("ADMIN_INICIAL_SENHA", "Provisoria123")).run(null);
        verify(usuarios).criarAdministrador("Administrador", "admin@artevidros.com", "Provisoria123");
    }

    @Test
    void emailPodeSerConfigurado() {
        com(new MockEnvironment().withProperty("ADMIN_INICIAL_SENHA", "Provisoria123")
                .withProperty("ADMIN_INICIAL_EMAIL", "outro@exemplo.com.br")).run(null);
        verify(usuarios).criarAdministrador("Administrador", "outro@exemplo.com.br", "Provisoria123");
    }

    @Test
    void semSenhaNaoCriaERegistra(CapturedOutput saida) {
        com(new MockEnvironment()).run(null);
        com(new MockEnvironment().withProperty("ADMIN_INICIAL_SENHA", "  ")).run(null);
        verify(usuarios, never()).criarAdministrador(anyString(), anyString(), anyString());
        assertThat(saida.getAll()).contains("Administrador padrão não criado");
    }

    @Test
    void naoCriaSeOEmailJaExiste() {
        when(usuarios.buscarPorEmail("admin@artevidros.com")).thenReturn(Optional.of(new UsuarioModel()));
        com(new MockEnvironment().withProperty("ADMIN_INICIAL_SENHA", "Provisoria123")).run(null);
        verify(usuarios, never()).criarAdministrador(any(), any(), any());
    }

    @Test
    void ignoraAsVariaveisAntigasDosDoisAdministradores() {
        com(new MockEnvironment().withProperty("ADMIN_1_EMAIL", "a@exemplo.com.br").withProperty("ADMIN_1_SENHA", "x1234567")
                .withProperty("ADMIN_2_EMAIL", "b@exemplo.com.br").withProperty("ADMIN_2_SENHA", "y1234567")).run(null);
        verify(usuarios, never()).criarAdministrador(any(), any(), any());
    }

    @Test
    void senhaNuncaVaiParaOLog(CapturedOutput saida) {
        com(new MockEnvironment().withProperty("ADMIN_INICIAL_SENHA", "Provisoria123")).run(null);
        assertThat(saida.getAll()).doesNotContain("Provisoria123");
    }
}
