package br.com.artevidros.orcamentos.esquadria;

import br.com.artevidros.orcamentos.OrcamentoTesteBase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

/** Base dos testes de esquadria: linhas fictícias, a biblioteca de tipologias e as cores iniciais. */
public abstract class EsquadriaTesteBase extends OrcamentoTesteBase {
    protected long suprema;
    protected long gold;
    protected long pesada;
    protected long janela4;
    protected long corBranco;

    @BeforeEach
    void prepararEsquadria() {
        limparTudo();
        suprema = inserirLinha("Suprema 25", "38.00", "3.0", "4.0");
        gold = inserirLinha("Gold 30", "52.00", "3.5", "4.5");
        pesada = inserirLinha("Linha 32 Pesada", "64.00", "4.0", "5.0");
        janela4 = jdbc.queryForObject("SELECT id FROM tipologias WHERE nome = 'Janela 4 folhas' AND NOT propria", Long.class);
        corBranco = jdbc.queryForObject("SELECT id FROM cores_aluminio WHERE nome = 'Branco'", Long.class);
        jdbc.update("UPDATE cores_aluminio SET ativo = true");
    }

    @AfterEach
    void limparEsquadria() {
        limparTudo();
    }

    private void limparTudo() {
        jdbc.update("DELETE FROM recibos");
        jdbc.update("DELETE FROM contratos");
        jdbc.update("DELETE FROM guia_etapas");
        jdbc.update("DELETE FROM entregas_obra");
        jdbc.update("DELETE FROM envios_plano_corte");
        jdbc.update("DELETE FROM envios_tempera");
        jdbc.update("DELETE FROM projeto_tempera_itens");
        jdbc.update("DELETE FROM orcamento_item_cortes");
        jdbc.execute("TRUNCATE assinaturas_proposta");
        jdbc.update("DELETE FROM propostas_pdf");
        jdbc.update("DELETE FROM projeto_3d_ambientes");
        jdbc.update("DELETE FROM projeto_3d_links");
        jdbc.update("DELETE FROM proposta_links");
        jdbc.update("DELETE FROM orcamento_itens_esquadria");
        jdbc.update("DELETE FROM orcamento_itens");
        jdbc.update("DELETE FROM agendamentos");
        jdbc.update("DELETE FROM lancamentos_financeiros");
        jdbc.update("DELETE FROM orcamentos");
        jdbc.update("DELETE FROM tipologias WHERE propria");
        jdbc.update("DELETE FROM linhas_aluminio");
    }

    protected long inserirLinha(String nome, String preco, String trespasse, String desconto) {
        return jdbc.queryForObject("INSERT INTO linhas_aluminio (nome, preco_metro, trespasse_cm, desconto_altura_cm)"
                + " VALUES (?, ?::numeric, ?::numeric, ?::numeric) RETURNING id", Long.class, nome, preco, trespasse, desconto);
    }

    /** Tipologia própria de alumínio com parâmetros da própria tipologia, direto no banco. */
    protected long inserirPropriaAluminio(String nome, int folhas, long linha, String trespasse, String desconto,
            boolean meia) {
        return jdbc.queryForObject("INSERT INTO tipologias (nome, categoria, folhas, modelo, propria, linha_aluminio_id,"
                + " trespasse_cm, desconto_altura_cm, meia_esquadria) VALUES (?, 'ALUMINIO', ?, 'JANELA', true, ?,"
                + " ?::numeric, ?::numeric, ?) RETURNING id", Long.class, nome, folhas, linha, trespasse, desconto, meia);
    }

    protected static String itemEsquadria(long materialId, String largura, String altura, int quantidade, long tipologia,
            long linha, long cor) {
        return "{\"tipo\":\"ESQUADRIA\",\"materialId\":" + materialId + ",\"larguraCm\":\"" + largura + "\",\"alturaCm\":\""
                + altura + "\",\"quantidade\":" + quantidade + ",\"esquadria\":{\"tipologiaId\":" + tipologia
                + ",\"linhaId\":" + linha + ",\"corId\":" + cor + "}}";
    }

    /** O vão do vetor V1: janela de 4 folhas, Suprema 25, 200 x 120, branca. */
    protected String itemV1() {
        return itemEsquadria(vidroId, "200.0", "120.0", 1, janela4, suprema, corBranco);
    }

    protected String corpoV1() {
        return corpoOrcamento(clienteId, "Janela da sala", null, itemV1());
    }
}
