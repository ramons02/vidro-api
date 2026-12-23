package br.com.artevidros.business.listacompras;

import br.com.artevidros.business.listacompras.CalculoListaCompras.MaterialCompra;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Consultas de apoio da lista de compras: materiais com preço e fornecedor atuais. Só leitura. */
public interface IListaComprasRepository {

    /** Materiais pelos identificadores, com o fornecedor vinculado (se houver). */
    Map<Long, MaterialCompra> materiais(Collection<Long> ids);

    /** Materiais ativos da categoria perfil, para ligar o perfil do plano de corte ao cadastro. */
    List<MaterialCompra> perfisAtivos();
}
