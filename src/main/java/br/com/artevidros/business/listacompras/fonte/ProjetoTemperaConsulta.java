package br.com.artevidros.business.listacompras.fonte;

import java.util.List;

/** Área em m² por material de vidro do projeto para têmpera (HU-16). */
public interface ProjetoTemperaConsulta {

    List<NecessidadeMaterial> vidros(long orcamentoId);
}
