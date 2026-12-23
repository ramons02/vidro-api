package br.com.artevidros.business.tipologias;

import br.com.artevidros.business.linhasaluminio.ILinhaAluminioRepository;
import br.com.artevidros.business.linhasaluminio.LinhaAluminioModel;
import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.exceptions.CamposInvalidosException;
import br.com.artevidros.core.exceptions.HttpException;
import br.com.artevidros.core.exceptions.NegocioException;
import br.com.artevidros.core.services.GenericService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class TipologiaService extends GenericService<TipologiaModel, TipologiaDTO, ITipologiaRepository>
        implements ITipologiaService {

    static final String MSG_NAO_ENCONTRADA = "Tipologia não encontrada.";
    static final String MSG_LINHA_INATIVA = "Escolha uma linha de alumínio ativa.";
    static final String MSG_NOME_REPETIDO = "Já existe uma tipologia com esse nome.";
    static final String MSG_BIBLIOTECA = "Tipologias da biblioteca não podem ser excluídas.";

    private final TipologiaMapper mapper;
    private final ITipologiaValidation validation;
    private final ILinhaAluminioRepository linhas;

    public TipologiaService(ITipologiaRepository repository, TipologiaMapper mapper,
            ITipologiaValidation validation, ILinhaAluminioRepository linhas) {
        super(repository, "Tipologia");
        this.mapper = mapper;
        this.validation = validation;
        this.linhas = linhas;
    }

    @Override
    protected TipologiaDTO toDTO(TipologiaModel model) {
        return mapper.toDto(model);
    }

    @Override
    protected Map<String, String> mensagensDeDuplicidade() {
        return Map.of("uk_tipologias_nome_ativo", MSG_NOME_REPETIDO);
    }

    /** A biblioteca só mostra tipologias ativas, qualquer que seja o parâmetro. */
    @Override
    public List<TipologiaDTO> listarTodos(boolean incluirInativos) {
        return repository.listarTodos().stream().map(this::toDTO).toList();
    }

    @Override
    public TipologiaDTO buscarPorId(Long id) {
        return toDTO(ativaOuNaoEncontrada(id));
    }

    @Override
    public TipologiaDTO cadastrar(TipologiaRequest req) {
        List<ErroCampo> erros = validation.validarRequest(req);
        if (!erros.isEmpty()) {
            throw new CamposInvalidosException(erros.get(0).mensagem(), erros);
        }
        TipologiaModel nova = montar(req);
        validation.validar(nova);
        TipologiaModel salva = executarComTratamentoDuplicidade(() -> repository.salvar(nova));
        return toDTO(ativaOuNaoEncontrada(salva.getId()));
    }

    /** Em vidro descarta os campos de alumínio; em alumínio exige linha ativa e copia da linha o que faltou. */
    private TipologiaModel montar(TipologiaRequest req) {
        TipologiaModel t = new TipologiaModel();
        t.setNome(NormalizacaoTipologia.nome(req.nome()));
        t.setCategoria(TipologiaValidation.categoria(req.categoria()));
        t.setModelo(TipologiaValidation.modelo(req.modelo()));
        t.setFolhas(req.folhas());
        t.setPropria(true);
        t.setAtivo(true);
        if (t.getCategoria() != CategoriaTipologia.ALUMINIO) {
            return t;
        }
        LinhaAluminioModel linha = linhas.buscarPorId(req.linhaAluminioId()).filter(LinhaAluminioModel::isAtivo)
                .orElseThrow(() -> new NegocioException(MSG_LINHA_INATIVA));
        t.setLinhaAluminioId(linha.getId());
        t.setTrespasseCm(medida(req.trespasseCm(), linha.getTrespasseCm()));
        t.setDescontoAlturaCm(medida(req.descontoAlturaCm(), linha.getDescontoAlturaCm()));
        t.setMeiaEsquadria(req.meiaEsquadria() == null ? Boolean.TRUE : req.meiaEsquadria());
        return t;
    }

    private static BigDecimal medida(String texto, BigDecimal daLinha) {
        if (texto == null || texto.isBlank()) {
            return daLinha.setScale(1);
        }
        return TipologiaValidation.ler(texto).setScale(1);
    }

    @Override
    public void excluir(Long id) {
        TipologiaModel t = ativaOuNaoEncontrada(id);
        if (!t.isPropria()) {
            throw new NegocioException(MSG_BIBLIOTECA);
        }
        repository.deletar(id);
    }

    @Override
    public void deletar(Long id) {
        excluir(id);
    }

    @Override
    public void toggleStatus(Long id) {
        throw new NegocioException("Tipologia não pode ser inativada por esta rota.");
    }

    private TipologiaModel ativaOuNaoEncontrada(Long id) {
        return repository.buscarPorId(id).filter(TipologiaModel::isAtivo)
                .orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADA));
    }
}
