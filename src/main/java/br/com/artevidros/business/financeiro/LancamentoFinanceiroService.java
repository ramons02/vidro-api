package br.com.artevidros.business.financeiro;

import br.com.artevidros.business.financeiro.IObraFinanceiraRepository.ObraFinanceira;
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

/** Lançamentos de receita e despesa por obra (HU-19): criar, editar, receber parcela, excluir e gerar parcelas. */
@Service
public class LancamentoFinanceiroService
        extends GenericService<LancamentoFinanceiroModel, LancamentoFinanceiroDTO, ILancamentoFinanceiroRepository>
        implements ILancamentoFinanceiroService {
    static final String MSG_NAO_ENCONTRADO = "Lançamento não encontrado.";
    static final String MSG_OBRA_NAO_APROVADA = "O lançamento só vale para obra com orçamento Aprovado.";
    static final String MSG_PERCENTUAL = "O percentual da entrada deve ficar entre 1 e 99.";
    static final String MSG_JA_TEM_RECEITA = "Esta obra já tem receitas lançadas.";
    static final String AVISO_ACIMA = "Receitas acima do valor da obra.";
    private static final int PERCENTUAL_PADRAO = 50;

    private final LancamentoFinanceiroMapper mapper;
    private final ILancamentoFinanceiroValidation validation;
    private final IObraFinanceiraRepository obras;

    public LancamentoFinanceiroService(ILancamentoFinanceiroRepository repository, LancamentoFinanceiroMapper mapper,
            ILancamentoFinanceiroValidation validation, IObraFinanceiraRepository obras) {
        super(repository, "Lançamento");
        this.mapper = mapper;
        this.validation = validation;
        this.obras = obras;
    }

    @Override
    protected LancamentoFinanceiroDTO toDTO(LancamentoFinanceiroModel model) {
        return mapper.toDto(model);
    }

    @Override
    @Transactional
    public LancamentoFinanceiroDTO criar(LancamentoRequest req, Long usuarioId) {
        exigirValido(req);
        LancamentoFinanceiroModel novo = mapper.toModel(req, usuarioId);
        ObraFinanceira obra = exigirObra(novo.getOrcamentoId());
        validation.validar(novo, DataEmpresa.hoje());
        repository.salvar(novo);
        return comAvisos(novo, obra);
    }

    @Override
    @Transactional
    public LancamentoFinanceiroDTO atualizar(Long id, LancamentoRequest req) {
        LancamentoFinanceiroModel m = repository.buscarPorId(id).filter(LancamentoFinanceiroModel::isAtivo)
                .orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADO));
        exigirValido(req);
        mapper.aplicar(m, req);
        ObraFinanceira obra = exigirObra(m.getOrcamentoId());
        validation.validar(m, DataEmpresa.hoje());
        repository.atualizar(m);
        return comAvisos(m, obra);
    }

    @Override
    @Transactional
    public void excluir(Long id) {
        LancamentoFinanceiroModel m = repository.buscarPorId(id)
                .orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADO));
        if (m.isAtivo()) {
            repository.deletar(id);
        }
    }

    @Override
    @Transactional
    public List<LancamentoFinanceiroDTO> gerarParcelas(ParcelasPadraoRequest req, Long usuarioId) {
        if (req == null || req.orcamentoId() == null) {
            throw campo("orcamentoId", "Informe a obra.");
        }
        int percentual = req.percentualEntrada() == null ? PERCENTUAL_PADRAO : req.percentualEntrada();
        if (percentual < 1 || percentual > 99) {
            throw campo("percentualEntrada", MSG_PERCENTUAL);
        }
        if (req.vencimentoEntrada() == null) {
            throw campo("vencimentoEntrada", "Informe o vencimento da entrada.");
        }
        if (req.vencimentoSaldo() == null) {
            throw campo("vencimentoSaldo", "Informe o vencimento do restante.");
        }
        ObraFinanceira obra = exigirObra(req.orcamentoId());
        if (repository.existeReceitaAtiva(obra.orcamentoId())) {
            throw new NegocioException(MSG_JA_TEM_RECEITA);
        }
        ResumoFinanceiroCalculator.Parcelas parcelas = ResumoFinanceiroCalculator.parcelasPadrao(obra.valorTotal(), percentual);
        LancamentoFinanceiroModel entrada = parcela(obra, usuarioId, parcelas.entrada(), req.vencimentoEntrada(), "Entrada");
        LancamentoFinanceiroModel restante = parcela(obra, usuarioId, parcelas.restante(), req.vencimentoSaldo(), "Restante");
        return List.of(mapper.toDto(repository.salvar(entrada)), mapper.toDto(repository.salvar(restante)));
    }

    private static LancamentoFinanceiroModel parcela(ObraFinanceira obra, Long usuarioId, java.math.BigDecimal valor,
            LocalDate vencimento, String descricao) {
        if (valor.signum() <= 0) {
            throw new NegocioException("O valor da obra é pequeno demais para dividir em parcelas.");
        }
        LancamentoFinanceiroModel m = new LancamentoFinanceiroModel();
        m.setOrcamentoId(obra.orcamentoId());
        m.setTipo(TipoLancamento.RECEITA);
        m.setSituacao(SituacaoLancamento.PREVISTO);
        m.setVencimento(vencimento);
        m.setValor(valor);
        m.setDescricao(descricao);
        m.setUsuarioId(usuarioId);
        return m;
    }

    /** Trava a obra para serializar lançamentos simultâneos e confere que é um orçamento Aprovado. */
    private ObraFinanceira exigirObra(Long orcamentoId) {
        return obras.buscarAprovada(orcamentoId, true).orElseThrow(() -> new NegocioException(MSG_OBRA_NAO_APROVADA));
    }

    private LancamentoFinanceiroDTO comAvisos(LancamentoFinanceiroModel m, ObraFinanceira obra) {
        LancamentoFinanceiroDTO dto = mapper.toDto(m);
        boolean receitaRealizada = m.getTipo() == TipoLancamento.RECEITA && m.getSituacao() == SituacaoLancamento.REALIZADO;
        if (receitaRealizada && repository.receitaRealizadaDaObra(obra.orcamentoId()).compareTo(obra.valorTotal()) > 0) {
            dto.setAvisos(List.of(AVISO_ACIMA));
        }
        return dto;
    }

    private void exigirValido(LancamentoRequest req) {
        List<ErroCampo> erros = validation.validarRequest(req);
        if (!erros.isEmpty()) {
            throw new CamposInvalidosException(erros.get(0).mensagem(), erros);
        }
    }

    private static CamposInvalidosException campo(String campo, String mensagem) {
        return new CamposInvalidosException(mensagem, List.of(new ErroCampo(campo, mensagem)));
    }
}
