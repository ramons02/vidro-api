package br.com.artevidros.business.projetotempera;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface IProjetoTemperaRepository {

    /** Itens ativos do orçamento (vidro e esquadria) com material, esquadria, linha e dados do projeto, por posição. */
    List<ItemVidroTempera> itensDoOrcamento(long orcamentoId);

    /** Cria o registro padrão (Reta, sem furos) do item, se ainda não existir. */
    void criarRegistroSeFaltar(long itemId);

    /** Guarda as folgas só se o item ainda não as tiver (primeira abertura em que a linha as informa). */
    void guardarFolgasSeFaltar(long itemId, BigDecimal larguraCm, BigDecimal alturaCm);

    /** Guarda as folgas mesmo que já existam (ação "Atualizar folgas da linha"). */
    void substituirFolgas(long itemId, BigDecimal larguraCm, BigDecimal alturaCm);

    /** Grava lapidação, furos, diâmetro e observação do item, criando o registro se preciso. */
    void salvarDados(long itemId, Lapidacao lapidacao, int furos, BigDecimal diametroMm, String observacao);

    /** Fornecedor de cada material, quando o cadastro de fornecedores já existe; vazio caso contrário. */
    Map<Long, FornecedorTempera> fornecedoresDosMateriais(Collection<Long> materialIds);

    /** Fornecedores pelos identificadores, quando o cadastro de fornecedores já existe. */
    Map<Long, FornecedorTempera> fornecedores(Collection<Long> ids);
}
