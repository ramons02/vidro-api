package br.com.artevidros.business.financeiro;

import static br.com.artevidros.business.financeiro.ResumoFinanceiroCalculator.escala2;

import br.com.artevidros.business.financeiro.ILancamentoFinanceiroRepository.LinhaObra;
import br.com.artevidros.business.financeiro.ILancamentoFinanceiroRepository.LinhaSaldo;
import br.com.artevidros.business.financeiro.ILancamentoFinanceiroRepository.Totais;
import br.com.artevidros.business.financeiro.IObraFinanceiraRepository.ObraFinanceira;
import br.com.artevidros.business.financeiro.ResumoFinanceiroDTO.LucroObraDTO;
import br.com.artevidros.business.financeiro.ResumoFinanceiroDTO.Periodo;
import br.com.artevidros.business.financeiro.ResumoFinanceiroDTO.ReceitaMesDTO;
import br.com.artevidros.business.financeiro.ResumoFinanceiroDTO.SaldoObraDTO;
import br.com.artevidros.core.exceptions.HttpException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Resumo, obras e saldo a receber do financeiro (HU-19). A conta fica no {@link ResumoFinanceiroCalculator}. */
@Service
public class FinanceiroResumoService {
    static final String MSG_PERIODO = "Período inválido.";
    static final String MSG_OBRA_NAO_ENCONTRADA = "Obra não encontrada.";

    private final ILancamentoFinanceiroRepository lancamentos;
    private final IObraFinanceiraRepository obras;
    private final LancamentoFinanceiroMapper mapper;

    public FinanceiroResumoService(ILancamentoFinanceiroRepository lancamentos, IObraFinanceiraRepository obras,
            LancamentoFinanceiroMapper mapper) {
        this.lancamentos = lancamentos;
        this.obras = obras;
        this.mapper = mapper;
    }

    /** Sem datas vale o mês atual; informar só uma das duas, datas inválidas ou {@code de} depois de {@code ate} dá 400. */
    @Transactional(readOnly = true)
    public ResumoFinanceiroDTO resumo(String deTexto, String ateTexto) {
        LocalDate hoje = DataEmpresa.hoje();
        LocalDate de;
        LocalDate ate;
        if (deTexto == null && ateTexto == null) {
            de = hoje.withDayOfMonth(1);
            ate = YearMonth.from(hoje).atEndOfMonth();
        } else {
            de = data(deTexto);
            ate = data(ateTexto);
            if (de.isAfter(ate)) {
                throw periodoInvalido();
            }
        }
        Totais totais = lancamentos.totais(de, ate);
        BigDecimal receitas = escala2(totais.receitas());
        BigDecimal despesas = escala2(totais.despesas());
        BigDecimal lucro = ResumoFinanceiroCalculator.lucro(receitas, despesas);
        YearMonth atual = YearMonth.from(hoje);
        Map<YearMonth, BigDecimal> somas = lancamentos.receitaPorMes(atual.minusMonths(5).atDay(1), atual.atEndOfMonth());
        List<ReceitaMesDTO> mensal = ResumoFinanceiroCalculator.receitaMensal(atual, somas).stream()
                .map(m -> new ReceitaMesDTO(m.mes().toString(), m.receita())).toList();
        return new ResumoFinanceiroDTO(new Periodo(de, ate), receitas, despesas, lucro,
                ResumoFinanceiroCalculator.margemPercentual(lucro, receitas), mensal, lucroPorObra(de, ate),
                saldoPendente(hoje));
    }

    @Transactional(readOnly = true)
    public List<ObraDTO> obras() {
        return obras.listar().stream().map(FinanceiroResumoService::paraDto).toList();
    }

    @Transactional(readOnly = true)
    public ObraDTO.Detalhe obra(Long orcamentoId) {
        ObraFinanceira obra = obras.buscarAprovada(orcamentoId, false)
                .orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_OBRA_NAO_ENCONTRADA));
        Totais soma = lancamentos.totaisDaObra(obra.orcamentoId());
        BigDecimal receita = escala2(soma.receitas());
        BigDecimal custo = escala2(soma.despesas());
        ObraDTO.Totais totais = new ObraDTO.Totais(receita, custo, ResumoFinanceiroCalculator.lucro(receita, custo),
                receita, ResumoFinanceiroCalculator.saldoPendente(obra.valorTotal(), receita));
        return new ObraDTO.Detalhe(paraDto(obra), totais,
                lancamentos.daObra(obra.orcamentoId()).stream().map(mapper::toDto).toList());
    }

    /** Soma dos saldos pendentes de todas as obras, para o indicador "a receber" do início (HU-23). */
    @Transactional(readOnly = true)
    public BigDecimal totalAReceber() {
        return saldoPendente(DataEmpresa.hoje()).stream().map(SaldoObraDTO::saldo)
                .reduce(ResumoFinanceiroCalculator.ZERO, BigDecimal::add);
    }

    private List<LucroObraDTO> lucroPorObra(LocalDate de, LocalDate ate) {
        return lancamentos.porObra(de, ate).stream().map(FinanceiroResumoService::lucroObra)
                .sorted(Comparator.comparing(LucroObraDTO::lucro).reversed().thenComparing(LucroObraDTO::orcamentoId))
                .toList();
    }

    private static LucroObraDTO lucroObra(LinhaObra l) {
        BigDecimal receita = escala2(l.receita());
        BigDecimal custo = escala2(l.custo());
        BigDecimal lucro = ResumoFinanceiroCalculator.lucro(receita, custo);
        return new LucroObraDTO(l.orcamentoId(), numero(l.numero()), l.cliente(), l.descricao(), receita, custo, lucro,
                lucro.signum() < 0);
    }

    /** Obras com saldo maior que zero, pelo vencimento mais próximo; sem vencimento por último. */
    private List<SaldoObraDTO> saldoPendente(LocalDate hoje) {
        return lancamentos.saldos().stream().map(l -> saldoObra(l, hoje)).filter(s -> s.saldo().signum() > 0)
                .sorted(Comparator.comparing(SaldoObraDTO::proximoVencimento, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(SaldoObraDTO::numero))
                .toList();
    }

    private static SaldoObraDTO saldoObra(LinhaSaldo l, LocalDate hoje) {
        BigDecimal valor = escala2(l.valorObra());
        BigDecimal recebido = escala2(l.recebido());
        return new SaldoObraDTO(l.orcamentoId(), numero(l.numero()), l.cliente(), l.descricao(), valor, recebido,
                ResumoFinanceiroCalculator.saldoPendente(valor, recebido), l.proximoVencimento(),
                ResumoFinanceiroCalculator.vencido(l.proximoVencimento(), hoje));
    }

    private static ObraDTO paraDto(ObraFinanceira o) {
        return new ObraDTO(o.orcamentoId(), numero(o.numero()), o.cliente(), o.descricao(), escala2(o.valorTotal()),
                o.concluida() ? "CONCLUIDA" : "EM_ANDAMENTO");
    }

    private static String numero(int numero) {
        return String.format("#%04d", numero);
    }

    private static LocalDate data(String texto) {
        if (texto == null) {
            throw periodoInvalido();
        }
        try {
            return LocalDate.parse(texto.trim());
        } catch (DateTimeParseException e) {
            throw periodoInvalido();
        }
    }

    private static HttpException periodoInvalido() {
        return new HttpException(HttpStatus.BAD_REQUEST, MSG_PERIODO);
    }
}
