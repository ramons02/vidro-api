package br.com.artevidros.business.planocorte;

import java.math.BigDecimal;

/**
 * Peça unitária da lista de corte, pronta para o encaixe. {@code ordem} é a posição global (item e peça) usada no
 * desempate para o plano ser sempre o mesmo.
 */
public record PecaCorte(long itemId, int ordem, String peca, String perfil, TipoPerfil tipoPerfil, String cor,
        BigDecimal medidaCm, String angulo) {

    public enum TipoPerfil {
        MARCO, TRAVESSA, MONTANTE, OUTRO;

        /** Deriva o tipo do início do nome do perfil (por exemplo "Marco Suprema 25"). */
        public static TipoPerfil de(String perfil) {
            String p = perfil == null ? "" : perfil.trim().toLowerCase();
            if (p.startsWith("marco")) {
                return MARCO;
            }
            if (p.startsWith("travessa")) {
                return TRAVESSA;
            }
            if (p.startsWith("montante")) {
                return MONTANTE;
            }
            return OUTRO;
        }
    }
}
