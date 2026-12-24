package br.com.artevidros.business.contratos;

import br.com.artevidros.core.pdf.DocumentoPdf;
import br.com.artevidros.core.pdf.FonteEmpresaPdf;
import java.io.IOException;
import org.springframework.stereotype.Component;

/** PDF do contrato (FR-008 e FR-017), montado na hora a partir do registro gravado. Não é guardado. */
@Component
public class ContratoPdfService {
    private final FonteEmpresaPdf empresa;

    public ContratoPdfService(FonteEmpresaPdf empresa) {
        this.empresa = empresa;
    }

    byte[] gerar(ContratoModel c, String contratada) throws IOException {
        String contratante = c.getContratanteComplemento() == null ? c.getContratanteNome()
                : c.getContratanteNome() + ", " + c.getContratanteComplemento();
        String data = ContratoRenderizador.data(c.getEmitidoEm());
        return new DocumentoPdf(empresa.empresa(), "Contrato " + c.getNumeroOrcamento())
                .avisoPrivacidade()
                .cabecalho(c.getTitulo(), "Orçamento nº " + c.getNumeroOrcamento() + " - " + data)
                .secao("Partes")
                .campo("Contratada", contratada)
                .campo("Contratante", contratante)
                .espaco(10)
                .secao("Cláusulas")
                .paragrafo(c.getTexto())
                .espaco(20)
                .paragrafo("Local e data: ____________________________, " + data + ".")
                .assinaturas("Assinatura da contratada", "Assinatura do contratante")
                .gerar();
    }
}
