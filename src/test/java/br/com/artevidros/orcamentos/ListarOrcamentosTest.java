package br.com.artevidros.orcamentos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-15 (T001): lista por número decrescente com os campos do resumo. FR-001, CA-1. */
class ListarOrcamentosTest extends AcompanhamentoTesteBase {

    @Test
    void listaVaziaDevolveItensVaziosETotalZero() throws Exception {
        JsonNode d = listar("");
        assertThat(d.get("itens").size()).isZero();
        assertThat(d.get("total").asLong()).isZero();
        assertThat(d.get("pagina").asInt()).isZero();
        assertThat(d.get("tamanho").asInt()).isEqualTo(20);
    }

    @Test
    void ordenaPeloNumeroDecrescenteComOsCamposDoResumo() throws Exception {
        long primeiro = rascunhoDe("Ana Souza", "Janela do quarto");
        long segundo = enviadoDe("Bruno Lima", "Box de banheiro");
        long terceiro = enviadoDe("Carla Dias", "Porta de vidro");
        assinar(terceiro);
        JsonNode itens = listar("").get("itens");
        assertThat(itens.size()).isEqualTo(3);
        assertThat(itens.get(0).get("id").asLong()).isEqualTo(terceiro);
        assertThat(itens.get(1).get("id").asLong()).isEqualTo(segundo);
        assertThat(itens.get(2).get("id").asLong()).isEqualTo(primeiro);

        JsonNode t = itens.get(0);
        assertThat(t.get("numero").asInt()).isEqualTo(3);
        assertThat(t.get("numeroFormatado").asString()).isEqualTo("#0003");
        assertThat(t.get("clienteNome").asString()).isEqualTo("Carla Dias");
        assertThat(t.get("descricao").asString()).isEqualTo("Porta de vidro");
        assertThat(t.get("valorTotal").asString()).matches("\\d+\\.\\d{2}");
        assertThat(t.get("status").asString()).isEqualTo("ENVIADO");
        assertThat(t.get("assinado").asBoolean()).isTrue();
        assertThat(t.get("enviadoEm").isNull()).isFalse();
        assertThat(t.get("decididoEm").isNull()).isTrue();
        assertThat(t.get("idLocal").asString()).isNotBlank();
        assertThat(t.get("atualizadoEm").isNull()).isFalse();

        JsonNode r = itens.get(2);
        assertThat(r.get("status").asString()).isEqualTo("RASCUNHO");
        assertThat(r.get("assinado").asBoolean()).isFalse();
        assertThat(r.get("enviadoEm").isNull()).isTrue();
    }

    @Test
    void clienteInativadoContinuaComNomeNaLista() throws Exception {
        long id = rascunhoDe("Diego Alves", "Espelho");
        jdbc.update("UPDATE clientes SET ativo = false WHERE nome_idx = ?",
                cifradorDeTeste.indice("cliente.nome", "diego alves"));
        JsonNode itens = listar("").get("itens");
        assertThat(itens.get(0).get("id").asLong()).isEqualTo(id);
        assertThat(itens.get(0).get("clienteNome").asString()).isEqualTo("Diego Alves");
    }
}
