package br.com.artevidros.business.fornecedores;

import br.com.artevidros.core.repositories.IGenericRepository;
import java.util.List;

public interface IFornecedorRepository extends IGenericRepository<FornecedorModel> {

    /** Lista ordenada pelo nome; {@code termo} (parte do nome) e {@code categoria} são opcionais. */
    List<FornecedorModel> buscar(String termo, CategoriaFornecedor categoria, boolean incluirInativos);

    /** Existe fornecedor ativo com o mesmo nome (sem diferenciar caixa nem espaços nas pontas), exceto {@code ignorarId}. */
    boolean existeNomeAtivo(String nome, Long ignorarId);

    void definirAtivo(Long id, boolean ativo);

    /** Material ativo vinculado mais envios de têmpera registrados. */
    long contarUsos(long id);

    /** Documentos já emitidos ao fornecedor (envios de têmpera): a correção do cadastro não os altera (HU-32, FR-019). */
    int contarDocumentosEmitidos(long id);
}
