package br.com.artevidros.business.listacompras.fonte;

import java.util.List;

/** Barras de 6 m por perfil do plano de corte (HU-17); vazio quando o orçamento não tem esquadria. */
public interface PlanoCorteConsulta {

    List<NecessidadeMaterial> barras(long orcamentoId);
}
