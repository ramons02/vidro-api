package br.com.artevidros.business.planocorte;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Encaixe das peças em barras (HU-17): first-fit decrescente por perfil e cor, com perda de serra entre peças
 * consecutivas da mesma barra. Função pura: não usa banco nem Spring. Todo cálculo em {@link BigDecimal}.
 */
public final class EncaixeBarrasService {
    private static final int CASAS = 1;

    private EncaixeBarrasService() {}

    public record Barra(int numero, List<PecaCorte> pecas, BigDecimal usadoCm, BigDecimal sobraCm) {}

    public record GrupoEncaixe(String perfil, String cor, List<PecaCorte> pecas, List<Barra> barras) {}

    public record Resultado(List<GrupoEncaixe> grupos, List<PecaCorte> foraDaBarra) {}

    /** Barra em montagem. */
    private static final class Aberta {
        private final List<PecaCorte> pecas = new ArrayList<>();
        private BigDecimal soma = BigDecimal.ZERO;
    }

    /**
     * Agrupa por perfil e cor (na ordem da primeira peça de cada grupo) e encaixa cada grupo.
     *
     * @param barraCm comprimento da barra, em cm
     * @param serraCm perda de serra entre duas peças consecutivas, em cm
     */
    public static Resultado encaixar(List<PecaCorte> pecas, BigDecimal barraCm, BigDecimal serraCm) {
        Map<String, List<PecaCorte>> porGrupo = new LinkedHashMap<>();
        pecas.stream().sorted(Comparator.comparingInt(PecaCorte::ordem))
                .forEach(p -> porGrupo.computeIfAbsent(p.perfil() + "\u0000" + p.cor(), k -> new ArrayList<>()).add(p));
        List<GrupoEncaixe> grupos = new ArrayList<>();
        List<PecaCorte> fora = new ArrayList<>();
        for (List<PecaCorte> doGrupo : porGrupo.values()) {
            PecaCorte primeira = doGrupo.get(0);
            List<PecaCorte> cabem = new ArrayList<>();
            for (PecaCorte p : doGrupo) {
                if (p.medidaCm().compareTo(barraCm) > 0) {
                    fora.add(p);
                } else {
                    cabem.add(p);
                }
            }
            grupos.add(new GrupoEncaixe(primeira.perfil(), primeira.cor(), List.copyOf(doGrupo),
                    barras(cabem, barraCm, serraCm)));
        }
        return new Resultado(List.copyOf(grupos), List.copyOf(fora));
    }

    private static List<Barra> barras(List<PecaCorte> pecas, BigDecimal barraCm, BigDecimal serraCm) {
        List<PecaCorte> ordenadas = pecas.stream()
                .sorted(Comparator.comparing(PecaCorte::medidaCm).reversed().thenComparingInt(PecaCorte::ordem)).toList();
        List<Aberta> abertas = new ArrayList<>();
        for (PecaCorte p : ordenadas) {
            Aberta destino = null;
            for (Aberta b : abertas) {
                if (usoCom(b, p, serraCm).compareTo(barraCm) <= 0) {
                    destino = b;
                    break;
                }
            }
            if (destino == null) {
                destino = new Aberta();
                abertas.add(destino);
            }
            destino.soma = destino.soma.add(p.medidaCm());
            destino.pecas.add(p);
        }
        List<Barra> barras = new ArrayList<>();
        for (int i = 0; i < abertas.size(); i++) {
            Aberta b = abertas.get(i);
            BigDecimal uso = uso(b.soma, b.pecas.size(), serraCm);
            barras.add(new Barra(i + 1, List.copyOf(b.pecas), uso.setScale(CASAS, RoundingMode.HALF_UP),
                    barraCm.subtract(uso).setScale(CASAS, RoundingMode.HALF_UP)));
        }
        return List.copyOf(barras);
    }

    /** Uso da barra se a peça entrar nela: soma das medidas mais a serra vezes (peças menos um). */
    private static BigDecimal usoCom(Aberta b, PecaCorte p, BigDecimal serraCm) {
        return uso(b.soma.add(p.medidaCm()), b.pecas.size() + 1, serraCm);
    }

    private static BigDecimal uso(BigDecimal soma, int quantidade, BigDecimal serraCm) {
        return soma.add(serraCm.multiply(BigDecimal.valueOf(quantidade > 0 ? quantidade - 1L : 0L)));
    }
}
