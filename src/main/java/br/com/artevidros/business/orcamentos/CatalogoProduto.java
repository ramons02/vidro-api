package br.com.artevidros.business.orcamentos;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Catálogo fixo de produtos, modelos e folhas do item de vidro (HU-36, research D1). Os códigos de modelo são os das
 * famílias da maquete 3D do app; o app guarda a mesma tabela.
 */
public final class CatalogoProduto {

    public record Modelo(String produto, String nome, List<Integer> folhas) {}

    public static final String COR_PADRAO = "CROMADO";

    private static final Map<String, String> CORES = Map.of("CROMADO", "ferragens cromadas", "PRETO", "ferragens pretas",
            "BRANCO", "ferragens brancas", "BRONZE", "ferragens em bronze");

    public static final Map<String, Modelo> MODELOS = modelos();

    private CatalogoProduto() {}

    private static Map<String, Modelo> modelos() {
        Map<String, Modelo> m = new LinkedHashMap<>();
        m.put("janela-correr", new Modelo("JANELA", "Janela de correr", List.of(2, 3, 4, 6)));
        m.put("janela-maximar", new Modelo("JANELA", "Janela maxim-ar", List.of(1)));
        m.put("janela-basculante", new Modelo("JANELA", "Janela basculante", List.of(1)));
        m.put("janela-pivotante", new Modelo("JANELA", "Janela pivotante", List.of(1)));
        m.put("janela-fixa", new Modelo("JANELA", "Janela fixa", List.of(1)));
        m.put("janela-abrir", new Modelo("JANELA", "Janela de abrir", List.of(1, 2)));
        m.put("porta-abrir", new Modelo("PORTA", "Porta de abrir", List.of(1)));
        m.put("porta-pivotante", new Modelo("PORTA", "Porta pivotante", List.of(1)));
        m.put("porta-correr", new Modelo("PORTA", "Porta de correr", List.of(2, 3, 4)));
        m.put("porta-camarao", new Modelo("PORTA", "Porta camarão", List.of(3, 4)));
        m.put("box-frontal", new Modelo("BOX", "Box frontal", List.of(2)));
        m.put("box-canto", new Modelo("BOX", "Box de canto", List.of(3, 4)));
        m.put("box-abrir", new Modelo("BOX", "Box de abrir", List.of(1, 2)));
        m.put("guarda-corpo", new Modelo("GUARDA_CORPO", "Guarda-corpo", List.of(2, 3, 4, 6)));
        m.put("sacada", new Modelo("SACADA", "Sacada e cortina de vidro", List.of(4, 6, 8)));
        m.put("divisoria", new Modelo("DIVISORIA", "Divisória", List.of(1, 2, 3, 4)));
        m.put("vitrine", new Modelo("VITRINE", "Vitrine", List.of(1)));
        m.put("fachada", new Modelo("FACHADA", "Fachada e pele de vidro", List.of(1)));
        m.put("vidro-liso", new Modelo("VIDRO_AVULSO", "Vidro liso", List.of(1)));
        m.put("espelho", new Modelo("ESPELHO", "Espelho", List.of(1)));
        m.put("tampo", new Modelo("TAMPO", "Tampo", List.of(1)));
        return java.util.Collections.unmodifiableMap(m);
    }

    public static boolean existeProduto(String produto) {
        return produto != null && MODELOS.values().stream().anyMatch(m -> m.produto().equals(produto));
    }

    /** O modelo, se existir e for do produto; senão nulo. */
    public static Modelo modeloDe(String produto, String modelo) {
        Modelo m = modelo == null ? null : MODELOS.get(modelo);
        return m != null && m.produto().equals(produto) ? m : null;
    }

    public static boolean existeCor(String cor) {
        return cor != null && CORES.containsKey(cor);
    }

    public static String nome(String modelo) {
        Modelo m = MODELOS.get(modelo);
        return m == null ? modelo : m.nome();
    }

    /** Texto do item na proposta: modelo, folhas (se mais de uma) e cor das ferragens. */
    public static String descricao(String modelo, int folhas, String cor) {
        return nome(modelo) + (folhas > 1 ? ", " + folhas + " folhas" : "") + ", " + CORES.getOrDefault(cor, CORES.get(COR_PADRAO));
    }
}
