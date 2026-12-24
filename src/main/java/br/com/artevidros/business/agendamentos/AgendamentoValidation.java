package br.com.artevidros.business.agendamentos;

import br.com.artevidros.business.agendamentos.IAgendamentoRepository.OrcamentoRef;
import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.exceptions.NegocioException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class AgendamentoValidation implements IAgendamentoValidation {
    static final String MSG_OBRIGATORIOS = "Informe o tipo, o cliente, a data, a hora e o endereço.";
    static final String MSG_HORA = "Informe uma hora válida.";
    static final String MSG_ENDERECO = "O endereço deve ter até 200 caracteres.";
    static final String MSG_OBSERVACAO = "A observação deve ter até 200 caracteres.";
    static final String MSG_DATA = "A data não pode ser anterior a hoje.";
    static final String MSG_CLIENTE = "Cliente não encontrado ou inativo.";
    static final String MSG_OUTRO_CLIENTE = "O orçamento não é deste cliente.";
    static final String MSG_ORCAMENTO_INEXISTENTE = "Orçamento não encontrado.";
    static final String MSG_INSTALACAO = "Instalação só pode ser ligada a orçamento Aprovado.";
    private static final int LIMITE_TEXTO = 200;

    /** Tipo informado ou nulo quando ausente ou desconhecido. */
    static TipoAgendamento tipo(String texto) {
        if (texto == null) {
            return null;
        }
        try {
            return TipoAgendamento.valueOf(texto.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Hora no formato HH:mm entre 00:00 e 23:59; nula quando ausente ou inválida. */
    static LocalTime hora(String texto) {
        if (texto == null || !texto.trim().matches("([01]\\d|2[0-3]):[0-5]\\d")) {
            return null;
        }
        return LocalTime.parse(texto.trim());
    }

    @Override
    public List<ErroCampo> validarRequest(AgendamentoRequest req) {
        List<ErroCampo> erros = new ArrayList<>();
        if (req == null) {
            erros.add(new ErroCampo("tipo", MSG_OBRIGATORIOS));
            return erros;
        }
        if (tipo(req.tipo()) == null) {
            erros.add(new ErroCampo("tipo", MSG_OBRIGATORIOS));
        }
        if (req.clienteId() == null) {
            erros.add(new ErroCampo("clienteId", MSG_OBRIGATORIOS));
        }
        if (req.data() == null) {
            erros.add(new ErroCampo("data", MSG_OBRIGATORIOS));
        }
        if (req.hora() == null || req.hora().isBlank()) {
            erros.add(new ErroCampo("hora", MSG_OBRIGATORIOS));
        } else if (hora(req.hora()) == null) {
            erros.add(new ErroCampo("hora", MSG_HORA));
        }
        if (req.endereco() == null || req.endereco().isBlank()) {
            erros.add(new ErroCampo("endereco", MSG_OBRIGATORIOS));
        } else if (req.endereco().trim().length() > LIMITE_TEXTO) {
            erros.add(new ErroCampo("endereco", MSG_ENDERECO));
        }
        if (req.observacao() != null && req.observacao().trim().length() > LIMITE_TEXTO) {
            erros.add(new ErroCampo("observacao", MSG_OBSERVACAO));
        }
        return erros;
    }

    @Override
    public void validarData(LocalDate data, LocalDate dataAtual, LocalDate hoje) {
        boolean mudou = dataAtual == null || !dataAtual.equals(data);
        if (mudou && data.isBefore(hoje)) {
            throw new NegocioException(MSG_DATA);
        }
    }

    @Override
    public void validarCliente(boolean ativo) {
        if (!ativo) {
            throw new NegocioException(MSG_CLIENTE);
        }
    }

    @Override
    public void validarOrcamento(TipoAgendamento tipo, long clienteId, OrcamentoRef orcamento) {
        if (orcamento == null) {
            throw new NegocioException(MSG_ORCAMENTO_INEXISTENTE);
        }
        if (orcamento.clienteId() != clienteId) {
            throw new NegocioException(MSG_OUTRO_CLIENTE);
        }
        if (tipo == TipoAgendamento.INSTALACAO && !"APROVADO".equals(orcamento.status())) {
            throw new NegocioException(MSG_INSTALACAO);
        }
    }
}
