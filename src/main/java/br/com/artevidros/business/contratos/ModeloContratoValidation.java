package br.com.artevidros.business.contratos;

import java.util.List;
import org.springframework.stereotype.Component;

/** Regras do modelo de contrato (FR-003 e FR-011). */
@Component
public class ModeloContratoValidation implements IModeloContratoValidation {
    static final String MSG_TEXTO = "O texto do modelo deve ter de 1 a 20000 caracteres.";
    static final String MSG_TITULO = "O título do modelo deve ter de 1 a 120 caracteres.";

    @Override
    public void validar(ModeloContratoRequest req) {
        if (req == null) {
            throw ParametrosContrato.invalido(MSG_TEXTO);
        }
        String titulo = req.titulo() == null ? "" : req.titulo().trim();
        if (titulo.isEmpty() || titulo.length() > 120) {
            throw ParametrosContrato.invalido(MSG_TITULO);
        }
        String texto = req.texto();
        if (texto == null || texto.isBlank() || texto.length() > 20000) {
            throw ParametrosContrato.invalido(MSG_TEXTO);
        }
        List<String> desconhecidos = ContratoRenderizador.camposDesconhecidos(texto);
        if (!desconhecidos.isEmpty()) {
            throw ParametrosContrato.invalido("Campo desconhecido: {{" + desconhecidos.get(0) + "}}.");
        }
        ParametrosContrato.entrada(req.entradaPercentual());
        ParametrosContrato.prazo(req.prazoDiasUteis());
        ParametrosContrato.garantia(req.garantiaMeses());
    }
}
