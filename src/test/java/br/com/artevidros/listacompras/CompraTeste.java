package br.com.artevidros.listacompras;

import br.com.artevidros.business.listacompras.CalculoListaCompras.MaterialCompra;
import br.com.artevidros.business.listacompras.dto.GrupoFornecedorDTO;
import br.com.artevidros.business.listacompras.dto.LinhaListaComprasDTO;
import br.com.artevidros.business.listacompras.dto.ListaComprasDTO;
import br.com.artevidros.business.listacompras.fonte.NecessidadeMaterial;
import br.com.artevidros.business.listacompras.fonte.NecessidadeMaterial.Origem;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Apoio dos testes unitários do cálculo da lista de compras (HU-26). Dados fictícios. */
final class CompraTeste {
    static final long ALUMINIO = 3L;
    static final long FERRAGENS = 5L;

    final Map<Long, MaterialCompra> materiais = new HashMap<>();
    final Map<Long, BigDecimal> estoque = new HashMap<>();

    CompraTeste() {
        materiais.put(21L, new MaterialCompra(21, "Perfil marco Suprema 25 (6 m)", "barra", bd("180.00"), ALUMINIO,
                "Fornecedor Exemplo de Alumínio"));
        materiais.put(22L, new MaterialCompra(22, "Perfil travessa Suprema 25 (6 m)", "barra", bd("150.00"), ALUMINIO,
                "Fornecedor Exemplo de Alumínio"));
        materiais.put(31L, new MaterialCompra(31, "Temperado incolor 8mm", "m²", bd("380.00"), 4L, "Vidraçaria Exemplo"));
        materiais.put(41L, new MaterialCompra(41, "Roldana dupla", "un", bd("12.50"), FERRAGENS, "Ferragens Exemplo"));
        materiais.put(51L, new MaterialCompra(51, "Silicone neutro", "un", bd("22.00"), null, null));
    }

    static BigDecimal bd(String v) {
        return new BigDecimal(v);
    }

    static NecessidadeMaterial perfil(long id, String nome, String qtd) {
        return new NecessidadeMaterial(id, nome, "barra", bd(qtd), Origem.PERFIL);
    }

    static NecessidadeMaterial vidro(long id, String qtd) {
        return new NecessidadeMaterial(id, "Temperado incolor 8mm", "m²", bd(qtd), Origem.VIDRO);
    }

    static NecessidadeMaterial ferragem(long id, String qtd) {
        return new NecessidadeMaterial(id, "Roldana dupla", "un", bd(qtd), Origem.FERRAGEM);
    }

    ListaComprasDTO calcular(boolean abater, NecessidadeMaterial... necessidades) {
        return br.com.artevidros.business.listacompras.CalculoListaCompras.calcular(144L, "0144", abater,
                List.of(necessidades), materiais, estoque);
    }

    static GrupoFornecedorDTO grupo(ListaComprasDTO l, String nome) {
        return l.grupos().stream().filter(g -> g.fornecedorNome().equals(nome)).findFirst().orElseThrow();
    }

    static LinhaListaComprasDTO linha(ListaComprasDTO l, String nome) {
        return l.grupos().stream().flatMap(g -> g.itens().stream()).filter(i -> i.nome().equals(nome)).findFirst()
                .orElseThrow();
    }
}
