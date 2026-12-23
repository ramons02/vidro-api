package br.com.artevidros.business.estoque;

import br.com.artevidros.business.materiais.UnidadeMaterial;
import br.com.artevidros.core.repositories.IGenericRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface IEstoqueRepository extends IGenericRepository<EstoqueItemModel> {

    /** Dados do material usados para validar a inclusão no estoque. */
    record MaterialBasico(long id, UnidadeMaterial unidade, boolean ativo) {}

    Optional<MaterialBasico> buscarMaterial(long materialId);

    boolean existePorMaterial(long materialId);

    /** Lista ordenada pelo nome; {@code termo} já vem normalizado (minúsculas, sem acento). */
    List<EstoqueItemModel> buscar(String termo, boolean somenteBaixos, boolean incluirInativos);

    long contarAtivos();

    long contarBaixosAtivos();

    void atualizarMinimo(long id, BigDecimal minimo);

    /**
     * Atualiza o saldo e grava o movimento na mesma transação, com uma única instrução condicional para a saída.
     * Vazio quando o item ativo não existe (entrada) ou o saldo não comporta a saída.
     */
    Optional<BigDecimal> registrarMovimento(long itemId, TipoMovimento tipo, BigDecimal quantidade, LocalDate data,
            String observacao, long usuarioId);

    /** Do mais recente ao mais antigo; {@code deslocamento} e {@code limite} paginam. */
    List<EstoqueMovimentoModel> listarMovimentos(long itemId, int limite, int deslocamento);
}
