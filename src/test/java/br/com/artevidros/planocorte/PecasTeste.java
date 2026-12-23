package br.com.artevidros.planocorte;

import br.com.artevidros.business.planocorte.PecaCorte;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Monta peças fictícias para os testes puros do encaixe. */
final class PecasTeste {
    static final BigDecimal BARRA = new BigDecimal("600.0");
    static final BigDecimal SERRA = new BigDecimal("0.3");

    private PecasTeste() {}

    /** Constrói peças numeradas em sequência, para o desempate pela ordem. */
    static final class Lista {
        private final List<PecaCorte> pecas = new ArrayList<>();

        Lista add(long item, String perfil, String cor, int quantidade, String medida) {
            for (int i = 0; i < quantidade; i++) {
                pecas.add(new PecaCorte(item, pecas.size(), "Peça " + perfil, perfil, PecaCorte.TipoPerfil.de(perfil), cor,
                        new BigDecimal(medida), "90° / 90°"));
            }
            return this;
        }

        Lista add(String perfil, int quantidade, String medida) {
            return add(1, perfil, "Branco", quantidade, medida);
        }

        List<PecaCorte> pecas() {
            return pecas;
        }
    }

    static Lista lista() {
        return new Lista();
    }

    static List<String> medidas(List<PecaCorte> pecas) {
        return pecas.stream().map(p -> p.medidaCm().toPlainString()).toList();
    }
}
