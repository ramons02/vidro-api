package br.com.artevidros.orcamentos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import br.com.artevidros.business.clientes.HistoricoItemDTO;
import br.com.artevidros.business.clientes.TipoHistorico;
import br.com.artevidros.business.orcamentos.vinculo.HistoricoClienteOrcamentos;
import br.com.artevidros.business.orcamentos.vinculo.VinculoClienteOrcamentos;
import br.com.artevidros.business.orcamentos.vinculo.VinculoMaterialOrcamentos;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-11 (T046): contratos de vínculo com clientes (HU-05) e materiais (HU-06). */
class VinculosTest extends OrcamentoTesteBase {
    @Autowired
    VinculoClienteOrcamentos vinculoCliente;
    @Autowired
    VinculoMaterialOrcamentos vinculoMaterial;
    @Autowired
    HistoricoClienteOrcamentos historico;

    @Test
    void clienteEMaterialSemOrcamentoNaoEstaoEmUso() throws Exception {
        assertThat(vinculoCliente.possuiVinculo(clienteId)).isFalse();
        assertThat(vinculoMaterial.emUso(vidroId)).isFalse();
        assertThat(historico.itens(clienteId)).isEmpty();
    }

    @Test
    void comOrcamentoOsDoisRespondemEmUso() throws Exception {
        criarPadrao();
        assertThat(vinculoCliente.possuiVinculo(clienteId)).isTrue();
        assertThat(vinculoMaterial.emUso(vidroId)).isTrue();
        assertThat(vinculoCliente.possuiVinculo(clienteId + 1000)).isFalse();
    }

    @Test
    void itemRemovidoDoRascunhoDeixaOMaterialLivreMasOClienteContinuaEmUso() throws Exception {
        long outro = cadastrarMaterial("Fume 8mm", "VIDRO", "M2", "300.00");
        JsonNode o = criar(corpoOrcamento(clienteId, "Box", null, umItem(), item(outro, "10.0", "10.0", 1)));
        long id = o.get("id").asLong();
        long idItemOutro = o.get("itens").get(1).get("id").asLong();
        long idItemVidro = o.get("itens").get(0).get("id").asLong();
        String manter = "{\"id\":" + idItemVidro + ",\"tipo\":\"VIDRO\",\"materialId\":" + vidroId
                + ",\"larguraCm\":\"120.0\",\"alturaCm\":\"190.0\",\"quantidade\":1}";
        chamarJson(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/orcamentos/" + id),
                comVersao(corpoOrcamento(clienteId, "Box", null, manter), 1));
        assertThat(idItemOutro).isPositive();
        // a chave estrangeira ainda aponta para o material do item inativo; por isso continua em uso
        assertThat(vinculoMaterial.emUso(outro)).isTrue();
        assertThat(vinculoCliente.possuiVinculo(clienteId)).isTrue();
    }

    @Test
    void historicoListaOsOrcamentosDoCliente() throws Exception {
        JsonNode a = criarPadrao();
        List<HistoricoItemDTO> itens = historico.itens(clienteId);
        assertThat(itens).hasSize(1);
        HistoricoItemDTO h = itens.get(0);
        assertThat(h.tipo()).isEqualTo(TipoHistorico.ORCAMENTO);
        assertThat(h.id()).isEqualTo(a.get("id").asLong());
        assertThat(h.titulo()).isEqualTo("Box de banheiro");
        assertThat(h.situacao()).isEqualTo("Rascunho");
        assertThat(h.valor()).isEqualByComparingTo(new BigDecimal("996.36"));
        assertThat(h.data()).isNotNull();
    }

    @Test
    void historicoDoClienteNaApiIncluiOOrcamento() throws Exception {
        criarPadrao();
        MvcResult r = chamar(get("/api/clientes/" + clienteId + "/historico"));
        assertThat(status(r)).isEqualTo(200);
        JsonNode lista = corpo(r).get("dados");
        assertThat(lista).hasSize(1);
        assertThat(lista.get(0).get("tipo").asString()).isEqualTo("ORCAMENTO");
        assertThat(lista.get(0).get("valor").asString()).isEqualTo("996.36");
    }

    @Test
    void removerClienteOuMaterialEmUsoRecebe409() throws Exception {
        criarPadrao();
        MvcResult c = chamar(delete("/api/clientes/" + clienteId));
        assertThat(status(c)).isEqualTo(409);
        MvcResult m = chamar(delete("/api/materiais/" + vidroId));
        assertThat(status(m)).isEqualTo(409);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM clientes WHERE id = ?", Integer.class, clienteId)).isEqualTo(1);
    }

    @Test
    void chavesEstrangeirasProtegemClienteEMaterial() throws Exception {
        criarPadrao();
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> jdbc.update("DELETE FROM clientes WHERE id = ?", clienteId))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> jdbc.update("DELETE FROM materiais WHERE id = ?", vidroId))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }
}
