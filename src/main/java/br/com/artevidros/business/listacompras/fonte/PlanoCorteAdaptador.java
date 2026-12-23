package br.com.artevidros.business.listacompras.fonte;

import br.com.artevidros.business.listacompras.CalculoListaCompras.MaterialCompra;
import br.com.artevidros.business.listacompras.IListaComprasRepository;
import br.com.artevidros.business.listacompras.fonte.NecessidadeMaterial.Origem;
import br.com.artevidros.business.planocorte.IPlanoCorteService;
import br.com.artevidros.business.planocorte.PecaCorteAdaptador;
import br.com.artevidros.business.planocorte.PlanoCorteDTO;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * Barras de 6 m por perfil do plano de corte (HU-17). O plano identifica o perfil pelo nome; o material do cadastro é
 * o de categoria perfil de mesmo nome ou, se houver um só que o contenha, esse. Sem correspondência, a necessidade
 * segue sem material (a lista mostra "Material não cadastrado").
 */
@Component
public class PlanoCorteAdaptador implements PlanoCorteConsulta {
    private final IPlanoCorteService plano;
    private final PecaCorteAdaptador pecas;
    private final IListaComprasRepository repository;

    public PlanoCorteAdaptador(IPlanoCorteService plano, PecaCorteAdaptador pecas, IListaComprasRepository repository) {
        this.plano = plano;
        this.pecas = pecas;
        this.repository = repository;
    }

    @Override
    public List<NecessidadeMaterial> barras(long orcamentoId) {
        if (pecas.linhas(orcamentoId).isEmpty()) {
            return List.of();
        }
        List<MaterialCompra> perfis = repository.perfisAtivos();
        List<NecessidadeMaterial> lista = new ArrayList<>();
        for (PlanoCorteDTO.Grupo g : plano.plano(orcamentoId).grupos()) {
            Long materialId = materialDoPerfil(g.perfil(), perfis);
            lista.add(new NecessidadeMaterial(materialId, g.perfil(), "barra", BigDecimal.valueOf(g.barras().size()),
                    Origem.PERFIL));
        }
        return lista;
    }

    static Long materialDoPerfil(String perfil, List<MaterialCompra> materiais) {
        String alvo = normalizar(perfil);
        List<MaterialCompra> iguais = materiais.stream().filter(m -> normalizar(m.nome()).equals(alvo)).toList();
        if (!iguais.isEmpty()) {
            return iguais.get(0).id();
        }
        List<MaterialCompra> contem = materiais.stream().filter(m -> normalizar(m.nome()).contains(alvo)).toList();
        return contem.size() == 1 ? contem.get(0).id() : null;
    }

    private static String normalizar(String texto) {
        String semAcento = Normalizer.normalize(texto == null ? "" : texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return semAcento.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}
