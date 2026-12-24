package br.com.artevidros.business.listacompras.fonte;

import java.util.List;

/** Ferragens e acessórios com a quantidade informada nos itens do orçamento; vazio quando o orçamento não os tem. */
public interface ItensMaterialConsulta {

    List<NecessidadeMaterial> ferragensEAcessorios(long orcamentoId);
}
