package br.com.artevidros.business.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Parâmetros de sessão e bloqueio (decisões da HU-01, ajustáveis por configuração). */
@Component
public class AuthProperties {
    final String segredo;
    final long acessoMinutos;
    final long renovacaoHoras;
    final long renovacaoMantemDias;
    final int maxTentativas;
    final long bloqueioMinutos;
    final boolean cookieSeguro;

    public AuthProperties(@Value("${app.jwt.secret:}") String segredo,
            @Value("${app.jwt.acesso-minutos}") long acessoMinutos,
            @Value("${app.auth.renovacao-horas}") long renovacaoHoras,
            @Value("${app.auth.renovacao-manter-dias}") long renovacaoMantemDias,
            @Value("${app.auth.max-tentativas}") int maxTentativas,
            @Value("${app.auth.bloqueio-minutos}") long bloqueioMinutos,
            @Value("${app.auth.cookie-seguro}") boolean cookieSeguro) {
        if (segredo == null || segredo.length() < 32) {
            throw new IllegalStateException("Defina JWT_SECRET com pelo menos 32 caracteres.");
        }
        this.segredo = segredo;
        this.acessoMinutos = acessoMinutos;
        this.renovacaoHoras = renovacaoHoras;
        this.renovacaoMantemDias = renovacaoMantemDias;
        this.maxTentativas = maxTentativas;
        this.bloqueioMinutos = bloqueioMinutos;
        this.cookieSeguro = cookieSeguro;
    }
}
