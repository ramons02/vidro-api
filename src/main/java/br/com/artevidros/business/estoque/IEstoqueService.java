package br.com.artevidros.business.estoque;

import br.com.artevidros.core.services.IGenericService;
import java.util.List;

public interface IEstoqueService extends IGenericService<EstoqueItemDTO> {

    /** Lista ordenada por nome; {@code busca} filtra por parte do nome. */
    List<EstoqueItemDTO> buscar(String busca, boolean somenteBaixos, boolean incluirInativos);

    ResumoEstoqueDTO resumo();

    /** Material ativo, uma única vez por material; quantidade inicial zero. */
    EstoqueItemDTO adicionar(EstoqueItemRequest req);

    /** Só o mínimo; a quantidade muda apenas por movimento. */
    EstoqueItemDTO alterarMinimo(Long id, EstoqueItemRequest req);

    /** Entrada ou saída; devolve o item já atualizado. */
    EstoqueItemDTO registrarMovimento(Long itemId, MovimentoRequest req, Long usuarioId);

    /** Do mais recente ao mais antigo; {@code pagina} começa em 1. */
    List<MovimentoDTO> historico(Long itemId, int pagina, int tamanho);
}
