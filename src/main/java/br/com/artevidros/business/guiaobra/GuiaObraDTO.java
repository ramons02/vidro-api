package br.com.artevidros.business.guiaobra;

import java.time.OffsetDateTime;
import java.util.List;

/** Guia do instalador e do cliente como a tela a enxerga (HU-18). */
public record GuiaObraDTO(Long orcamentoId, String numero, String cliente, String tipoGuia, List<Lista> listas,
        boolean podeAssinar, Entrega entrega) {

    public record Lista(ListaGuia lista, String titulo, int concluidas, int total, List<Etapa> etapas) {}

    public record Etapa(Long id, int ordem, String descricao, boolean concluida, OffsetDateTime concluidaEm) {}

    public record Entrega(OffsetDateTime assinadoEm, String usuario) {}

    /** Resposta de marcar etapa: a etapa, os contadores da sua lista e se já dá para assinar. */
    public record EtapaAtualizada(Etapa etapa, ListaGuia lista, int concluidas, int total, boolean podeAssinar) {}
}
