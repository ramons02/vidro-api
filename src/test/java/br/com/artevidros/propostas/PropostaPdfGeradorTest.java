package br.com.artevidros.propostas;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.orcamentos.StatusOrcamento;
import br.com.artevidros.business.propostas.PropostaDTO;
import br.com.artevidros.business.propostas.PropostaPdfGerador;
import java.io.IOException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.PDXObject;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

/** HU-13 (T004): conteúdo do PDF da proposta, extraído com PDFTextStripper. FR-001, FR-002, FR-012, FR-015, SC-005. */
class PropostaPdfGeradorTest {
    private final PropostaPdfGerador gerador = new PropostaPdfGerador();

    private static String texto(byte[] pdf) throws IOException {
        try (PDDocument d = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(d);
        }
    }

    @Test
    void contemTodosOsBlocosDaProposta() throws Exception {
        String t = texto(gerador.gerar(ExemplosProposta.exemplo(StatusOrcamento.ENVIADO)));
        assertThat(t).contains("Arte Vidros", "Tudo em vidros em um só lugar", "#0148", "23/12/2026",
                "válida até 07/01/2027", "Maria Fernandes", "Box de banheiro");
        assertThat(t).contains("Vidro Temperado incolor 8mm", "120,0 x 190,0 cm, 1 un", "R$ 866,40");
        assertThat(t).contains("Janela 4 folhas, Suprema 25, Branco", "Vão 200,0 x 120,0 cm, vidro Temperado incolor 8mm",
                "R$ 1.668,96");
        assertThat(t).contains("R$ 2.535,36", "Instalação (15%)", "R$ 380,30", "R$ 2.915,66");
    }

    @Test
    void ePaginaA4ComALogoComoImagem() throws Exception {
        try (PDDocument d = Loader.loadPDF(gerador.gerar(ExemplosProposta.exemplo(StatusOrcamento.ENVIADO)))) {
            PDPage pagina = d.getPage(0);
            assertThat(pagina.getMediaBox().getWidth()).isEqualTo(PDRectangle.A4.getWidth());
            assertThat(pagina.getMediaBox().getHeight()).isEqualTo(PDRectangle.A4.getHeight());
            int imagens = 0;
            for (COSName nome : pagina.getResources().getXObjectNames()) {
                PDXObject x = pagina.getResources().getXObject(nome);
                if (x instanceof PDImageXObject) {
                    imagens++;
                }
            }
            assertThat(imagens).isGreaterThanOrEqualTo(1);
        }
    }

    @Test
    void naoTrazTelefoneEmailNemEndereco() throws Exception {
        String t = texto(gerador.gerar(ExemplosProposta.exemplo(StatusOrcamento.ENVIADO)));
        assertThat(t).doesNotContain("@", "Telefone", "telefone", "E-mail", "Endereço", "Rua ");
    }

    @Test
    void semEmojiNemTravessao() throws Exception {
        String t = texto(gerador.gerar(ExemplosProposta.exemplo(StatusOrcamento.ENVIADO)));
        assertThat(t).doesNotContain("\u2013", "\u2014", "--");
        assertThat(t.codePoints().noneMatch(c -> c > 0x2FFF)).isTrue();
    }

    @Test
    void valorSemMilharEComVirgulaDecimal() throws Exception {
        String t = texto(gerador.gerar(ExemplosProposta.exemplo(StatusOrcamento.ENVIADO)));
        assertThat(t).doesNotContain("866.40").doesNotContain("2915.66");
    }

    @Test
    void muitosItensViramVariasPaginasSemPerderNenhum() throws Exception {
        byte[] pdf = gerador.gerar(ExemplosProposta.comItens(90));
        try (PDDocument d = Loader.loadPDF(pdf)) {
            assertThat(d.getNumberOfPages()).isGreaterThan(1);
        }
        String t = texto(pdf);
        assertThat(t).contains("Vidro item numero 1", "Vidro item numero 45", "Vidro item numero 90", "R$ 2.915,66");
    }

    @Test
    void caracterFora_doAlfabetoDaFonteNaoQuebraAGeracao() throws Exception {
        PropostaDTO base = ExemplosProposta.exemplo(StatusOrcamento.ENVIADO);
        PropostaDTO estranho = new PropostaDTO(base.numeroFormatado(), base.status(), base.emitidaEm(), base.validade(),
                new PropostaDTO.Cliente("Cliente \uD83D\uDE00 \u4E2D"), base.descricao(), base.itens(), base.valorItens(),
                base.instalacao(), base.desconto(), base.formaPagamento(), base.valorTotal(), null);
        String t = texto(gerador.gerar(estranho));
        assertThat(t).contains("Cliente");
    }

    @Test
    void descricaoLongaEQuebradaEmLinhas() throws Exception {
        PropostaDTO base = ExemplosProposta.exemplo(StatusOrcamento.ENVIADO);
        String longa = "Cobertura de vidro laminado para a varanda gourmet com estrutura de aluminio ".repeat(4).trim();
        PropostaDTO p = new PropostaDTO(base.numeroFormatado(), base.status(), base.emitidaEm(), base.validade(), base.cliente(),
                longa, base.itens(), base.valorItens(), base.instalacao(), base.desconto(), base.formaPagamento(), base.valorTotal(), null);
        String t = texto(gerador.gerar(p)).replace("\n", " ").replaceAll("\\s+", " ");
        assertThat(t).contains(longa.substring(0, 60)).contains(longa.substring(longa.length() - 40));
    }

    /** HU-35 (FR-001, FR-007): a proposta fecha com o bloco de privacidade e continua sem dado pessoal do cliente. */
    @Test
    void trazOBlocoDePrivacidadeSemDadoPessoalDoCliente() throws Exception {
        br.com.artevidros.core.pdf.EmpresaPdf empresa = new br.com.artevidros.core.pdf.EmpresaPdf("Vidraçaria Exemplo",
                "11222333000181", null, null, "privacidade@exemplo.com.br", "https://app.exemplo.com.br");
        String t = texto(new PropostaPdfGerador(() -> empresa).gerar(ExemplosProposta.exemplo(StatusOrcamento.ENVIADO)));
        t = t.replaceAll("\\s+", " ");
        assertThat(t).contains("PRIVACIDADE (LGPD)", "Controlador: Vidraçaria Exemplo", "CNPJ 11222333000181",
                "pelo prazo exigido pela legislação fiscal e contratual", "privacidade@exemplo.com.br",
                "Aviso de privacidade completo em https://app.exemplo.com.br/privacidade");
        assertThat(t).doesNotContain("Telefone", "telefone", "E-mail", "CPF", "Endereço");
    }

    @Test
    void semContatoCadastradoAPropostaSaiSemQuebrarEComAvisoCurto() throws Exception {
        String t = texto(gerador.gerar(ExemplosProposta.exemplo(StatusOrcamento.ENVIADO)));
        assertThat(t).contains("PRIVACIDADE (LGPD)", "Controlador: Arte Vidros").doesNotContain("Direitos do titular", "null");
    }
}
