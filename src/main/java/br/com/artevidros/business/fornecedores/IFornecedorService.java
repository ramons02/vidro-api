package br.com.artevidros.business.fornecedores;

import br.com.artevidros.core.services.IGenericService;
import java.util.List;

public interface IFornecedorService extends IGenericService<FornecedorDTO> {

    /** Lista ordenada por nome; {@code busca} filtra por parte do nome. */
    List<FornecedorDTO> buscar(String busca, String categoria, boolean incluirInativos);

    FornecedorDTO cadastrar(FornecedorRequest req);

    FornecedorDTO atualizar(Long id, FornecedorRequest req);

    /** Remoção lógica; recusada com 409 e oferta de inativar quando o fornecedor está em uso. */
    void remover(Long id);

    /** Idempotente. */
    FornecedorDTO inativar(Long id);

    /** Recusada (422) quando já existe outro fornecedor ativo com o mesmo nome. */
    FornecedorDTO reativar(Long id);

    /** Fornecedores ativos de uma categoria, ordenados por nome (HU-16 e HU-26). */
    List<FornecedorDTO> buscarAtivosPorCategoria(CategoriaFornecedor categoria);

    /** Quantos usos o fornecedor tem (material ativo e envio de têmpera). */
    long contarUsos(long id);

    /** Garante que o fornecedor existe e está ativo para um novo vínculo; lança 422 caso contrário. */
    void exigirAtivoParaVinculo(long id);
}
