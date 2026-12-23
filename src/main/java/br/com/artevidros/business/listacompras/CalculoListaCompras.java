package br.com.artevidros.business.listacompras;

import br.com.artevidros.business.listacompras.dto.GrupoFornecedorDTO;
import br.com.artevidros.business.listacompras.dto.LinhaListaComprasDTO;
import br.com.artevidros.business.listacompras.dto.ListaComprasDTO;
import br.com.artevidros.business.listacompras.fonte.NecessidadeMaterial;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Cálculo da lista de compras (HU-26). Classe pura, só com BigDecimal: soma as necessidades por material, abate o
 * estoque, arredonda e monta subtotais e totais. Vidro em m² é arredondado para cima com 2 casas; subtotal e totais
 * usam 2 casas com meio para cima.
 */
public final class CalculoListaCompras {
    public static final String SEM_FORNECEDOR = "Sem fornecedor";
    public static final String AVISO_ESTOQUE = "Estoque não é reservado entre orçamentos.";
    private static final String M2 = "m²";

    private CalculoListaCompras() {}

    /** Material do cadastro com preço e fornecedor atuais; {@code unidade} já no rótulo de exibição. */
    public record MaterialCompra(long id, String nome, String unidade, BigDecimal preco, Long fornecedorId,
            String fornecedorNome) {}

    /** Rótulo de exibição da unidade gravada no cadastro (BARRA, M2, UN, KIT). */
    public static String rotuloUnidade(String codigo) {
        return "M2".equals(codigo) ? M2 : codigo.toLowerCase(Locale.ROOT);
    }

    private static final class Acumulado {
        final Long materialId;
        final String nome;
        final String unidade;
        final MaterialCompra material;
        BigDecimal soma = BigDecimal.ZERO;

        Acumulado(Long materialId, String nome, String unidade, MaterialCompra material) {
            this.materialId = materialId;
            this.nome = nome;
            this.unidade = unidade;
            this.material = material;
        }
    }

    public static ListaComprasDTO calcular(Long orcamentoId, String numero, boolean abaterEstoque,
            Collection<NecessidadeMaterial> necessidades, Map<Long, MaterialCompra> materiais,
            Map<Long, BigDecimal> estoque) {
        Map<String, Acumulado> somas = new LinkedHashMap<>();
        for (NecessidadeMaterial n : necessidades) {
            MaterialCompra m = n.materialId() == null ? null : materiais.get(n.materialId());
            String chave = m != null ? "m" + m.id() : "n" + n.nome().trim().toLowerCase(Locale.ROOT) + "|" + n.unidade();
            Acumulado a = somas.computeIfAbsent(chave, k -> m != null ? new Acumulado(m.id(), m.nome(), m.unidade(), m)
                    : new Acumulado(null, n.nome(), n.unidade(), null));
            a.soma = a.soma.add(n.quantidade());
        }

        Collator ordem = Collator.getInstance(Locale.of("pt", "BR"));
        Map<Long, List<LinhaListaComprasDTO>> porFornecedor = new LinkedHashMap<>();
        Map<Long, String> nomes = new LinkedHashMap<>();
        List<LinhaListaComprasDTO> semFornecedor = new ArrayList<>();
        for (Acumulado a : somas.values()) {
            LinhaListaComprasDTO linha = linha(a, abaterEstoque, estoque);
            if (a.material == null || a.material.fornecedorId() == null) {
                semFornecedor.add(linha);
            } else {
                porFornecedor.computeIfAbsent(a.material.fornecedorId(), k -> new ArrayList<>()).add(linha);
                nomes.put(a.material.fornecedorId(), a.material.fornecedorNome());
            }
        }

        Comparator<LinhaListaComprasDTO> porNome = (x, y) -> ordem.compare(x.nome(), y.nome());
        List<GrupoFornecedorDTO> grupos = new ArrayList<>();
        porFornecedor.entrySet().stream().sorted((x, y) -> ordem.compare(nomes.get(x.getKey()), nomes.get(y.getKey())))
                .forEach(e -> grupos.add(grupo(e.getKey(), nomes.get(e.getKey()), e.getValue(), porNome)));
        if (!semFornecedor.isEmpty()) {
            grupos.add(grupo(null, SEM_FORNECEDOR, semFornecedor, porNome));
        }

        BigDecimal totalGeral = grupos.stream().map(GrupoFornecedorDTO::total).reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        List<String> avisos = new ArrayList<>();
        if (!semFornecedor.isEmpty()) {
            avisos.add(semFornecedor.size() == 1 ? "1 material sem fornecedor."
                    : semFornecedor.size() + " materiais sem fornecedor.");
        }
        if (abaterEstoque) {
            avisos.add(AVISO_ESTOQUE);
        }
        return new ListaComprasDTO(orcamentoId, numero, abaterEstoque, List.copyOf(grupos), totalGeral,
                List.copyOf(avisos));
    }

    private static GrupoFornecedorDTO grupo(Long id, String nome, List<LinhaListaComprasDTO> linhas,
            Comparator<LinhaListaComprasDTO> porNome) {
        List<LinhaListaComprasDTO> ordenadas = linhas.stream().sorted(porNome).toList();
        BigDecimal total = ordenadas.stream().map(LinhaListaComprasDTO::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        return new GrupoFornecedorDTO(id, nome, ordenadas, total);
    }

    private static LinhaListaComprasDTO linha(Acumulado a, boolean abater, Map<Long, BigDecimal> estoque) {
        boolean area = M2.equals(a.unidade);
        BigDecimal necessario = area ? a.soma.setScale(2, RoundingMode.CEILING) : a.soma;
        BigDecimal emEstoque = BigDecimal.ZERO;
        if (abater && a.materialId != null) {
            emEstoque = estoque.getOrDefault(a.materialId, BigDecimal.ZERO);
        }
        BigDecimal aComprar = necessario.subtract(emEstoque);
        if (aComprar.signum() < 0) {
            aComprar = BigDecimal.ZERO;
        } else if (area) {
            aComprar = aComprar.setScale(2, RoundingMode.CEILING);
        }
        BigDecimal preco = a.material == null ? BigDecimal.ZERO : a.material.preco();
        BigDecimal subtotal = aComprar.multiply(preco).setScale(2, RoundingMode.HALF_UP);
        return new LinhaListaComprasDTO(a.materialId, a.nome, a.unidade, enxuto(necessario), enxuto(emEstoque),
                enxuto(aComprar), preco.setScale(2, RoundingMode.HALF_UP), subtotal, a.material != null);
    }

    /** Sem zeros à direita e sem expoente, para o JSON trazer 5 e não 5.000. */
    private static BigDecimal enxuto(BigDecimal v) {
        if (v.signum() == 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal r = v.stripTrailingZeros();
        return r.scale() < 0 ? r.setScale(0) : r;
    }
}
