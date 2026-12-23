package br.com.artevidros.business.orcamentos.esquadria;

import br.com.artevidros.business.orcamentos.OrcamentoRequest;
import br.com.artevidros.business.orcamentos.calculo.ResultadoEsquadria;
import java.math.BigDecimal;
import java.util.Optional;

public interface IEsquadriaService {

    /** Esquadria calculada: o snapshot (com a lista de corte) e o resultado do cálculo. */
    record Calculada(ItemEsquadriaModel snapshot, ResultadoEsquadria resultado) {}

    /**
     * Resolve os parâmetros por linha e tipologia, calcula e monta o snapshot. Recusa (422) tipologia que não seja de
     * alumínio ativa, linha ou cor inativa e vão menor que o desconto.
     */
    Calculada calcular(OrcamentoRequest.EsquadriaRequest req, BigDecimal larguraCm, BigDecimal alturaCm, int quantidade,
            BigDecimal precoM2Vidro);

    void gravar(long itemId, ItemEsquadriaModel snapshot);

    void descartar(long itemId);

    Optional<ItemEsquadriaModel> carregar(long itemId);
}
