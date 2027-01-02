package br.com.artevidros.resumofiscal;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.clientes.ClienteModel;
import br.com.artevidros.business.orcamentos.FormaPagamento;
import br.com.artevidros.business.orcamentos.OrcamentoDTO;
import br.com.artevidros.business.orcamentos.OrcamentoDTO.ItemDTO;
import br.com.artevidros.business.orcamentos.StatusOrcamento;
import br.com.artevidros.business.orcamentos.TipoItemOrcamento;
import br.com.artevidros.business.resumofiscal.FiscalProperties;
import br.com.artevidros.business.resumofiscal.ResumoFiscalDTO;
import br.com.artevidros.business.resumofiscal.ResumoFiscalMontador;
import br.com.artevidros.business.vidracaria.DadosVidracariaDTO;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** HU-29 (T006): materiais, serviço, total e valor unitário com dízima. FR-008, FR-009, FR-010, SC-001. */
class MontagemTest {
    private static final FiscalProperties FISCAL = new FiscalProperties("07.06.02", "Serviços de vidraçaria");

    static ItemDTO item(int posicao, String nome, int qtd, String valor) {
        return new ItemDTO((long) posicao, posicao, TipoItemOrcamento.VIDRO, 1L, nome, "380.00", "120.0", "190.0", qtd,
                "2.28", valor, valor, null, null, null, null, null);
    }

    static OrcamentoDTO orcamento(List<ItemDTO> itens, String valorItens, String instalacao, String desconto, String total,
            FormaPagamento fp) {
        return new OrcamentoDTO(1L, null, 7, "#0007", 1L, "Maria", "Box", StatusOrcamento.APROVADO, "15.00", 15, "2.28",
                valorItens, instalacao, total, 1, null, null, null, null, desconto, fp, LocalDate.of(2026, 12, 20), true, itens);
    }

    static ClienteModel cliente(String telefone) {
        ClienteModel c = new ClienteModel();
        c.setNome("Maria Fernandes");
        c.setDocumento("52998224725");
        c.setEndereco("Rua Secreta");
        c.setNumero("123-A");
        c.setBairro("Bairro Secreto");
        c.setCidade("Belo Horizonte");
        c.setUf("MG");
        c.setCep("30123456");
        c.setTelefone(telefone);
        return c;
    }

    static DadosVidracariaDTO vidracaria() {
        return new DadosVidracariaDTO("Vidraçaria Exemplo", "11222333000181", "Rua das Flores", "100", "Centro",
                "Belo Horizonte", "MG", "30123456", "3133334444", "contato@exemplo.com.br", null, null);
    }

    @Test
    void materiaisSaoOsItensServicoEAInstalacaoETotalFecha() {
        OrcamentoDTO o = orcamento(List.of(item(1, "Temperado 8mm", 2, "866.40"), item(2, "Incolor 6mm", 1, "100.00")),
                "966.40", "144.96", "10.00", "1101.36", FormaPagamento.PIX);
        ResumoFiscalDTO r = ResumoFiscalMontador.montar(o, cliente("31988221010"), vidracaria(), FISCAL, true);
        assertThat(r.materiais()).hasSize(2);
        assertThat(r.subtotalMateriais()).isEqualByComparingTo("966.40");
        assertThat(r.servico().subtotal()).isEqualByComparingTo("144.96");
        assertThat(r.servico().codigo()).isEqualTo("07.06.02");
        assertThat(r.servico().codigoDescricao()).isEqualTo("Serviços de vidraçaria");
        assertThat(r.valorTotal()).isEqualByComparingTo(r.subtotalMateriais().add(r.servico().subtotal()).subtract(r.desconto()));
        assertThat(r.valorTotal()).isEqualByComparingTo(new BigDecimal(o.valorTotal()));
        assertThat(r.formaPagamento()).isEqualTo("Pix");
        assertThat(r.tomador().documento()).isEqualTo("529.982.247-25");
        assertThat(r.tomador().telefone()).isEqualTo("(31) 98822-1010");
        assertThat(r.vidracaria().cnpj()).isEqualTo("11.222.333/0001-81");
    }

    @Test
    void valorUnitarioComDizimaArredondaHalfUpESubtotalEOGravado() {
        OrcamentoDTO o = orcamento(List.of(item(1, "Temperado", 3, "100.00")), "100.00", "15.00", "0.00", "115.00", null);
        ResumoFiscalDTO r = ResumoFiscalMontador.montar(o, cliente(null), vidracaria(), FISCAL, false);
        assertThat(r.materiais().get(0).valorUnitario()).isEqualByComparingTo("33.33");
        assertThat(r.materiais().get(0).subtotal()).isEqualByComparingTo("100.00");
        OrcamentoDTO meio = orcamento(List.of(item(1, "Temperado", 8, "0.05")), "0.05", "0.00", "0.00", "0.05", null);
        assertThat(ResumoFiscalMontador.montar(meio, cliente(null), vidracaria(), FISCAL, false).materiais().get(0)
                .valorUnitario()).isEqualByComparingTo("0.01");
    }

    @Test
    void instalacaoZeroTelefoneEPagamentoAusentes() {
        OrcamentoDTO o = orcamento(List.of(item(1, "Temperado", 1, "100.00")), "100.00", "0.00", "0.00", "100.00", null);
        ResumoFiscalDTO r = ResumoFiscalMontador.montar(o, cliente(null), vidracaria(), FISCAL, false);
        assertThat(r.servico().descricao()).isEqualTo("Sem serviço cobrado neste orçamento.");
        assertThat(r.servico().subtotal()).isEqualByComparingTo("0.00");
        assertThat(r.tomador().telefone()).isEqualTo("Não informado");
        assertThat(r.formaPagamento()).isEqualTo("Não informada");
    }
}
