package br.com.artevidros.config;

import java.lang.reflect.Method;
import org.aopalliance.intercept.MethodInvocation;
import org.springframework.aop.Advisor;
import org.springframework.aop.support.StaticMethodMatcherPointcut;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Role;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.expression.Expression;
import org.springframework.security.access.expression.ExpressionUtils;
import org.springframework.security.access.expression.method.DefaultMethodSecurityExpressionHandler;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.method.AuthorizationManagerBeforeMethodInterceptor;
import org.springframework.util.ClassUtils;

/**
 * Faz o {@code @PreAuthorize} do controller valer também para as rotas herdadas do GenericController.
 * Sozinho, o Spring Security só olha a classe que declara o método, e elas ficariam abertas a qualquer perfil.
 */
@Configuration(proxyBeanMethods = false)
public class PerfilHerdadoConfig {

    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    static Advisor perfilDasRotasHerdadas() {
        DefaultMethodSecurityExpressionHandler expressoes = new DefaultMethodSecurityExpressionHandler();
        AuthorizationManager<MethodInvocation> perfilDaClasse = (usuario, chamada) -> {
            Class<?> controller = ClassUtils.getUserClass(chamada.getThis());
            String regra = AnnotatedElementUtils.findMergedAnnotation(controller, PreAuthorize.class).value();
            Expression expressao = expressoes.getExpressionParser().parseExpression(regra);
            return new AuthorizationDecision(ExpressionUtils.evaluateAsBoolean(
                    expressao, expressoes.createEvaluationContext(usuario, chamada)));
        };
        return new AuthorizationManagerBeforeMethodInterceptor(new MetodoHerdado(), perfilDaClasse);
    }

    private static class MetodoHerdado extends StaticMethodMatcherPointcut {
        @Override
        public boolean matches(Method metodo, Class<?> alvo) {
            Class<?> controller = ClassUtils.getUserClass(alvo);
            Class<?> origem = ClassUtils.getMostSpecificMethod(metodo, controller).getDeclaringClass();
            return origem != controller
                    && origem != Object.class
                    && AnnotatedElementUtils.hasAnnotation(controller, PreAuthorize.class)
                    && !AnnotatedElementUtils.hasAnnotation(metodo, PreAuthorize.class)
                    && !AnnotatedElementUtils.hasAnnotation(origem, PreAuthorize.class);
        }
    }
}
