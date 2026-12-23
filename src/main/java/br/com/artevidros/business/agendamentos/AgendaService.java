package br.com.artevidros.business.agendamentos;

import br.com.artevidros.business.agendamentos.IAgendamentoRepository.Filtro;
import br.com.artevidros.business.agendamentos.IAgendamentoRepository.Linha;
import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.exceptions.CamposInvalidosException;
import br.com.artevidros.core.exceptions.HttpException;
import br.com.artevidros.core.exceptions.NegocioException;
import br.com.artevidros.core.services.GenericService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Agenda de medições e instalações (HU-20): marcar, editar, cancelar e listar. */
@Service
public class AgendaService extends GenericService<AgendamentoModel, AgendamentoDTO, IAgendamentoRepository>
        implements IAgendaService {
    static final String MSG_NAO_ENCONTRADO = "Compromisso não encontrado.";
    static final String MSG_CANCELADO = "Compromisso cancelado não pode ser editado.";
    static final String MSG_PERIODO = "Período inválido.";
    static final String AVISO_CONFLITO = "Já existe compromisso neste horário.";
    private static final int LIMITE_PADRAO = 100;
    private static final int LIMITE_MAXIMO = 500;
    private static final int PROXIMOS_PADRAO = 3;
    private static final int PROXIMOS_MAXIMO = 20;

    private final AgendamentoMapper mapper;
    private final IAgendamentoValidation validation;
    private final RelogioAgenda relogio;

    public AgendaService(IAgendamentoRepository repository, AgendamentoMapper mapper,
            IAgendamentoValidation validation, RelogioAgenda relogio) {
        super(repository, "Compromisso");
        this.mapper = mapper;
        this.validation = validation;
        this.relogio = relogio;
    }

    @Override
    protected AgendamentoDTO toDTO(AgendamentoModel model) {
        return dtoDe(model.getId());
    }

    @Override
    public AgendamentoDTO buscarPorId(Long id) {
        return dtoDe(id);
    }

    @Override
    @Transactional
    public AgendamentoDTO criar(AgendamentoRequest req, Long usuarioId) {
        exigirValido(req);
        AgendamentoModel novo = mapper.toModel(req, usuarioId);
        validation.validarCliente(repository.clienteAtivo(novo.getClienteId()));
        validation.validarData(novo.getData(), null, relogio.hoje());
        validarOrcamento(novo);
        repository.salvar(novo);
        return comAviso(novo);
    }

    @Override
    @Transactional
    public AgendamentoDTO atualizar(Long id, AgendamentoRequest req) {
        AgendamentoModel m = repository.buscarPorId(id).filter(AgendamentoModel::isAtivo)
                .orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADO));
        if (m.getSituacao() == SituacaoAgendamento.CANCELADO) {
            throw new NegocioException(MSG_CANCELADO);
        }
        exigirValido(req);
        Long clienteAnterior = m.getClienteId();
        LocalDate dataAnterior = m.getData();
        mapper.aplicar(m, req);
        if (!m.getClienteId().equals(clienteAnterior)) {
            validation.validarCliente(repository.clienteAtivo(m.getClienteId()));
        }
        validation.validarData(m.getData(), dataAnterior, relogio.hoje());
        validarOrcamento(m);
        repository.atualizar(m);
        return comAviso(m);
    }

    @Override
    @Transactional
    public AgendamentoDTO cancelar(Long id) {
        AgendamentoModel m = repository.buscarPorId(id).filter(AgendamentoModel::isAtivo)
                .orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADO));
        if (m.getSituacao() == SituacaoAgendamento.AGENDADO) {
            repository.cancelar(id);
        }
        return dtoDe(id);
    }

    @Override
    public List<AgendamentoDTO> listar(LocalDate de, LocalDate ate, boolean incluirCancelados, Integer limite,
            Long orcamentoId) {
        LocalDate hoje = relogio.hoje();
        LocalDate inicio = de == null && orcamentoId == null ? hoje : de;
        if (inicio != null && ate != null && inicio.isAfter(ate)) {
            throw new CamposInvalidosException(MSG_PERIODO, List.of(new ErroCampo("de", MSG_PERIODO)));
        }
        int teto = limite == null || limite < 1 ? LIMITE_PADRAO : Math.min(limite, LIMITE_MAXIMO);
        return repository.listar(new Filtro(inicio, ate, incluirCancelados, orcamentoId, teto)).stream()
                .map(l -> mapper.toDto(l, hoje)).toList();
    }

    @Override
    public List<AgendamentoDTO> proximos(int limite) {
        int teto = limite < 1 ? PROXIMOS_PADRAO : Math.min(limite, PROXIMOS_MAXIMO);
        var agora = relogio.agora();
        LocalDate hoje = agora.toLocalDate();
        return repository.proximos(hoje, agora.toLocalTime().withSecond(0).withNano(0), teto).stream()
                .map(l -> mapper.toDto(l, hoje)).toList();
    }

    private void validarOrcamento(AgendamentoModel m) {
        if (m.getOrcamentoId() != null) {
            validation.validarOrcamento(m.getTipo(), m.getClienteId(), repository.orcamento(m.getOrcamentoId()).orElse(null));
        }
    }

    private AgendamentoDTO dtoDe(Long id) {
        Linha linha = repository.linhaPorId(id)
                .orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADO));
        return mapper.toDto(linha, relogio.hoje());
    }

    private AgendamentoDTO comAviso(AgendamentoModel m) {
        AgendamentoDTO dto = dtoDe(m.getId());
        if (repository.existeNoHorario(m.getData(), m.getHora(), m.getId())) {
            dto.setAvisos(List.of(AVISO_CONFLITO));
        }
        return dto;
    }

    private void exigirValido(AgendamentoRequest req) {
        List<ErroCampo> erros = validation.validarRequest(req);
        if (!erros.isEmpty()) {
            throw new CamposInvalidosException(erros.get(0).mensagem(), erros);
        }
    }
}
