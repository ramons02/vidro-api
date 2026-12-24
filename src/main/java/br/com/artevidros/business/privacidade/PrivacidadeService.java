package br.com.artevidros.business.privacidade;

import br.com.artevidros.business.clientes.ClienteModel;
import br.com.artevidros.business.clientes.IClienteRepository;
import br.com.artevidros.business.fornecedores.FornecedorModel;
import br.com.artevidros.business.fornecedores.IFornecedorRepository;
import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.exceptions.CamposInvalidosException;
import br.com.artevidros.core.exceptions.HttpException;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PrivacidadeService implements IPrivacidadeService {
    static final String MSG_CADASTRO = "Cadastro não encontrado.";
    static final String MSG_CONFIRMACAO = "Digite ELIMINAR para confirmar.";
    private static final Set<String> TIPOS = Set.of("ACESSO", "CORRECAO", "ELIMINACAO");
    private static final Set<String> TITULARES = Set.of("CLIENTE", "FORNECEDOR", "USUARIO");

    private final IPrivacidadeRepository repository;
    private final ProtecaoDados protecao;
    private final IClienteRepository clientes;
    private final IFornecedorRepository fornecedores;
    private final Clock clock;
    private final int retencaoAnos;

    public PrivacidadeService(IPrivacidadeRepository repository, ProtecaoDados protecao, IClienteRepository clientes,
            IFornecedorRepository fornecedores, Clock clock,
            @Value("${arte-vidros.privacidade.retencao-fiscal-anos:5}") int retencaoAnos) {
        this.repository = repository;
        this.protecao = protecao;
        this.clientes = clientes;
        this.fornecedores = fornecedores;
        this.clock = clock;
        this.retencaoAnos = retencaoAnos;
    }

    @Override
    public SituacaoPrivacidadeDTO situacao() {
        ProtecaoDados.Situacao s = protecao.situacao();
        return new SituacaoPrivacidadeDTO(s.idChave(), s.valoresPorChave(), s.fase(), s.pendentesMigracao(),
                s.solicitacoesAbertas());
    }

    @Override
    public List<SolicitacaoDTO> solicitacoes() {
        return repository.listarSolicitacoes(LocalDate.now(clock));
    }

    @Override
    @Transactional
    public SolicitacaoDTO registrar(SolicitacaoRequest req, long usuarioId) {
        List<ErroCampo> erros = new ArrayList<>();
        if (req.tipo() == null || !TIPOS.contains(req.tipo())) {
            erros.add(new ErroCampo("tipo", "Escolha o tipo do pedido."));
        }
        if (req.titularTipo() == null || !TITULARES.contains(req.titularTipo())) {
            erros.add(new ErroCampo("titularTipo", "Escolha o tipo de titular."));
        }
        if (req.titularId() == null) {
            erros.add(new ErroCampo("titularId", "Informe o titular."));
        } else if ("CLIENTE".equals(req.titularTipo()) && !repository.clienteExiste(req.titularId())
                || "FORNECEDOR".equals(req.titularTipo()) && !repository.fornecedorExiste(req.titularId())) {
            erros.add(new ErroCampo("titularId", "Titular não encontrado."));
        }
        LocalDate recebida = data(req.recebidaEm());
        if (recebida == null || recebida.isAfter(LocalDate.now(clock))) {
            erros.add(new ErroCampo("recebidaEm", "Informe a data em que o pedido foi recebido."));
        }
        if (!erros.isEmpty()) {
            throw new CamposInvalidosException(erros.get(0).mensagem(), erros);
        }
        long id = repository.registrarSolicitacao(req.tipo(), req.titularTipo(), req.titularId(), recebida, usuarioId);
        return repository.listarSolicitacoes(LocalDate.now(clock)).stream().filter(s -> s.id() == id).findFirst().orElseThrow();
    }

    @Override
    @Transactional
    public Map<String, Object> dadosDoTitular(String tipo, long id) {
        Map<String, Object> dados = new LinkedHashMap<>();
        if (ehCliente(tipo)) {
            ClienteModel c = clientes.buscarPorId(id).orElseThrow(() -> naoEncontrado());
            Map<String, Object> cadastro = new LinkedHashMap<>();
            cadastro.put("id", c.getId());
            cadastro.put("nome", c.getNome());
            cadastro.put("telefone", c.getTelefone());
            cadastro.put("email", c.getEmail());
            cadastro.put("endereco", c.getEndereco());
            cadastro.put("numero", c.getNumero());
            cadastro.put("bairro", c.getBairro());
            cadastro.put("cidade", c.getCidade());
            cadastro.put("uf", c.getUf());
            cadastro.put("cep", c.getCep());
            cadastro.put("documento", c.getDocumento());
            cadastro.put("ativo", c.isAtivo());
            dados.put("cadastro", cadastro);
            dados.put("orcamentos", repository.orcamentosDoCliente(id));
            dados.put("agendamentos", repository.agendamentosDoCliente(id));
            dados.put("contratos", repository.contratosDoCliente(id));
            dados.put("recibos", repository.recibosDoCliente(id));
            dados.put("lancamentos", repository.lancamentosDoCliente(id));
            repository.atenderAbertas("ACESSO", "CLIENTE", id, "ATENDIDA", null);
        } else if (ehFornecedor(tipo)) {
            FornecedorModel f = fornecedores.buscarPorId(id).orElseThrow(() -> naoEncontrado());
            Map<String, Object> cadastro = new LinkedHashMap<>();
            cadastro.put("id", f.getId());
            cadastro.put("nome", f.getNome());
            cadastro.put("telefone", f.getTelefone());
            cadastro.put("whatsapp", f.getWhatsapp());
            cadastro.put("descricao", f.getDescricao());
            cadastro.put("prazoMedioDias", f.getPrazoMedioDias());
            cadastro.put("ativo", f.isAtivo());
            dados.put("cadastro", cadastro);
            dados.put("orcamentos", List.of());
            dados.put("agendamentos", List.of());
            dados.put("contratos", List.of());
            dados.put("recibos", List.of());
            dados.put("lancamentos", List.of());
            dados.put("materiais", repository.materiaisDoFornecedor(id));
            dados.put("enviosTempera", repository.enviosTemperaDoFornecedor(id));
            repository.atenderAbertas("ACESSO", "FORNECEDOR", id, "ATENDIDA", null);
        } else {
            throw naoEncontrado();
        }
        return dados;
    }

    @Override
    @Transactional
    public EliminacaoDTO eliminar(String tipo, long id, EliminacaoRequest req, long usuarioId) {
        if (!ehCliente(tipo) && !ehFornecedor(tipo)) {
            throw naoEncontrado();
        }
        List<ErroCampo> erros = new ArrayList<>();
        if (req == null || !"ELIMINAR".equals(req.confirmacao())) {
            erros.add(new ErroCampo("confirmacao", MSG_CONFIRMACAO));
        }
        LocalDate recebida = req == null ? null : data(req.recebidaEm());
        if (recebida == null || recebida.isAfter(LocalDate.now(clock))) {
            erros.add(new ErroCampo("recebidaEm", "Informe a data em que o pedido foi recebido."));
        }
        if (!erros.isEmpty()) {
            throw new CamposInvalidosException(erros.get(0).mensagem(), erros);
        }
        String titular = ehCliente(tipo) ? "CLIENTE" : "FORNECEDOR";
        if (!(ehCliente(tipo) ? repository.clienteExiste(id) : repository.fornecedorExiste(id))) {
            throw naoEncontrado();
        }
        EliminacaoDTO resultado = ehCliente(tipo) ? eliminarCliente(id) : eliminarFornecedor(id,
                Boolean.TRUE.equals(req.pessoaFisica()));
        if (repository.atenderAbertas("ELIMINACAO", titular, id, resultado.resultado(), resultado.reterAte()) == 0) {
            repository.registrarSolicitacao("ELIMINACAO", titular, id, recebida, usuarioId);
            repository.atenderAbertas("ELIMINACAO", titular, id, resultado.resultado(), resultado.reterAte());
        }
        return resultado;
    }

    /** Sem vínculo fiscal nem outro: apaga de vez. Com vínculo fiscal: anonimiza o contato e retém o documento. */
    private EliminacaoDTO eliminarCliente(long id) {
        boolean fiscal = repository.clienteTemVinculoFiscal(id);
        if (!fiscal && !repository.clienteTemOutroVinculo(id)) {
            repository.apagarCliente(id);
            return new EliminacaoDTO("ELIMINADO", null);
        }
        if (!fiscal) {
            repository.anonimizarCliente(id, true);
            return new EliminacaoDTO("ANONIMIZADO", null);
        }
        LocalDate ultima = repository.ultimaEmissaoFiscalDoCliente(id).orElse(LocalDate.now(clock));
        repository.anonimizarCliente(id, false);
        return new EliminacaoDTO("ANONIMIZADO", ultima.plusYears(retencaoAnos));
    }

    private EliminacaoDTO eliminarFornecedor(long id, boolean pessoaFisica) {
        if (!repository.fornecedorTemVinculo(id)) {
            repository.apagarFornecedor(id);
            return new EliminacaoDTO("ELIMINADO", null);
        }
        repository.anonimizarFornecedor(id, pessoaFisica);
        return new EliminacaoDTO("ANONIMIZADO", null);
    }

    @Override
    @Transactional
    public int concluirRetencoes() {
        List<long[]> vencidas = repository.retencoesVencidas(LocalDate.now(clock));
        for (long[] v : vencidas) {
            repository.anonimizarDocumentosDoCliente(v[1]);
            repository.concluirRetencao(v[0]);
        }
        return vencidas.size();
    }

    private static boolean ehCliente(String tipo) {
        return "clientes".equals(tipo);
    }

    private static boolean ehFornecedor(String tipo) {
        return "fornecedores".equals(tipo);
    }

    private static HttpException naoEncontrado() {
        return new HttpException(HttpStatus.NOT_FOUND, MSG_CADASTRO);
    }

    private static LocalDate data(String texto) {
        try {
            return texto == null || texto.isBlank() ? null : LocalDate.parse(texto.trim());
        } catch (DateTimeException e) {
            return null;
        }
    }
}
