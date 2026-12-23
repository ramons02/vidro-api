package br.com.artevidros.business.auth;

public record LoginRequest(String email, String senha, Boolean manterConectado) {

    public boolean manter() {
        return Boolean.TRUE.equals(manterConectado);
    }
}
