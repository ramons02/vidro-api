package br.com.artevidros.business.clientes;

import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.exceptions.CamposInvalidosException;
import br.com.artevidros.core.exceptions.HttpException;
import br.com.artevidros.core.seguranca.CifradorCampo;
import br.com.artevidros.core.services.GenericService;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class ClienteService extends GenericService<ClienteModel, ClienteDTO, IClienteRepository>
        implements IClienteService {

    static final String MSG_NAO_ENCONTRADO = "Cliente não encontrado.";
    static final String MSG_COM_VINCULO =
            "Este cliente tem orçamentos ou obras e não pode ser removido. Você pode desativá-lo.";

    private final ClienteMapper mapper;
    private final CifradorCampo cifrador;
    private final IClienteValidation validation;
    private final List<VinculoClienteVerificador> verificadores;
    private final List<HistoricoClienteFonte> fontes;

    public ClienteService(IClienteRepository repository, ClienteMapper mapper, IClienteValidation validation,
            List<VinculoClienteVerificador> verificadores, List<HistoricoClienteFonte> fontes, CifradorCampo cifrador) {
        super(repository, "Cliente");
        this.mapper = mapper;
        this.validation = validation;
        this.verificadores = verificadores;
        this.fontes = fontes;
        this.cifrador = cifrador;
    }

    @Override
    protected ClienteDTO toDTO(ClienteModel model) {
        return mapper.resumo(model);
    }

    @Override
    public List<ClienteDTO> buscar(String busca, boolean incluirDesativados) {
        String termo = NormalizacaoCliente.paraBusca(busca);
        String digitos = NormalizacaoCliente.digitosDaBusca(busca);
        String email = busca != null && busca.contains("@") ? NormalizacaoCliente.email(busca) : null;
        String doc = DocumentoFiscal.normalizar(busca);
        List<String> indicesDocumento = doc != null && DocumentoFiscal.valido(doc)
                ? cifrador.indices(ClienteRepositoryImpl.CONTEXTO_DOCUMENTO, doc) : List.of();
        return repository.buscar(termo, cifrador.indices(ClienteRepositoryImpl.CONTEXTO_TELEFONE, digitos),
                cifrador.indices(ClienteRepositoryImpl.CONTEXTO_EMAIL, email), indicesDocumento, incluirDesativados)
                .stream().map(mapper::resumo).toList();
    }

    @Override
    public String documento(Long id) {
        String documento = buscarOuNaoEncontrado(id).getDocumento();
        return documento == null ? "" : documento;
    }

    @Override
    public ClienteDTO buscarPorId(Long id) {
        return mapper.toDto(buscarOuNaoEncontrado(id));
    }

    @Override
    public ResultadoCadastro cadastrar(ClienteRequest req) {
        exigirValido(validation.validarRequest(req, true));
        ClienteModel novo = mapper.toModel(req);
        validation.validar(novo);
        if (novo.getIdLocal() != null) {
            var existente = repository.buscarPorIdLocal(novo.getIdLocal());
            if (existente.isPresent()) {
                return new ResultadoCadastro(mapper.toDto(existente.get()), false);
            }
        }
        try {
            return new ResultadoCadastro(mapper.toDto(repository.salvar(novo)), true);
        } catch (DuplicateKeyException e) {
            // reenvio simultâneo com o mesmo idLocal: vale o primeiro
            return repository.buscarPorIdLocal(novo.getIdLocal())
                    .map(c -> new ResultadoCadastro(mapper.toDto(c), false))
                    .orElseThrow(() -> e);
        }
    }

    @Override
    public ClienteDTO atualizar(Long id, ClienteRequest req) {
        ClienteModel c = buscarOuNaoEncontrado(id);
        exigirValido(validation.validarRequest(req, false));
        mapper.aplicar(c, req);
        validation.validar(c);
        repository.atualizar(c);
        ClienteDTO dto = mapper.toDto(c);
        dto.setDocumentosJaEmitidos(repository.contarDocumentosEmitidos(id));
        return dto;
    }

    @Override
    public ClienteDTO desativar(Long id) {
        return definirAtivo(id, false);
    }

    @Override
    public ClienteDTO reativar(Long id) {
        return definirAtivo(id, true);
    }

    private ClienteDTO definirAtivo(Long id, boolean ativo) {
        ClienteModel c = buscarOuNaoEncontrado(id);
        repository.definirAtivo(id, ativo);
        c.setAtivo(ativo);
        return mapper.toDto(c);
    }

    @Override
    public void remover(Long id) {
        buscarOuNaoEncontrado(id);
        if (verificadores.stream().anyMatch(v -> v.possuiVinculo(id))) {
            throw comVinculo();
        }
        try {
            repository.apagar(id);
        } catch (DataIntegrityViolationException e) {
            // chave estrangeira de um módulo posterior: tratada como vínculo
            throw comVinculo();
        }
    }

    /** O apagar genérico é lógico; cliente tem remoção própria (definitiva) e desativação. */
    @Override
    public void deletar(Long id) {
        remover(id);
    }

    @Override
    public List<HistoricoItemDTO> historico(Long id) {
        buscarOuNaoEncontrado(id);
        return fontes.stream()
                .flatMap(f -> f.itens(id).stream())
                .sorted(Comparator.comparing(HistoricoItemDTO::data,
                        Comparator.nullsLast(Comparator.<OffsetDateTime>reverseOrder())))
                .toList();
    }

    private ClienteModel buscarOuNaoEncontrado(Long id) {
        return repository.buscarPorId(id).orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADO));
    }

    private static HttpException comVinculo() {
        return new HttpException(HttpStatus.CONFLICT, MSG_COM_VINCULO, Map.of("podeDesativar", true));
    }

    private static void exigirValido(List<ErroCampo> erros) {
        if (!erros.isEmpty()) {
            throw new CamposInvalidosException(erros.get(0).mensagem(), erros);
        }
    }
}
