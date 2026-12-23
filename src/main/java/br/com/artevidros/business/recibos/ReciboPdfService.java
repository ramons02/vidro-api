package br.com.artevidros.business.recibos;

import br.com.artevidros.business.contratos.ContratoRenderizador;
import br.com.artevidros.business.contratos.EmpresaProperties;
import br.com.artevidros.core.pdf.DocumentoPdf;
import java.io.IOException;
import org.springframework.stereotype.Component;

/** PDF do recibo (FR-008), montado na hora a partir do registro gravado. Não é guardado. */
@Component
public class ReciboPdfService {
    private final EmpresaProperties empresa;

    public ReciboPdfService(EmpresaProperties empresa) {
        this.empresa = empresa;
    }

    byte[] gerar(ReciboModel r) throws IOException {
        String numero = String.format("%04d", r.getNumero());
        String data = ContratoRenderizador.data(r.getDataRecebimento());
        return new DocumentoPdf(empresa.nome(), "Recibo " + numero)
                .cabecalho("Recibo nº " + r.getNumero(), data)
                .espaco(10)
                .campo("Valor", ContratoRenderizador.moeda(r.getValor()))
                .espaco(10)
                .paragrafo("Recebi de " + r.getClienteNome() + " a importância de "
                        + ContratoRenderizador.moeda(r.getValor()) + " referente a " + r.getReferencia()
                        + " do orçamento nº " + r.getNumeroOrcamento() + ".")
                .espaco(10)
                .paragrafo("Data do recebimento: " + data + ".")
                .espaco(20)
                .paragrafo(empresa.contratada())
                .assinaturas(empresa.nome(), null)
                .gerar();
    }
}
