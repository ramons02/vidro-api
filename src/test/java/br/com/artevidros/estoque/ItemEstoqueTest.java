package br.com.artevidros.estoque;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-25 (T011): adicionar item ao estoque. FR-008. */
class ItemEstoqueTest extends EstoqueTesteBase {

    @Test
    void adicionaMaterialAtivoComQuantidadeZero() throws Exception {
        long m = perfil("Perfil exemplo");
        MvcResult r = adicionarBruto(m, "6");
        assertThat(status(r)).isEqualTo(201);
        assertThat(mensagem(r)).isEqualTo("Item adicionado ao estoque.");
        assertThat(dados(r).get("quantidade").decimalValue()).isEqualByComparingTo("0");
        assertThat(dados(r).get("quantidadeMinima").decimalValue()).isEqualByComparingTo("6");
        assertThat(dados(r).get("nome").asString()).isEqualTo("Perfil exemplo");
    }

    @Test
    void materialDuplicadoRecebe409() throws Exception {
        long m = perfil("Perfil exemplo");
        item(m, "1");
        MvcResult r = adicionarBruto(m, "1");
        assertThat(status(r)).isEqualTo(409);
        assertThat(mensagem(r)).isEqualTo("Este material já está no estoque.");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM estoque_itens", Integer.class)).isEqualTo(1);
    }

    @Test
    void materialDuplicadoMesmoComItemInativoRecebe409() throws Exception {
        long m = perfil("Perfil exemplo");
        long id = item(m, "1");
        chamar(patch("/api/estoque/" + id + "/toggle-status"));
        assertThat(status(adicionarBruto(m, "1"))).isEqualTo(409);
    }

    @Test
    void materialInexistenteRecebe404() throws Exception {
        MvcResult r = adicionarBruto(999999, "1");
        assertThat(status(r)).isEqualTo(404);
        assertThat(mensagem(r)).isEqualTo("Material não encontrado.");
    }

    @Test
    void materialInativoRecebe422() throws Exception {
        long m = perfil("Perfil exemplo");
        jdbc.update("UPDATE materiais SET ativo = false WHERE id = ?", m);
        MvcResult r = adicionarBruto(m, "1");
        assertThat(status(r)).isEqualTo(422);
        assertThat(mensagem(r)).isEqualTo("Material inativo não pode entrar no estoque.");
    }

    @Test
    void minimoInvalidoRecebe400() throws Exception {
        MvcResult neg = adicionarBruto(perfil("Perfil exemplo"), "-1");
        assertThat(status(neg)).isEqualTo(400);
        assertThat(mensagem(neg)).isEqualTo("Informe um mínimo válido.");
        MvcResult fr = adicionarBruto(ferragem("Roldana"), "1.5");
        assertThat(status(fr)).isEqualTo(400);
        assertThat(status(adicionarBruto(vidro("Incolor"), "1.5"))).isEqualTo(201);
    }

    @Test
    void entradaEmMaterialInativoERecusadaMasSaidaPassa() throws Exception {
        long m = ferragem("Roldana");
        long id = item(m, "0");
        entrada(id, "4");
        jdbc.update("UPDATE materiais SET ativo = false WHERE id = ?", m);
        MvcResult e = entrada(id, "1");
        assertThat(status(e)).isEqualTo(422);
        assertThat(mensagem(e)).isEqualTo("Material inativo não aceita entrada.");
        assertThat(status(saida(id, "1"))).isEqualTo(201);
        assertThat(saldo(id)).isEqualByComparingTo("3");
    }
}
