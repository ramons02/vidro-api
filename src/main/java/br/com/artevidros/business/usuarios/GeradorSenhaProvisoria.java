package br.com.artevidros.business.usuarios;

import java.security.SecureRandom;

/** Gera senhas provisórias de 10 caracteres, sem caracteres ambíguos (0 O 1 l I), com ao menos 1 letra e 1 número. */
public final class GeradorSenhaProvisoria {
    public static final int TAMANHO = 10;
    static final String LETRAS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    static final String NUMEROS = "23456789";
    private static final String ALFABETO = LETRAS + NUMEROS;
    private static final SecureRandom RANDOM = new SecureRandom();

    private GeradorSenhaProvisoria() {}

    public static String gerar() {
        char[] s = new char[TAMANHO];
        for (int i = 0; i < TAMANHO; i++) {
            s[i] = ALFABETO.charAt(RANDOM.nextInt(ALFABETO.length()));
        }
        // garante ao menos uma letra e um número em posições sorteadas e distintas
        int a = RANDOM.nextInt(TAMANHO);
        int b = (a + 1 + RANDOM.nextInt(TAMANHO - 1)) % TAMANHO;
        s[a] = LETRAS.charAt(RANDOM.nextInt(LETRAS.length()));
        s[b] = NUMEROS.charAt(RANDOM.nextInt(NUMEROS.length()));
        return new String(s);
    }
}
