package br.com.artevidros.business.sincronizacao;

import br.com.artevidros.core.exceptions.BaseException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Service
public class SincronizacaoService implements ISincronizacaoService {

    static final int LIMITE_OPERACOES = 50;
    private static final int TAMANHO_MENSAGEM = 255;

    private final IOperacaoService operacoes;
    private final IOperacaoSincronizadaRepository repositorio;
    private final ConflitoResolver conflitos;
    private final RelogioSincronizacao relogio;
    private final TransactionTemplate transacao;
    private final ObjectMapper json;

    public SincronizacaoService(IOperacaoService operacoes, IOperacaoSincronizadaRepository repositorio,
            ConflitoResolver conflitos, RelogioSincronizacao relogio, PlatformTransactionManager gerenteTransacao,
            ObjectMapper json) {
        this.operacoes = operacoes;
        this.repositorio = repositorio;
        this.conflitos = conflitos;
        this.relogio = relogio;
        this.transacao = new TransactionTemplate(gerenteTransacao);
        this.json = json;
    }

    private record Validada(UUID chave, TipoOperacao tipo, OperacoesRequest.Operacao operacao) {}

    @Override
    public List<ResultadoOperacaoDTO> processar(OperacoesRequest pedido) {
        if (pedido == null || pedido.operacoes() == null || pedido.operacoes().size() > LIMITE_OPERACOES) {
            throw Entradas.invalido();
        }
        UUID dispositivo = Entradas.uuid(pedido.dispositivoId());
        if (dispositivo == null) {
            throw Entradas.invalido();
        }
        List<Validada> validadas = pedido.operacoes().stream().map(SincronizacaoService::validar).toList();
        List<ResultadoOperacaoDTO> resultados = new ArrayList<>();
        for (Validada v : validadas) {
            resultados.add(processarUma(dispositivo, v));
        }
        return resultados;
    }

    private static Validada validar(OperacoesRequest.Operacao op) {
        if (op == null || op.editadoEm() == null) {
            throw Entradas.invalido();
        }
        UUID chave = Entradas.uuid(op.chave());
        if (chave == null || op.tipo() == null) {
            throw Entradas.invalido();
        }
        try {
            return new Validada(chave, TipoOperacao.valueOf(op.tipo()), op);
        } catch (IllegalArgumentException e) {
            throw Entradas.invalido();
        }
    }

    /** Erro de negócio rejeita só esta operação; erro inesperado sobe (500) e o aparelho repete o lote com as mesmas chaves. */
    private ResultadoOperacaoDTO processarUma(UUID dispositivo, Validada v) {
        try {
            return transacao.execute(s -> aplicarOuRepetir(dispositivo, v));
        } catch (BaseException e) {
            return transacao.execute(s -> registrarRejeicao(dispositivo, v, e.getMessage()));
        }
    }

    private ResultadoOperacaoDTO aplicarOuRepetir(UUID dispositivo, Validada v) {
        repositorio.travarChave(v.chave());
        var existente = repositorio.buscarPorChave(v.chave());
        if (existente.isPresent()) {
            return lerResposta(existente.get().getResposta());
        }
        ResultadoOperacaoDTO r = operacoes.aplicar(v.chave(), v.tipo(), v.operacao());
        gravar(dispositivo, v, r);
        return r;
    }

    private ResultadoOperacaoDTO registrarRejeicao(UUID dispositivo, Validada v, String mensagem) {
        repositorio.travarChave(v.chave());
        var existente = repositorio.buscarPorChave(v.chave());
        if (existente.isPresent()) {
            return lerResposta(existente.get().getResposta());
        }
        ResultadoOperacaoDTO r = new ResultadoOperacaoDTO(v.chave(), ResultadoOperacao.REJEITADA, null, null, null, null,
                false, mensagem, null, null);
        gravar(dispositivo, v, r);
        return r;
    }

    private void gravar(UUID dispositivo, Validada v, ResultadoOperacaoDTO r) {
        OperacaoSincronizadaModel m = new OperacaoSincronizadaModel();
        m.setChave(v.chave());
        m.setDispositivoId(dispositivo);
        m.setTipo(v.tipo());
        m.setOrcamentoId(r.orcamentoId());
        m.setResultado(r.resultado());
        m.setMensagem(r.mensagem() == null || r.mensagem().length() <= TAMANHO_MENSAGEM ? r.mensagem()
                : r.mensagem().substring(0, TAMANHO_MENSAGEM));
        m.setEditadoEm(conflitos.limitar(v.operacao().editadoEm(), relogio.agora()));
        m.setResposta(json.writeValueAsString(r));
        repositorio.inserir(m);
    }

    private ResultadoOperacaoDTO lerResposta(String resposta) {
        try {
            return json.readValue(resposta, ResultadoOperacaoDTO.class);
        } catch (JacksonException e) {
            throw new IllegalStateException("Resposta guardada ilegível", e);
        }
    }
}
