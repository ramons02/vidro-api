package br.com.artevidros.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.ClassUtils;
import org.springframework.web.bind.annotation.RestController;

/** Falha quando um controller não declara {@code @PreAuthorize} na classe. */
class ControllersProtegidosTest {
    /** Nome simples dos controllers públicos de propósito, como o de login. */
    private static final Set<String> PUBLICOS = Set.of("AuthController", "RecuperacaoSenhaController", "PropostaPublicaController",
            "Projeto3dPublicoController");

    @Test
    void faturamentoExigeAdministrador() {
        PreAuthorize p = br.com.artevidros.business.faturamento.FaturamentoController.class.getAnnotation(PreAuthorize.class);
        assertThat(p).isNotNull();
        assertThat(p.value()).isEqualTo("hasRole('ADMIN')");
    }

    @Test
    void todoControllerDeclaraOPerfil() {
        var busca = new ClassPathScanningCandidateComponentProvider(false);
        busca.addIncludeFilter(new AnnotationTypeFilter(RestController.class));

        List<String> esquecidos = busca.findCandidateComponents("br.com.artevidros").stream()
                .map(c -> ClassUtils.resolveClassName(c.getBeanClassName(), null))
                .filter(c -> !AnnotatedElementUtils.hasAnnotation(c, PreAuthorize.class))
                .map(Class::getSimpleName)
                .filter(nome -> !PUBLICOS.contains(nome))
                .toList();

        assertThat(esquecidos).as("controllers sem @PreAuthorize").isEmpty();
    }

    /** HU-29: a rota do resumo fiscal (dado pessoal) exige o perfil de Administrador e não é pública. */
    @Test
    void resumoFiscalExigeAdministrador() {
        PreAuthorize regra = br.com.artevidros.business.resumofiscal.ResumoFiscalController.class
                .getAnnotation(PreAuthorize.class);
        assertThat(regra).isNotNull();
        assertThat(regra.value()).isEqualTo("hasRole('ADMIN')");
        assertThat(PUBLICOS).doesNotContain("ResumoFiscalController");
    }

    /** HU-32: as rotas de privacidade e direitos do titular exigem Administrador e não são públicas. */
    @Test
    void privacidadeExigeAdministrador() {
        PreAuthorize regra = br.com.artevidros.business.privacidade.PrivacidadeController.class
                .getAnnotation(PreAuthorize.class);
        assertThat(regra).isNotNull();
        assertThat(regra.value()).isEqualTo("hasRole('ADMIN')");
        assertThat(PUBLICOS).doesNotContain("PrivacidadeController");
    }
}
