package br.com.artevidros.business.fornecedores;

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
public class FornecedorService extends GenericService<FornecedorModel, FornecedorDTO, IFornecedorRepository>
        implements IFornecedorService {

    static final String MSG_NAO_ENCONTRADO = "Fornecedor não encontrado.";
    static final String MSG_EM_USO = "Fornecedor em uso. Deseja inativá-lo?";
    static final String MSG_NOME_REPETIDO = "Já existe um fornecedor com este nome.";
    static final String MSG_NOME_REPETIDO_REATIVAR = "Já existe um fornecedor ativo com este nome.";
    static final String MSG_INATIVO = "Fornecedor inativo não pode ser vinculado.";

    private final FornecedorMapper mapper;
    private final IFornecedorValidation validation;
    private final FornecedorUsoService usoService;

    public FornecedorService(IFornecedorRepository repository, FornecedorMapper mapper,
            IFornecedorValidation validation, FornecedorUsoService usoService) {
        super(repository, "Fornecedor");
        this.mapper = mapper;
        this.validation = validation;
        this.usoService = usoService;
    }

    @Override
    protected FornecedorDTO toDTO(FornecedorModel model) {
        return mapper.toDto(model);
    }

    @Override
    protected Map<String, String> mensagensDeDuplicidade() {
        return Map.of("uk_fornecedores_nome_ativo", MSG_NOME_REPETIDO);
    }

    @Override
    public List<FornecedorDTO> buscar(String busca, String categoria, boolean incluirInativos) {
        CategoriaFornecedor cat = null;
        if (categoria != null && !categoria.isBlank()) {
            cat = FornecedorValidation.categoria(categoria);
            if (cat == null) {
                throw new CamposInvalidosException("Escolha uma categoria válida.",
                        List.of(new ErroCampo("categoria", "Escolha uma categoria válida.")));
            }
        }
        return repository.buscar(NormalizacaoFornecedor.nome(busca), cat, incluirInativos).stream()
                .map(mapper::lista).toList();
    }

    @Override
    public List<FornecedorDTO> listarTodos(boolean incluirInativos) {
        return (incluirInativos ? repository.listarTodosIncluindoInativos() : repository.listarTodos()).stream()
                .map(mapper::lista).toList();
    }

    @Override
    public FornecedorDTO buscarPorId(Long id) {
        return toDTO(buscarOuNaoEncontrado(id));
    }

    @Override
    public FornecedorDTO cadastrar(FornecedorRequest req) {
        exigirValido(validation.validarRequest(req));
        FornecedorModel novo = mapper.toModel(req);
        validation.validar(novo);
        exigirNomeLivre(novo.getNome(), null, MSG_NOME_REPETIDO);
        return toDTO(executarComTratamentoDuplicidade(() -> repository.salvar(novo)));
    }

    @Override
    public FornecedorDTO atualizar(Long id, FornecedorRequest req) {
        FornecedorModel m = buscarOuNaoEncontrado(id);
        exigirValido(validation.validarRequest(req));
        mapper.aplicar(m, req);
        validation.validar(m);
        if (m.isAtivo()) {
            exigirNomeLivre(m.getNome(), id, MSG_NOME_REPETIDO);
        }
        executarComTratamentoDuplicidade(() -> repository.atualizar(m));
        FornecedorDTO dto = toDTO(buscarOuNaoEncontrado(id));
        dto.setDocumentosJaEmitidos(repository.contarDocumentosEmitidos(id));
        return dto;
    }

    @Override
    public void remover(Long id) {
        buscarOuNaoEncontrado(id);
        long usos = usoService.contar(id);
        if (usos > 0) {
            throw new HttpException(HttpStatus.CONFLICT, MSG_EM_USO, Map.of("podeInativar", true, "usos", usos));
        }
        repository.deletar(id);
    }

    /** O apagar genérico é lógico e sem checagem de uso; fornecedor tem remoção própria. */
    @Override
    public void deletar(Long id) {
        remover(id);
    }

    /** A rota genérica de alternar situação passa pelas mesmas regras de inativar e reativar. */
    @Override
    public void toggleStatus(Long id) {
        if (buscarOuNaoEncontrado(id).isAtivo()) {
            inativar(id);
        } else {
            reativar(id);
        }
    }

    @Override
    public FornecedorDTO inativar(Long id) {
        FornecedorModel m = buscarOuNaoEncontrado(id);
        if (m.isAtivo()) {
            repository.definirAtivo(id, false);
        }
        return toDTO(buscarOuNaoEncontrado(id));
    }

    @Override
    public FornecedorDTO reativar(Long id) {
        FornecedorModel m = buscarOuNaoEncontrado(id);
        if (!m.isAtivo()) {
            exigirNomeLivre(m.getNome(), id, MSG_NOME_REPETIDO_REATIVAR);
            executarComTratamentoDuplicidade(() -> repository.definirAtivo(id, true));
        }
        return toDTO(buscarOuNaoEncontrado(id));
    }

    @Override
    public List<FornecedorDTO> buscarAtivosPorCategoria(CategoriaFornecedor categoria) {
        return repository.buscar(null, categoria, false).stream().map(mapper::lista).toList();
    }

    @Override
    public long contarUsos(long id) {
        buscarOuNaoEncontrado(id);
        return usoService.contar(id);
    }

    @Override
    public void exigirAtivoParaVinculo(long id) {
        FornecedorModel m = repository.buscarPorId(id).orElseThrow(() -> new NegocioException(MSG_NAO_ENCONTRADO));
        if (!m.isAtivo()) {
            throw new NegocioException(MSG_INATIVO);
        }
    }

    private void exigirNomeLivre(String nome, Long ignorarId, String mensagem) {
        if (repository.existeNomeAtivo(nome, ignorarId)) {
            throw new NegocioException(mensagem);
        }
    }

    private FornecedorModel buscarOuNaoEncontrado(Long id) {
        return repository.buscarPorId(id).orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADO));
    }

    private static void exigirValido(List<ErroCampo> erros) {
        if (!erros.isEmpty()) {
            throw new CamposInvalidosException(erros.get(0).mensagem(), erros);
        }
    }
}
