package br.com.artevidros.business.linhasaluminio;

import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.exceptions.CamposInvalidosException;
import br.com.artevidros.core.exceptions.HttpException;
import br.com.artevidros.core.exceptions.NegocioException;
import br.com.artevidros.core.services.GenericService;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class LinhaAluminioService extends GenericService<LinhaAluminioModel, LinhaAluminioDTO, ILinhaAluminioRepository>
        implements ILinhaAluminioService {

    static final String MSG_NAO_ENCONTRADA = "Linha não encontrada.";

    private final LinhaAluminioMapper mapper;
    private final ILinhaAluminioValidation validation;

    public LinhaAluminioService(ILinhaAluminioRepository repository, LinhaAluminioMapper mapper,
            ILinhaAluminioValidation validation) {
        super(repository, "Linha");
        this.mapper = mapper;
        this.validation = validation;
    }

    @Override
    protected LinhaAluminioDTO toDTO(LinhaAluminioModel model) {
        return mapper.toDto(model);
    }

    @Override
    protected Map<String, String> mensagensDeDuplicidade() {
        return Map.of("uk_linhas_aluminio_nome", "Já existe uma linha com esse nome.");
    }

    @Override
    public List<LinhaAluminioDTO> listar(boolean somenteAtivas) {
        return listarTodos(!somenteAtivas);
    }

    @Override
    public LinhaAluminioDTO buscarPorId(Long id) {
        return mapper.toDto(buscarOuNaoEncontrada(id));
    }

    @Override
    public LinhaAluminioDTO cadastrar(LinhaAluminioRequest req) {
        exigirValido(validation.validarRequest(req));
        LinhaAluminioModel nova = new LinhaAluminioModel();
        mapper.aplicar(nova, req);
        validation.validar(nova);
        LinhaAluminioModel salva = executarComTratamentoDuplicidade(() -> repository.salvar(nova));
        return mapper.toDto(buscarOuNaoEncontrada(salva.getId()));
    }

    @Override
    public LinhaAluminioDTO atualizar(Long id, LinhaAluminioRequest req) {
        buscarOuNaoEncontrada(id);
        exigirValido(validation.validarRequest(req));
        LinhaAluminioModel l = buscarOuNaoEncontrada(id);
        mapper.aplicar(l, req);
        validation.validar(l);
        executarComTratamentoDuplicidade(() -> repository.atualizar(l));
        return mapper.toDto(buscarOuNaoEncontrada(id));
    }

    @Override
    public LinhaAluminioDTO alternarSituacao(Long id) {
        buscarOuNaoEncontrada(id);
        repository.toggleStatus(id);
        return mapper.toDto(buscarOuNaoEncontrada(id));
    }

    /** Linha nunca é excluída: só inativada. */
    @Override
    public void deletar(Long id) {
        throw new NegocioException("Linha não pode ser excluída; inative-a.");
    }

    @Override
    public void toggleStatus(Long id) {
        alternarSituacao(id);
    }

    private LinhaAluminioModel buscarOuNaoEncontrada(Long id) {
        return repository.buscarPorId(id).orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADA));
    }

    private static void exigirValido(List<ErroCampo> erros) {
        if (!erros.isEmpty()) {
            throw new CamposInvalidosException(erros.get(0).mensagem(), erros);
        }
    }
}
