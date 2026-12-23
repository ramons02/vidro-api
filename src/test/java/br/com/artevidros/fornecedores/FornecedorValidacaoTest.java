package br.com.artevidros.fornecedores;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-21 (T006): validações do cadastro, nada é gravado quando inválido. FR-002, FR-011, CA-2. */
class FornecedorValidacaoTest extends FornecedorTesteBase {

    private void rejeita(String corpo, String mensagemEsperada) throws Exception {
        MvcResult r = cadastrarBruto(corpo);
        assertThat(status(r)).isEqualTo(400);
        assertThat(mensagem(r)).isEqualTo(mensagemEsperada);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM fornecedores", Integer.class)).isZero();
    }

    @Test
    void nomeVazioOuLongo() throws Exception {
        rejeita(corpo("   ", "3133334444", null, "[\"VIDRO\"]", null, "5"), "Informe o nome do fornecedor.");
        rejeita(corpo(null, "3133334444", null, "[\"VIDRO\"]", null, "5"), "Informe o nome do fornecedor.");
        rejeita(corpo("a".repeat(121), "3133334444", null, "[\"VIDRO\"]", null, "5"),
                "O nome deve ter no máximo 120 caracteres.");
    }

    @Test
    void semContato() throws Exception {
        rejeita(corpo("Sem Contato", null, null, "[\"VIDRO\"]", null, "5"), "Informe um telefone ou WhatsApp.");
        rejeita(corpo("Sem Contato", "", "  ", "[\"VIDRO\"]", null, "5"), "Informe um telefone ou WhatsApp.");
    }

    @Test
    void telefoneEWhatsappInvalidos() throws Exception {
        rejeita(corpo("Tel Curto", "3333444", null, "[\"VIDRO\"]", null, "5"), "Informe o telefone com DDD.");
        rejeita(corpo("Tel Letras", "abc", null, "[\"VIDRO\"]", null, "5"), "Informe o telefone com DDD.");
        rejeita(corpo("Zap Longo", null, "319000000001", "[\"VIDRO\"]", null, "5"), "Informe o WhatsApp com DDD.");
    }

    @Test
    void semCategoriaOuCategoriaDesconhecida() throws Exception {
        String msg = "Marque ao menos um item que o fornecedor fornece.";
        rejeita(corpo("Sem Cat", "3133334444", null, "[]", null, "5"), msg);
        rejeita(corpo("Sem Cat", "3133334444", null, "null", null, "5"), msg);
        rejeita(corpo("Cat Ruim", "3133334444", null, "[\"MADEIRA\"]", null, "5"), msg);
    }

    @Test
    void prazoForaDeZeroA365() throws Exception {
        String msg = "Informe o prazo em dias, de 0 a 365.";
        rejeita(corpo("Prazo", "3133334444", null, "[\"VIDRO\"]", null, "-1"), msg);
        rejeita(corpo("Prazo", "3133334444", null, "[\"VIDRO\"]", null, "366"), msg);
        rejeita(corpo("Prazo", "3133334444", null, "[\"VIDRO\"]", null, "null"), msg);
        assertThat(status(cadastrarBruto(corpo("Prazo 365", "3133334444", null, "[\"VIDRO\"]", null, "365")))).isEqualTo(201);
    }

    @Test
    void descricaoMaiorQue200() throws Exception {
        rejeita(corpo("Desc", "3133334444", null, "[\"VIDRO\"]", "d".repeat(201), "5"),
                "A descrição deve ter no máximo 200 caracteres.");
    }

    @Test
    void bancoRecusaDadoForaDoPadraoMesmoSemPassarPelaApi() {
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO fornecedores (nome, whatsapp) VALUES ('X', '(31) 9')"))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO fornecedores (nome) VALUES ('Sem contato')"))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }
}
