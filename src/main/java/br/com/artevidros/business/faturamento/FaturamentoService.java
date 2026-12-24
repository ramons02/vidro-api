package br.com.artevidros.business.faturamento;

import br.com.artevidros.business.agendamentos.RelogioAgenda;
import br.com.artevidros.core.exceptions.HttpException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Acompanhamento do limite do MEI (HU-31). A descrição das vendas externas nunca vai para o log. */
@Service
public class FaturamentoService {
    static final String MSG_SEM_LIMITE = "Não há limite cadastrado para esse ano.";
    static final String MSG_NAO_ENCONTRADA = "Venda não encontrada.";

    private final IFaturamentoRepository repository;
    private final IFaturamentoConsulta consulta;
    private final FaturamentoValidation validation;
    private final RelogioAgenda relogio;

    public FaturamentoService(IFaturamentoRepository repository, IFaturamentoConsulta consulta,
            FaturamentoValidation validation, RelogioAgenda relogio) {
        this.repository = repository;
        this.consulta = consulta;
        this.validation = validation;
        this.relogio = relogio;
    }

    public FaturamentoDTO consultar(Integer ano) {
        int a = anoOuCorrente(ano);
        IFaturamentoRepository.LimiteAplicavel limite = repository.limiteAplicavel(a)
                .orElseThrow(() -> new HttpException(HttpStatus.UNPROCESSABLE_CONTENT, MSG_SEM_LIMITE));
        BigDecimal total = consulta.faturamento(LocalDate.of(a, 1, 1), LocalDate.of(a + 1, 1, 1));
        IFaturamentoConsulta.SemData sem = consulta.semDataConclusao();
        return CalculoFaturamento.calcular(a, total, limite.valor(), limite.anoDoLimite() == a ? null : limite.anoDoLimite(),
                sem.quantidade(), sem.valor());
    }

    public void salvarLimite(int ano, LimiteRequest req) {
        validation.ano(ano);
        repository.salvarLimite(ano, validation.limite(req == null ? null : req.valor()));
    }

    public List<VendaExternaDTO> listar(Integer ano) {
        int a = anoOuCorrente(ano);
        return repository.listarVendas(LocalDate.of(a, 1, 1), LocalDate.of(a + 1, 1, 1));
    }

    public VendaExternaDTO registrar(VendaExternaRequest req, long usuarioId) {
        VendaExternaRequest v = validation.venda(req, relogio.hoje());
        return buscar(repository.inserirVenda(v.data(), v.valor(), v.descricao(), usuarioId));
    }

    public VendaExternaDTO atualizar(long id, VendaExternaRequest req) {
        VendaExternaRequest v = validation.venda(req, relogio.hoje());
        if (!repository.atualizarVenda(id, v.data(), v.valor(), v.descricao())) {
            throw naoEncontrada();
        }
        return buscar(id);
    }

    public void excluir(long id) {
        if (!repository.excluirVenda(id)) {
            throw naoEncontrada();
        }
    }

    private VendaExternaDTO buscar(long id) {
        return repository.buscarVenda(id).orElseThrow(FaturamentoService::naoEncontrada);
    }

    private int anoOuCorrente(Integer ano) {
        return validation.ano(ano == null ? relogio.hoje().getYear() : ano);
    }

    private static HttpException naoEncontrada() {
        return new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADA);
    }
}
