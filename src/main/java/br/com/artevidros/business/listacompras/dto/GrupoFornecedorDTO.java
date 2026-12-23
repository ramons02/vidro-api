package br.com.artevidros.business.listacompras.dto;

import java.math.BigDecimal;
import java.util.List;

/** Linhas de um fornecedor (ou do grupo "Sem fornecedor", de {@code fornecedorId} nulo) e o total do grupo. */
public record GrupoFornecedorDTO(Long fornecedorId, String fornecedorNome, List<LinhaListaComprasDTO> itens,
        BigDecimal total) {}
