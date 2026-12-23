package br.com.artevidros.business.orcamentos.esquadria;

import br.com.artevidros.business.orcamentos.OrcamentoRequest;
import br.com.artevidros.core.dtos.ErroCampo;
import java.util.List;

/** Validação do bloco {@code esquadria} do item (erros de formato viram 400). */
public final class EsquadriaValidation {
    public static final String MSG_BLOCO = "Informe a tipologia, a linha e a cor.";

    private EsquadriaValidation() {}

    public static void validar(OrcamentoRequest.ItemRequest item, String base, List<ErroCampo> erros) {
        OrcamentoRequest.EsquadriaRequest e = item.esquadria();
        if (e == null || e.tipologiaId() == null || e.linhaId() == null || e.corId() == null) {
            erros.add(new ErroCampo(base + "esquadria", MSG_BLOCO));
        }
    }
}
