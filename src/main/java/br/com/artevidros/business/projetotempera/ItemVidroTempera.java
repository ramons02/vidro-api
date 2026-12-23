package br.com.artevidros.business.projetotempera;

import br.com.artevidros.business.orcamentos.TipoItemOrcamento;
import java.math.BigDecimal;

/**
 * Linha de leitura de um item de vidro do orçamento com o que o projeto precisa: material atual, parâmetros da
 * esquadria guardados no item, folgas da linha e os dados já guardados do projeto (nulos se ainda não existem).
 */
public record ItemVidroTempera(long itemId, TipoItemOrcamento tipo, long materialId, String materialNome,
        Integer espessuraMm, boolean temperado, BigDecimal larguraCm, BigDecimal alturaCm, int quantidade,
        Integer numFolhas, BigDecimal trespasseCm, BigDecimal descontoAlturaCm, String linhaNome,
        BigDecimal linhaFolgaLarguraCm, BigDecimal linhaFolgaAlturaCm, Long registroId, String lapidacao,
        Integer furosQuantidade, BigDecimal furoDiametroMm, String observacao, BigDecimal folgaGuardadaLarguraCm,
        BigDecimal folgaGuardadaAlturaCm) {

    public boolean esquadria() {
        return tipo == TipoItemOrcamento.ESQUADRIA;
    }
}
