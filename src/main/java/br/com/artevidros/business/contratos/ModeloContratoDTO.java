package br.com.artevidros.business.contratos;

import java.math.BigDecimal;
import java.util.List;

public record ModeloContratoDTO(Long id, int versao, String titulo, String texto, BigDecimal entradaPercentual,
        int prazoDiasUteis, int garantiaMeses, boolean exemplo, List<String> camposPermitidos) {

    static ModeloContratoDTO de(ModeloContratoModel m) {
        return new ModeloContratoDTO(m.getId(), m.getVersao(), m.getTitulo(), m.getTexto(), m.getEntradaPercentual(),
                m.getPrazoDiasUteis(), m.getGarantiaMeses(), m.isExemplo(), ContratoRenderizador.CAMPOS);
    }
}
