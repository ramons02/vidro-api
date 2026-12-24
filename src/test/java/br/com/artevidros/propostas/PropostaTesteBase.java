package br.com.artevidros.propostas;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import br.com.artevidros.orcamentos.esquadria.EsquadriaTesteBase;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** Base dos testes de proposta: arquivos em pasta temporária e cliente com telefone, e-mail e endereço fictícios. */
public abstract class PropostaTesteBase extends EsquadriaTesteBase {
    protected static final Path DIRETORIO = pastaTemporaria();
    protected static final String BASE_PUBLICA = "https://app.exemplo.com.br";
    protected static final String TELEFONE_E164 = "5531988221010";

    private static Path pastaTemporaria() {
        try {
            return Files.createTempDirectory("vidro-propostas-teste");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void arquivos(DynamicPropertyRegistry registro) {
        registro.add("arte-vidros.arquivos.diretorio", DIRETORIO::toString);
        registro.add("arte-vidros.url-publica", () -> BASE_PUBLICA);
    }

    @BeforeEach
    void clienteComContato() throws Exception {
        jdbc.update("UPDATE clientes SET nome = ?, telefone = ?, email = ?, endereco = ?, cidade = ?, nome_cif = NULL, telefone_cif = NULL, email_cif = NULL, endereco_cif = NULL WHERE id = ?", "Maria Fernandes",
                "31988221010", "maria@exemplo.com.br", "Rua das Flores, 100", "Belo Horizonte", clienteId);
    }

    /** Orçamento com um item de vidro e um de esquadria: itens 2535,36, instalação 380,30 e total 2915,66. */
    protected long orcamentoMisto() throws Exception {
        return criar(corpoOrcamento(clienteId, "Box de banheiro", null, umItem(), itemV1())).get("id").asLong();
    }

    protected MvcResult enviarBruto(long id) throws Exception {
        return chamar(post("/api/orcamentos/" + id + "/enviar"));
    }

    protected JsonNode enviar(long id) throws Exception {
        return corpo(enviarBruto(id)).get("dados");
    }

    protected MvcResult propostaBruta(long id) throws Exception {
        return chamar(get("/api/orcamentos/" + id + "/proposta"));
    }

    protected MvcResult pdfBruto(long id) throws Exception {
        return chamar(get("/api/orcamentos/" + id + "/proposta.pdf"));
    }

    protected static String token(JsonNode envio) {
        String link = envio.get("linkPublico").asString();
        return link.substring(link.lastIndexOf('/') + 1);
    }

    protected static String textoDoPdf(byte[] pdf) throws IOException {
        try (PDDocument d = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(d);
        }
    }

    protected static String sha256(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    @org.springframework.beans.factory.annotation.Autowired
    protected br.com.artevidros.business.propostas.ArmazenamentoArquivos armazenamento;

    /** Conteúdo original do arquivo gravado (HU-32: em disco ele está cifrado, com o cabeçalho AVC1). */
    protected byte[] conteudo(Path arquivo) throws java.io.IOException {
        String relativo = DIRETORIO.relativize(arquivo).toString().replace('\\', '/');
        return armazenamento.ler(relativo).orElseThrow();
    }

    protected byte[] conteudoDoPdf(long orcamentoId) throws java.io.IOException {
        return conteudo(arquivoDoPdf(orcamentoId));
    }

    protected Path arquivoDoPdf(long orcamentoId) {
        String caminho = jdbc.queryForObject(
                "SELECT caminho FROM propostas_pdf WHERE orcamento_id = ? ORDER BY versao DESC LIMIT 1", String.class, orcamentoId);
        return DIRETORIO.resolve(caminho);
    }
}
