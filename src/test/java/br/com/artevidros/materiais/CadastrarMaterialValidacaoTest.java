package br.com.artevidros.materiais;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-06 (T007): validações do cadastro. FR-003 e FR-010, CA-2. */
class CadastrarMaterialValidacaoTest extends MaterialTesteBase {

    private void recusa400(String nome, String categoria, String unidade, String preco, String campo, String mensagem)
            throws Exception {
        MvcResult r = cadastrarBruto(nome, categoria, unidade, preco);
        assertThat(status(r)).isEqualTo(400);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo(mensagem);
        assertThat(corpo(r).get("erros").get(0).get("campo").asString()).isEqualTo(campo);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM materiais", Integer.class)).isZero();
    }

    @Test
    void nomeVazioOuLongo() throws Exception {
        recusa400("  ", "VIDRO", "M2", "1", "nome", "Informe o nome do material.");
        recusa400(null, "VIDRO", "M2", "1", "nome", "Informe o nome do material.");
        recusa400("n".repeat(121), "VIDRO", "M2", "1", "nome", "O nome deve ter no máximo 120 caracteres.");
    }

    @Test
    void categoriaEUnidadeInvalidas() throws Exception {
        recusa400("A", null, "M2", "1", "categoria", "Escolha a categoria.");
        recusa400("A", "OUTRA", "M2", "1", "categoria", "Escolha a categoria.");
        recusa400("A", "VIDRO", null, "1", "unidade", "Escolha a unidade.");
        recusa400("A", "VIDRO", "METRO", "1", "unidade", "Escolha a unidade.");
    }

    @Test
    void pareamentoDeVidroEM2() throws Exception {
        String msg = "Vidro usa unidade m²; as demais categorias usam un, kit ou barra.";
        recusa400("A", "VIDRO", "UN", "1", "unidade", msg);
        recusa400("A", "VIDRO", "BARRA", "1", "unidade", msg);
        recusa400("A", "FERRAGEM", "M2", "1", "unidade", msg);
        recusa400("A", "PERFIL", "M2", "1", "unidade", msg);
        recusa400("A", "ACESSORIO", "M2", "1", "unidade", msg);
    }

    @Test
    void precoComErrosNaApi() throws Exception {
        recusa400("A", "VIDRO", "M2", null, "preco", "Informe o preço.");
        recusa400("A", "VIDRO", "M2", "12.345", "preco", "Informe o preço com vírgula e até 2 casas decimais.");
        recusa400("A", "VIDRO", "M2", "0", "preco", "O preço deve ser de R$ 0,01 até R$ 999.999,99.");
        recusa400("A", "VIDRO", "M2", "1000000", "preco", "O preço deve ser de R$ 0,01 até R$ 999.999,99.");
    }

    @Test
    void nomeRepetidoSemDiferenciarAcentoNemCaixaInclusiveInativo() throws Exception {
        long id = cadastrarVidro("Vidro Fumê", "100");
        String msg = "Já existe um material com esse nome, talvez inativo.";
        for (String repetido : new String[] {"vidro fume", "VIDRO FUMÊ", "  Vidro   Fume "}) {
            MvcResult r = cadastrarBruto(repetido, "VIDRO", "M2", "1");
            assertThat(status(r)).as(repetido).isEqualTo(422);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo(msg);
        }
        jdbc.update("UPDATE materiais SET ativo = false WHERE id = ?", id);
        assertThat(status(cadastrarBruto("vidro fume", "VIDRO", "M2", "1"))).isEqualTo(422);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM materiais", Integer.class)).isEqualTo(1);
    }
}
