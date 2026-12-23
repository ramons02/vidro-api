package br.com.artevidros.business.projetotempera;

/** Canal pelo qual o projeto foi entregue à beneficiadora. */
public enum CanalEnvio {
    PDF,
    WHATSAPP;

    /** Lê o nome exato do valor; nulo se for vazio ou desconhecido. */
    public static CanalEnvio ler(String texto) {
        if (texto == null) {
            return null;
        }
        for (CanalEnvio c : values()) {
            if (c.name().equals(texto.trim())) {
                return c;
            }
        }
        return null;
    }
}
