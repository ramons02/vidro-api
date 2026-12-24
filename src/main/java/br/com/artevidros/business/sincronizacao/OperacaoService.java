package br.com.artevidros.business.sincronizacao;

import br.com.artevidros.business.clientes.ClienteRequest;
import br.com.artevidros.business.clientes.IClienteRepository;
import br.com.artevidros.business.clientes.IClienteService;
import br.com.artevidros.business.orcamentos.IOrcamentoService;
import br.com.artevidros.business.orcamentos.IOrcamentoService.EstadoSincronizacao;
import br.com.artevidros.business.orcamentos.OrcamentoDTO;
import br.com.artevidros.business.orcamentos.OrcamentoRequest;
import br.com.artevidros.business.orcamentos.StatusOrcamento;
import br.com.artevidros.core.exceptions.NegocioException;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Aplica cada tipo de operação reutilizando os serviços de clientes e de orçamentos: a numeração, o recálculo com
 * BigDecimal e a idempotência por {@code idLocal} continuam sendo deles.
 */
@Service
public class OperacaoService implements IOperacaoService {

    static final String MSG_SUBSTITUIU = "Esta alteração substituiu uma mais antiga feita em outro aparelho.";
    static final String MSG_RECALCULADO = "O valor foi recalculado com os preços atuais.";
    static final String MSG_DESCARTADA = "Este orçamento foi alterado em outro aparelho; foi mantida a alteração mais recente (%s).";
    static final String MSG_NAO_RASCUNHO = "Este orçamento já foi enviado e não pode mais ser editado.";
    static final String MSG_CLIENTE = "Cliente não encontrado.";
    static final String MSG_ORCAMENTO = "Orçamento não encontrado.";
    static final String MSG_DADOS = "Dados da operação inválidos.";
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private final IClienteService clientes;
    private final IClienteRepository clientesRepositorio;
    private final IOrcamentoService orcamentos;
    private final ConflitoResolver conflitos;
    private final RelogioSincronizacao relogio;
    private final ObjectMapper json;

    public OperacaoService(IClienteService clientes, IClienteRepository clientesRepositorio, IOrcamentoService orcamentos,
            ConflitoResolver conflitos, RelogioSincronizacao relogio, ObjectMapper json) {
        this.clientes = clientes;
        this.clientesRepositorio = clientesRepositorio;
        this.orcamentos = orcamentos;
        this.conflitos = conflitos;
        this.relogio = relogio;
        this.json = json;
    }

    @Override
    public ResultadoOperacaoDTO aplicar(UUID chave, TipoOperacao tipo, OperacoesRequest.Operacao op) {
        return switch (tipo) {
            case CRIAR_CLIENTE -> criarCliente(chave, op);
            case CRIAR_ORCAMENTO -> criarOrcamento(chave, op);
            case EDITAR_ORCAMENTO -> editarOrcamento(chave, op);
        };
    }

    private ResultadoOperacaoDTO criarCliente(UUID chave, OperacoesRequest.Operacao op) {
        ClienteRequest base = ler(op.dados(), ClienteRequest.class);
        String idLocal = primeiroPreenchido(op.idLocal(), base.idLocal(), chave.toString());
        var r = clientes.cadastrar(new ClienteRequest(base.nome(), base.telefone(), base.email(), base.endereco(),
                base.cidade(), idLocal, base.documento(), base.numero(), base.bairro(), base.uf(), base.cep()));
        return new ResultadoOperacaoDTO(chave, ResultadoOperacao.APLICADA, null, null, null, null, false, null, null,
                r.cliente().getId());
    }

    private ResultadoOperacaoDTO criarOrcamento(UUID chave, OperacoesRequest.Operacao op) {
        OrcamentoRequest base = ler(op.dados(), OrcamentoRequest.class);
        Long clienteId = resolverCliente(base.clienteId(), op.clienteIdLocal());
        String idLocal = primeiroPreenchido(op.idLocal(), base.idLocal(), chave.toString());
        var r = orcamentos.criar(new OrcamentoRequest(idLocal, clienteId, base.descricao(), base.percentualInstalacao(),
                base.validadeDias(), null, base.itens(), base.desconto(), base.formaPagamento(), base.solicitarNf()));
        if (r.criado()) {
            orcamentos.registrarEdicao(r.orcamento().id(), conflitos.limitar(op.editadoEm(), relogio.agora()));
        }
        return deOrcamento(chave, r.orcamento(), op, null, null);
    }

    private ResultadoOperacaoDTO editarOrcamento(UUID chave, OperacoesRequest.Operacao op) {
        OrcamentoRequest base = ler(op.dados(), OrcamentoRequest.class);
        Long clienteId = resolverCliente(base.clienteId(), op.clienteIdLocal());
        String idLocal = primeiroPreenchido(op.idLocal(), base.idLocal(), null);
        EstadoSincronizacao estado = orcamentos.travarParaSincronizacao(op.orcamentoId(), idLocal == null ? null
                : UUID.fromString(idLocal)).orElseThrow(() -> new NegocioException(MSG_ORCAMENTO));
        if (estado.status() != StatusOrcamento.RASCUNHO || estado.congelado()) {
            throw new NegocioException(MSG_NAO_RASCUNHO);
        }
        OffsetDateTime agora = relogio.agora();
        var decisao = conflitos.decidir(op.versaoBase(), estado.versao(), op.editadoEm(), estado.editadoEm(), agora);
        if (decisao == ConflitoResolver.Decisao.DESCARTAR) {
            OrcamentoDTO atual = orcamentos.buscarPorId(estado.id());
            String quando = FORMATO.format(estado.editadoEm().atZoneSameInstant(FUSO));
            return deOrcamento(chave, atual, op, ResultadoOperacao.DESCARTADA_POR_CONFLITO,
                    String.format(MSG_DESCARTADA, quando));
        }
        orcamentos.salvar(estado.id(), new OrcamentoRequest(null, clienteId, base.descricao(), base.percentualInstalacao(),
                base.validadeDias(), estado.versao(), base.itens(), base.desconto(), base.formaPagamento(), base.solicitarNf()));
        orcamentos.registrarEdicao(estado.id(), conflitos.limitar(op.editadoEm(), agora));
        OrcamentoDTO o = orcamentos.buscarPorId(estado.id());
        if (decisao == ConflitoResolver.Decisao.APLICAR_COM_AVISO) {
            return deOrcamento(chave, o, op, ResultadoOperacao.APLICADA_COM_AVISO, MSG_SUBSTITUIU);
        }
        return deOrcamento(chave, o, op, null, null);
    }

    /** Sem resultado informado: APLICADA, ou APLICADA_COM_AVISO quando o total recalculado difere da prévia do aparelho. */
    private static ResultadoOperacaoDTO deOrcamento(UUID chave, OrcamentoDTO o, OperacoesRequest.Operacao op,
            ResultadoOperacao resultado, String mensagem) {
        boolean mudou = totalMudou(op.valorTotalPrevia(), o.valorTotal());
        ResultadoOperacao r = resultado;
        String msg = mensagem;
        if (r == null) {
            r = mudou ? ResultadoOperacao.APLICADA_COM_AVISO : ResultadoOperacao.APLICADA;
            msg = mudou ? MSG_RECALCULADO : null;
        }
        return new ResultadoOperacaoDTO(chave, r, o.id(), o.numeroFormatado(), o.versao(), o.valorTotal(), mudou, msg, o,
                null);
    }

    private static boolean totalMudou(String previa, String total) {
        if (previa == null || previa.isBlank() || total == null) {
            return false;
        }
        try {
            return new BigDecimal(previa.trim()).compareTo(new BigDecimal(total)) != 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /** Cliente do rascunho: pelo {@code idLocal} (cliente criado na mesma fila) ou pelo id oficial. */
    private Long resolverCliente(Long clienteId, String clienteIdLocal) {
        if (clienteIdLocal != null && !clienteIdLocal.isBlank()) {
            UUID idLocal = lerUuid(clienteIdLocal);
            return clientesRepositorio.buscarPorIdLocal(idLocal).orElseThrow(() -> new NegocioException(MSG_CLIENTE))
                    .getId();
        }
        if (clienteId != null && clientesRepositorio.buscarPorId(clienteId).isEmpty()) {
            throw new NegocioException(MSG_CLIENTE);
        }
        return clienteId;
    }

    private <T> T ler(JsonNode dados, Class<T> tipo) {
        if (dados == null || dados.isNull()) {
            throw new NegocioException(MSG_DADOS);
        }
        try {
            return json.treeToValue(dados, tipo);
        } catch (JacksonException e) {
            throw new NegocioException(MSG_DADOS);
        }
    }

    private static UUID lerUuid(String texto) {
        try {
            return UUID.fromString(texto.trim());
        } catch (IllegalArgumentException e) {
            throw new NegocioException(MSG_DADOS);
        }
    }

    private static String primeiroPreenchido(String... valores) {
        for (String v : valores) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return null;
    }
}
