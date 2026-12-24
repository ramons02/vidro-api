package br.com.artevidros.business.planocorte;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Plano de corte como a tela o enxerga. Medidas em cm e metros trafegam como texto decimal com ponto (por exemplo
 * "520.6"), nunca como número de ponto flutuante.
 */
public record PlanoCorteDTO(Long orcamentoId, String numero, String cliente, String comprimentoBarraCm,
        String perdaSerraCm, List<LinhaUsada> linhasUsadas, String totalPerfilMetros, int totalBarras,
        List<Grupo> grupos, List<ForaDaBarra> pecasForaDaBarra, List<String> avisos, boolean podeEnviar,
        List<Envio> envios) {

    public record LinhaUsada(String linha, String trespasseCm, String descontoAlturaCm) {}

    public record Grupo(String perfil, String cor, int totalPecas, String totalMetros, List<Barra> barras) {}

    public record Barra(int numero, String usadoCm, String sobraCm, List<Peca> pecas) {}

    public record Peca(Long itemId, String peca, String medidaCm, String angulo) {}

    public record ForaDaBarra(Long itemId, String peca, String medidaCm) {}

    public record Envio(Long id, OffsetDateTime enviadoEm) {}
}
