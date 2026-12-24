package br.com.artevidros.business.materiais;

import br.com.artevidros.business.fornecedores.IFornecedorService;
import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.exceptions.CamposInvalidosException;
import br.com.artevidros.core.exceptions.HttpException;
import br.com.artevidros.core.exceptions.NegocioException;
import br.com.artevidros.core.services.GenericService;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class MaterialService extends GenericService<MaterialModel, MaterialDTO, IMaterialRepository>
        implements IMaterialService {

    static final String MSG_NAO_ENCONTRADO = "Material não encontrado.";
    static final String MSG_EM_USO = "Este material está em uso e não pode ser removido. Você pode inativá-lo.";
    static final String MSG_EDICAO_EM_USO = "Material em uso: só o nome e o preço podem ser alterados.";

    private final MaterialMapper mapper;
    private final IMaterialValidation validation;
    private final List<VinculoMaterialVerificador> verificadores;
    private final IFornecedorService fornecedores;

    public MaterialService(IMaterialRepository repository, MaterialMapper mapper, IMaterialValidation validation,
            List<VinculoMaterialVerificador> verificadores, IFornecedorService fornecedores) {
        super(repository, "Material");
        this.mapper = mapper;
        this.validation = validation;
        this.verificadores = verificadores;
        this.fornecedores = fornecedores;
    }

    @Override
    protected MaterialDTO toDTO(MaterialModel model) {
        return mapper.toDto(model, emUso(model.getId()));
    }

    @Override
    protected Map<String, String> mensagensDeDuplicidade() {
        return Map.of("uk_materiais_nome_busca", "Já existe um material com esse nome, talvez inativo.");
    }

    @Override
    public List<MaterialDTO> buscar(String busca, String categoria, boolean incluirInativos) {
        CategoriaMaterial cat = null;
        if (categoria != null && !categoria.isBlank()) {
            cat = MaterialValidation.categoria(categoria);
            if (cat == null) {
                throw new CamposInvalidosException("Escolha a categoria.",
                        List.of(new ErroCampo("categoria", "Escolha a categoria.")));
            }
        }
        return repository.buscar(NormalizacaoMaterial.paraBusca(busca), cat, incluirInativos).stream()
                .map(this::toDTO).toList();
    }

    @Override
    public MaterialDTO buscarPorId(Long id) {
        return toDTO(buscarOuNaoEncontrado(id));
    }

    @Override
    public MaterialDTO cadastrar(MaterialRequest req) {
        exigirValido(validation.validarRequest(req));
        MaterialModel novo = mapper.toModel(req);
        validation.validar(novo);
        if (novo.getFornecedorId() != null) {
            fornecedores.exigirAtivoParaVinculo(novo.getFornecedorId());
        }
        MaterialModel salvo = executarComTratamentoDuplicidade(() -> repository.salvar(novo));
        return mapper.toDto(buscarOuNaoEncontrado(salvo.getId()), false);
    }

    @Override
    public MaterialDTO atualizar(Long id, MaterialRequest req) {
        MaterialModel m = buscarOuNaoEncontrado(id);
        exigirValido(validation.validarRequest(req));
        CategoriaMaterial categoria = m.getCategoria();
        UnidadeMaterial unidade = m.getUnidade();
        var precoAnterior = m.getPreco();
        Long fornecedorAnterior = m.getFornecedorId();
        mapper.aplicar(m, req);
        validation.validar(m);
        // só um novo vínculo exige fornecedor ativo; o vínculo antigo com fornecedor inativo permanece
        if (m.getFornecedorId() != null && !m.getFornecedorId().equals(fornecedorAnterior)) {
            fornecedores.exigirAtivoParaVinculo(m.getFornecedorId());
        }
        boolean emUso = emUso(id);
        if (emUso && (m.getCategoria() != categoria || m.getUnidade() != unidade)) {
            throw new NegocioException(MSG_EDICAO_EM_USO);
        }
        if (m.getPreco().compareTo(precoAnterior) != 0) {
            m.setPrecoAtualizadoEm(OffsetDateTime.now());
        }
        executarComTratamentoDuplicidade(() -> repository.atualizar(m));
        return mapper.toDto(buscarOuNaoEncontrado(id), emUso);
    }

    @Override
    public MaterialDTO inativar(Long id) {
        return definirAtivo(id, false);
    }

    @Override
    public MaterialDTO reativar(Long id) {
        return definirAtivo(id, true);
    }

    private MaterialDTO definirAtivo(Long id, boolean ativo) {
        MaterialModel m = buscarOuNaoEncontrado(id);
        repository.definirAtivo(id, ativo);
        m.setAtivo(ativo);
        return toDTO(m);
    }

    @Override
    public void remover(Long id) {
        buscarOuNaoEncontrado(id);
        if (emUso(id)) {
            throw emUsoConflito();
        }
        try {
            repository.apagar(id);
        } catch (DataIntegrityViolationException e) {
            // chave estrangeira de um módulo posterior: tratada como uso
            throw emUsoConflito();
        }
    }

    /** O apagar genérico é lógico; material tem remoção própria (definitiva) e inativação. */
    @Override
    public void deletar(Long id) {
        remover(id);
    }

    private boolean emUso(Long id) {
        return verificadores.stream().anyMatch(v -> v.emUso(id));
    }

    private MaterialModel buscarOuNaoEncontrado(Long id) {
        return repository.buscarPorId(id).orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADO));
    }

    private static HttpException emUsoConflito() {
        return new HttpException(HttpStatus.CONFLICT, MSG_EM_USO, Map.of("podeInativar", true));
    }

    private static void exigirValido(List<ErroCampo> erros) {
        if (!erros.isEmpty()) {
            throw new CamposInvalidosException(erros.get(0).mensagem(), erros);
        }
    }
}
