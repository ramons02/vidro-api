package br.com.artevidros.orcamentos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-15 (T004): paginação com padrão 20, máximo 100 e total. FR-014. */
class PaginacaoOrcamentosTest extends AcompanhamentoTesteBase {

    private void inserir(int quantidade) {
        jdbc.update("INSERT INTO orcamentos (id_local, cliente_id, descricao_cif) SELECT gen_random_uuid(), ?, ?"
                + " FROM generate_series(1, ?) g", clienteId, cif("Orcamento"), quantidade);
    }

    @Test
    void padraoDe20ComTotalEProximaPagina() throws Exception {
        inserir(25);
        JsonNode p0 = listar("");
        assertThat(p0.get("itens").size()).isEqualTo(20);
        assertThat(p0.get("total").asLong()).isEqualTo(25);
        assertThat(p0.get("pagina").asInt()).isZero();
        assertThat(p0.get("tamanho").asInt()).isEqualTo(20);
        assertThat(p0.get("itens").get(0).get("numero").asInt()).isEqualTo(25);

        JsonNode p1 = listar("pagina=1");
        assertThat(p1.get("itens").size()).isEqualTo(5);
        assertThat(p1.get("itens").get(0).get("numero").asInt()).isEqualTo(5);
        assertThat(p1.get("itens").get(4).get("numero").asInt()).isEqualTo(1);
        assertThat(listar("pagina=2").get("itens").size()).isZero();
    }

    @Test
    void tamanhoMaximoEDe100() throws Exception {
        inserir(120);
        JsonNode d = listar("tamanho=500");
        assertThat(d.get("itens").size()).isEqualTo(100);
        assertThat(d.get("tamanho").asInt()).isEqualTo(100);
        assertThat(d.get("total").asLong()).isEqualTo(120);
        assertThat(listar("tamanho=10").get("itens").size()).isEqualTo(10);
    }

    @Test
    void valoresForaDaFaixaViramPadrao() throws Exception {
        inserir(3);
        assertThat(listar("pagina=-4&tamanho=0").get("itens").size()).isEqualTo(3);
        assertThat(listar("pagina=-4&tamanho=0").get("pagina").asInt()).isZero();
        assertThat(listar("pagina=-4&tamanho=0").get("tamanho").asInt()).isEqualTo(20);
    }
}
