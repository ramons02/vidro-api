package br.com.artevidros.business.inicio;

import br.com.artevidros.business.agendamentos.AgendamentoDTO;
import br.com.artevidros.business.agendamentos.IAgendaService;
import br.com.artevidros.business.agendamentos.RelogioAgenda;
import br.com.artevidros.business.financeiro.FinanceiroResumoService;
import br.com.artevidros.business.usuarios.IUsuarioService;
import br.com.artevidros.core.exceptions.HttpException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Agrega orçamentos, financeiro (HU-19) e agenda (HU-20) no resumo do início (HU-23), sem recalcular o que já existe. */
@Service
public class InicioService implements IInicioService {
    static final String MSG_FALHA = "Não foi possível carregar o resumo.";
    static final int LIMITE_ORCAMENTOS = 4;
    static final int LIMITE_COMPROMISSOS = 3;
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    private static final Logger LOG = LoggerFactory.getLogger(InicioService.class);

    private final IResumoOrcamentosQuery orcamentos;
    private final FinanceiroResumoService financeiro;
    private final IAgendaService agenda;
    private final IUsuarioService usuarios;
    private final RelogioAgenda relogio;

    public InicioService(IResumoOrcamentosQuery orcamentos, FinanceiroResumoService financeiro, IAgendaService agenda,
            IUsuarioService usuarios, RelogioAgenda relogio) {
        this.orcamentos = orcamentos;
        this.financeiro = financeiro;
        this.agenda = agenda;
        this.usuarios = usuarios;
        this.relogio = relogio;
    }

    @Override
    @Transactional(readOnly = true)
    public InicioDTO resumo(Long usuarioId) {
        try {
            return montar(usuarioId);
        } catch (RuntimeException e) {
            LOG.error("Falha ao montar o resumo do início ({})", e.getClass().getSimpleName());
            throw new HttpException(HttpStatus.INTERNAL_SERVER_ERROR, MSG_FALHA);
        }
    }

    private InicioDTO montar(Long usuarioId) {
        LocalDateTime agora = relogio.agora();
        YearMonth mes = YearMonth.from(agora);
        OffsetDateTime inicio = mes.atDay(1).atStartOfDay(FUSO).toOffsetDateTime();
        OffsetDateTime fim = mes.plusMonths(1).atDay(1).atStartOfDay(FUSO).toOffsetDateTime();
        String nome = usuarios.buscarModel(usuarioId).map(u -> u.getNome()).orElse("");
        IndicadoresDTO indicadores = new IndicadoresDTO(escala2(orcamentos.aprovadoNoPeriodo(inicio, fim)),
                orcamentos.contarAbertos(), escala2(financeiro.totalAReceber()), orcamentos.contarObrasEmAndamento());
        var compromissos = agenda.proximos(LIMITE_COMPROMISSOS).stream().map(InicioService::compromisso).toList();
        return new InicioDTO(nome, mes.toString(), indicadores, orcamentos.ultimos(LIMITE_ORCAMENTOS), compromissos,
                agora.atZone(FUSO).toOffsetDateTime());
    }

    private static CompromissoResumoDTO compromisso(AgendamentoDTO a) {
        LocalDate data = a.getData();
        OffsetDateTime dataHora = data.atTime(LocalTime.parse(a.getHora())).atZone(FUSO).toOffsetDateTime();
        return new CompromissoResumoDTO(a.getId(), a.getTipo().name(), a.getCliente().nome(), dataHora);
    }

    private static BigDecimal escala2(BigDecimal valor) {
        return (valor == null ? BigDecimal.ZERO : valor).setScale(2, RoundingMode.HALF_UP);
    }
}
