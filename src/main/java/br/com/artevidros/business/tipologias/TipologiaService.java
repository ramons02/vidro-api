package br.com.artevidros.business.tipologias;

import br.com.artevidros.core.exceptions.HttpException;
import br.com.artevidros.core.exceptions.NegocioException;
import br.com.artevidros.core.services.GenericService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class TipologiaService extends GenericService<TipologiaModel, TipologiaDTO, ITipologiaRepository>
        implements ITipologiaService {

    static final String MSG_NAO_ENCONTRADA = "Tipologia não encontrada.";

    private final TipologiaMapper mapper;

    public TipologiaService(ITipologiaRepository repository, TipologiaMapper mapper) {
        super(repository, "Tipologia");
        this.mapper = mapper;
    }

    @Override
    protected TipologiaDTO toDTO(TipologiaModel model) {
        return mapper.toDto(model);
    }

    /** A biblioteca só mostra tipologias ativas, qualquer que seja o parâmetro. */
    @Override
    public List<TipologiaDTO> listarTodos(boolean incluirInativos) {
        return repository.listarTodos().stream().map(this::toDTO).toList();
    }

    @Override
    public TipologiaDTO buscarPorId(Long id) {
        return repository.buscarPorId(id).filter(TipologiaModel::isAtivo).map(this::toDTO)
                .orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADA));
    }

    @Override
    public void toggleStatus(Long id) {
        throw new NegocioException("Tipologia não pode ser inativada por esta rota.");
    }

    @Override
    public void deletar(Long id) {
        throw new NegocioException("Tipologia da biblioteca não pode ser excluída.");
    }
}
