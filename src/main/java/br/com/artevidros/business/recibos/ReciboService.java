package br.com.artevidros.business.recibos;

import br.com.artevidros.business.contratos.EntradaRestante;
import br.com.artevidros.business.contratos.IContratoRepository;
import br.com.artevidros.business.contratos.fonte.OrcamentoDocumentoConsulta;
import br.com.artevidros.business.contratos.fonte.OrcamentoDocumentoConsulta.Dados;
import br.com.artevidros.business.orcamentos.StatusOrcamento;
import br.com.artevidros.business.propostas.TelefoneWhatsapp;
import br.com.artevidros.core.exceptions.HttpException;
import br.com.artevidros.core.services.GenericService;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Recibos (HU-27): número sequencial, soma dos ativos limitada ao valor do orçamento sob trava por orçamento,
 * cancelamento por exclusão lógica. Nada de dado pessoal vai para o log.
 */
@Service
public class ReciboService extends GenericService<ReciboModel, ReciboDTO, IReciboRepository> implements IReciboService {
    static final String MSG_NAO_APROVADO = "Contrato e recibo só podem ser gerados para orçamento aprovado.";
    static final String MSG_ORCAMENTO = "Orçamento não encontrado.";
    static final String MSG_SOMA = "A soma dos recibos não pode passar do valor do orçamento.";
    static final String MSG_CANCELADO = "Recibo cancelado não gera PDF.";
    static final String MSG_NAO_ENCONTRADO = "Recibo não encontrado.";
    private static final BigDecimal CINQUENTA = new BigDecimal("50");
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private final IReciboValidation validation;
    private final OrcamentoDocumentoConsulta orcamentos;
    private final IContratoRepository contratos;
    private final ReciboPdfService pdf;

    public ReciboService(IReciboRepository repository, IReciboValidation validation,
            OrcamentoDocumentoConsulta orcamentos, IContratoRepository contratos, ReciboPdfService pdf) {
        super(repository, "Recibo");
        this.validation = validation;
        this.orcamentos = orcamentos;
        this.contratos = contratos;
        this.pdf = pdf;
    }

    @Override
    protected ReciboDTO toDTO(ReciboModel m) {
        return dto(m, null);
    }

    @Override
    protected ReciboModel buscarModelOuFalhar(Long id) {
        return repository.buscarPorId(id).orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADO));
    }

    @Override
    @Transactional
    public ReciboDTO gerar(ReciboRequest req, long usuarioId) {
        if (req == null) {
            throw new HttpException(HttpStatus.NOT_FOUND, MSG_ORCAMENTO);
        }
        BigDecimal valor = validation.valor(req.valor());
        String referencia = validation.referencia(req.referencia());
        LocalDate data = validation.data(req.dataRecebimento(), LocalDate.now(FUSO));
        if (req.orcamentoId() == null) {
            throw new HttpException(HttpStatus.NOT_FOUND, MSG_ORCAMENTO);
        }
        repository.travarOrcamento(req.orcamentoId());
        Dados o = orcamento(req.orcamentoId());
        if (o.status() != StatusOrcamento.APROVADO) {
            throw new HttpException(HttpStatus.UNPROCESSABLE_CONTENT, MSG_NAO_APROVADO);
        }
        exigirDentroDoLimite(o, valor);
        ReciboModel r = new ReciboModel();
        r.setOrcamentoId(o.orcamentoId());
        r.setNumeroOrcamento(o.numero());
        r.setClienteNome(o.clienteNome());
        r.setValor(valor);
        r.setReferencia(referencia);
        r.setDataRecebimento(data);
        r.setUsuarioId(usuarioId);
        long id = repository.inserir(r);
        return dto(repository.buscarPorId(id).orElseThrow(), o.telefone());
    }

    @Override
    public ResumoRecibosDTO resumo(long orcamentoId) {
        Dados o = orcamento(orcamentoId);
        List<ReciboModel> todos = repository.listarPorOrcamento(orcamentoId);
        BigDecimal soma = repository.somaAtivos(orcamentoId);
        BigDecimal saldo = o.valorTotal().subtract(soma).max(BigDecimal.ZERO);
        BigDecimal sugerido = repository.existeAtivo(orcamentoId) ? saldo : primeiroValor(o).min(saldo);
        return new ResumoRecibosDTO(todos.stream().map(r -> dto(r, o.telefone())).toList(), o.valorTotal(), soma, saldo,
                sugerido);
    }

    @Override
    @Transactional
    public void toggleStatus(Long id) {
        ReciboModel r = buscarModelOuFalhar(id);
        if (!r.isAtivo()) {
            repository.travarOrcamento(r.getOrcamentoId());
            Dados o = orcamento(r.getOrcamentoId());
            exigirDentroDoLimite(o, r.getValor());
        }
        repository.toggleStatus(id);
    }

    @Override
    public Arquivo pdf(long id) {
        ReciboModel r = buscarModelOuFalhar(id);
        if (!r.isAtivo()) {
            throw new HttpException(HttpStatus.UNPROCESSABLE_CONTENT, MSG_CANCELADO);
        }
        try {
            return new Arquivo(String.format("recibo-%04d.pdf", r.getNumero()), pdf.gerar(r));
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível gerar o PDF do recibo.", e);
        }
    }

    /** Primeiro recibo: a entrada do contrato vigente, ou 50% do orçamento se ainda não há contrato. */
    private BigDecimal primeiroValor(Dados o) {
        return contratos.buscarVigentePorOrcamento(o.orcamentoId())
                .map(c -> c.getValorEntrada())
                .orElseGet(() -> EntradaRestante.calcular(o.valorTotal(), CINQUENTA).entrada());
    }

    private void exigirDentroDoLimite(Dados o, BigDecimal novoValor) {
        if (repository.somaAtivos(o.orcamentoId()).add(novoValor).compareTo(o.valorTotal()) > 0) {
            throw new HttpException(HttpStatus.UNPROCESSABLE_CONTENT, MSG_SOMA);
        }
    }

    private Dados orcamento(long id) {
        return orcamentos.buscar(id).orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_ORCAMENTO));
    }

    private static ReciboDTO dto(ReciboModel m, String telefone) {
        ReciboDTO d = new ReciboDTO();
        d.setId(m.getId());
        d.setAtivo(m.isAtivo());
        d.setNumero(m.getNumero());
        d.setOrcamentoId(m.getOrcamentoId());
        d.setNumeroOrcamento(m.getNumeroOrcamento());
        d.setClienteNome(m.getClienteNome());
        d.setValor(m.getValor());
        d.setReferencia(m.getReferencia());
        d.setDataRecebimento(m.getDataRecebimento());
        d.setWhatsappCliente(TelefoneWhatsapp.normalizar(telefone));
        return d;
    }
}
