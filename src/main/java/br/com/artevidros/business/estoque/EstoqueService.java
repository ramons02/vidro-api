package br.com.artevidros.business.estoque;

import br.com.artevidros.business.materiais.NormalizacaoMaterial;
import br.com.artevidros.business.materiais.UnidadeMaterial;
import br.com.artevidros.core.exceptions.HttpException;
import br.com.artevidros.core.services.GenericService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Estoque de materiais (HU-25). Não há baixa automática pelo plano de corte: a saída é lançada à mão. */
@Service
public class EstoqueService extends GenericService<EstoqueItemModel, EstoqueItemDTO, IEstoqueRepository>
        implements IEstoqueService {
    static final int TAMANHO_PADRAO = 50;
    static final int TAMANHO_MAX = 200;

    static final String MSG_NAO_ENCONTRADO = "Item de estoque não encontrado.";
    static final String MSG_MATERIAL_NAO_ENCONTRADO = "Material não encontrado.";
    static final String MSG_MATERIAL_INATIVO = "Material inativo não pode entrar no estoque.";
    static final String MSG_DUPLICADO = "Este material já está no estoque.";
    static final String MSG_ENTRADA_INATIVO = "Material inativo não aceita entrada.";
    static final String MSG_TIPO = "Informe o tipo do movimento.";

    private final EstoqueMapper mapper;
    private final IEstoqueValidation validation;

    public EstoqueService(IEstoqueRepository repository, EstoqueMapper mapper, IEstoqueValidation validation) {
        super(repository, "Item de estoque");
        this.mapper = mapper;
        this.validation = validation;
    }

    /** Baixo: mínimo maior que zero e quantidade menor ou igual ao mínimo. */
    public static boolean baixo(BigDecimal quantidade, BigDecimal minimo) {
        return minimo.signum() > 0 && quantidade.compareTo(minimo) <= 0;
    }

    @Override
    protected EstoqueItemDTO toDTO(EstoqueItemModel model) {
        return mapper.toDto(model);
    }

    @Override
    protected EstoqueItemModel buscarModelOuFalhar(Long id) {
        return repository.buscarPorId(id).orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADO));
    }

    @Override
    public List<EstoqueItemDTO> buscar(String busca, boolean somenteBaixos, boolean incluirInativos) {
        String termo = busca == null ? null : NormalizacaoMaterial.paraBusca(busca);
        return repository.buscar(termo, somenteBaixos, incluirInativos).stream().map(this::toDTO).toList();
    }

    @Override
    public ResumoEstoqueDTO resumo() {
        return new ResumoEstoqueDTO(repository.contarAtivos(), repository.contarBaixosAtivos());
    }

    @Override
    public EstoqueItemDTO adicionar(EstoqueItemRequest req) {
        if (req == null || req.materialId() == null) {
            throw new HttpException(HttpStatus.NOT_FOUND, MSG_MATERIAL_NAO_ENCONTRADO);
        }
        var material = repository.buscarMaterial(req.materialId())
                .orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_MATERIAL_NAO_ENCONTRADO));
        if (!material.ativo()) {
            throw new HttpException(HttpStatus.UNPROCESSABLE_CONTENT, MSG_MATERIAL_INATIVO);
        }
        if (repository.existePorMaterial(material.id())) {
            throw duplicado();
        }
        EstoqueItemModel novo = new EstoqueItemModel();
        novo.setMaterialId(material.id());
        novo.setUnidade(material.unidade());
        novo.setQuantidadeMinima(req.quantidadeMinima());
        validation.validar(novo);
        try {
            repository.salvar(novo);
        } catch (DuplicateKeyException e) {
            throw duplicado();
        }
        return toDTO(buscarModelOuFalhar(novo.getId()));
    }

    @Override
    public EstoqueItemDTO alterarMinimo(Long id, EstoqueItemRequest req) {
        EstoqueItemModel item = buscarModelOuFalhar(id);
        item.setQuantidadeMinima(req == null ? null : req.quantidadeMinima());
        validation.validar(item);
        repository.atualizarMinimo(id, item.getQuantidadeMinima());
        return toDTO(buscarModelOuFalhar(id));
    }

    @Override
    public EstoqueItemDTO registrarMovimento(Long itemId, MovimentoRequest req, Long usuarioId) {
        EstoqueItemModel item = buscarModelOuFalhar(itemId);
        if (!item.isAtivo()) {
            throw new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADO);
        }
        TipoMovimento tipo = tipo(req == null ? null : req.tipo());
        BigDecimal quantidade = validation.quantidade(req.quantidade(), item.getUnidade());
        var data = validation.data(req.dataMovimento());
        String observacao = req.observacao() == null || req.observacao().isBlank() ? null : req.observacao().trim();
        validation.observacao(observacao);
        if (tipo == TipoMovimento.ENTRADA && !item.isMaterialAtivo()) {
            throw new HttpException(HttpStatus.UNPROCESSABLE_CONTENT, MSG_ENTRADA_INATIVO);
        }
        if (repository.registrarMovimento(itemId, tipo, quantidade, data, observacao, usuarioId).isEmpty()) {
            BigDecimal disponivel = buscarModelOuFalhar(itemId).getQuantidade();
            throw new HttpException(HttpStatus.UNPROCESSABLE_CONTENT, "Saída maior que o estoque. Disponível: "
                    + formatar(disponivel) + " " + EstoqueMapper.rotulo(item.getUnidade()) + ".");
        }
        return toDTO(buscarModelOuFalhar(itemId));
    }

    @Override
    public List<MovimentoDTO> historico(Long itemId, int pagina, int tamanho) {
        buscarModelOuFalhar(itemId);
        int limite = tamanho < 1 ? TAMANHO_PADRAO : Math.min(tamanho, TAMANHO_MAX);
        int deslocamento = (Math.max(pagina, 1) - 1) * limite;
        return repository.listarMovimentos(itemId, limite, deslocamento).stream().map(mapper::toDto).toList();
    }

    @Override
    protected Map<String, String> mensagensDeDuplicidade() {
        return Map.of("uk_estoque_itens_material", MSG_DUPLICADO);
    }

    private static TipoMovimento tipo(String texto) {
        try {
            return TipoMovimento.valueOf(texto == null ? "" : texto.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new HttpException(HttpStatus.BAD_REQUEST, MSG_TIPO);
        }
    }

    private static HttpException duplicado() {
        return new HttpException(HttpStatus.CONFLICT, MSG_DUPLICADO);
    }

    /** Vírgula decimal e sem zeros à direita: {@code 3}, {@code 2,5}. */
    static String formatar(BigDecimal valor) {
        return valor.stripTrailingZeros().toPlainString().replace('.', ',');
    }
}
