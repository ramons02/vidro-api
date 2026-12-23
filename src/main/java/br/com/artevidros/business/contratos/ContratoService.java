package br.com.artevidros.business.contratos;

import br.com.artevidros.business.contratos.fonte.OrcamentoDocumentoConsulta;
import br.com.artevidros.business.contratos.fonte.OrcamentoDocumentoConsulta.Dados;
import br.com.artevidros.business.orcamentos.StatusOrcamento;
import br.com.artevidros.business.propostas.TelefoneWhatsapp;
import br.com.artevidros.core.exceptions.HttpException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Contratos (HU-27): texto preenchido e gravado, um vigente por orçamento. Nada de dado pessoal vai para o log. */
@Service
public class ContratoService implements IContratoService {
    static final String MSG_NAO_APROVADO = "Contrato e recibo só podem ser gerados para orçamento aprovado.";
    static final String MSG_ORCAMENTO = "Orçamento não encontrado.";
    static final String MSG_SEM_CONTRATO = "Ainda não há contrato para este orçamento.";
    static final String MSG_COMPLEMENTO = "O complemento deve ter até 300 caracteres.";
    static final String MSG_NAO_ENCONTRADO = "Contrato não encontrado.";
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private final IContratoRepository repository;
    private final IModeloContratoRepository modelos;
    private final OrcamentoDocumentoConsulta orcamentos;
    private final EmpresaProperties empresa;
    private final ContratoPdfService pdf;

    public ContratoService(IContratoRepository repository, IModeloContratoRepository modelos,
            OrcamentoDocumentoConsulta orcamentos, EmpresaProperties empresa, ContratoPdfService pdf) {
        this.repository = repository;
        this.modelos = modelos;
        this.orcamentos = orcamentos;
        this.empresa = empresa;
        this.pdf = pdf;
    }

    @Override
    @Transactional
    public ContratoDTO gerar(ContratoRequest req, long usuarioId) {
        if (req == null || req.orcamentoId() == null) {
            throw new HttpException(HttpStatus.NOT_FOUND, MSG_ORCAMENTO);
        }
        ModeloContratoModel modelo = modelos.buscarVigente()
                .orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, "Modelo de contrato não encontrado."));
        BigDecimal percentual = req.entradaPercentual() != null ? req.entradaPercentual() : modelo.getEntradaPercentual();
        int prazo = req.prazoDiasUteis() != null ? req.prazoDiasUteis() : modelo.getPrazoDiasUteis();
        int garantia = req.garantiaMeses() != null ? req.garantiaMeses() : modelo.getGarantiaMeses();
        ParametrosContrato.entrada(percentual);
        ParametrosContrato.prazo(prazo);
        ParametrosContrato.garantia(garantia);
        String complemento = req.contratanteComplemento() == null || req.contratanteComplemento().isBlank() ? null
                : req.contratanteComplemento().trim();
        if (complemento != null && complemento.length() > 300) {
            throw ParametrosContrato.invalido(MSG_COMPLEMENTO);
        }
        repository.travarOrcamento(req.orcamentoId());
        Dados o = orcamentos.buscar(req.orcamentoId()).orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_ORCAMENTO));
        if (o.status() != StatusOrcamento.APROVADO) {
            throw new HttpException(HttpStatus.UNPROCESSABLE_CONTENT, MSG_NAO_APROVADO);
        }
        EntradaRestante.Resultado er = EntradaRestante.calcular(o.valorTotal(), percentual);
        LocalDate hoje = LocalDate.now(FUSO);

        ContratoModel c = new ContratoModel();
        c.setOrcamentoId(o.orcamentoId());
        c.setModeloId(modelo.getId());
        c.setNumeroOrcamento(o.numero());
        c.setContratanteNome(o.clienteNome());
        c.setContratanteComplemento(complemento);
        c.setTitulo(modelo.getTitulo());
        c.setValorTotal(o.valorTotal());
        c.setEntradaPercentual(percentual);
        c.setValorEntrada(er.entrada());
        c.setPrazoDiasUteis(prazo);
        c.setGarantiaMeses(garantia);
        c.setEmitidoEm(hoje);
        c.setUsuarioId(usuarioId);
        c.setTexto(ContratoRenderizador.renderizar(modelo.getTexto(), campos(o, c, er)));
        long id = repository.substituirVigente(c);
        return dto(repository.buscarPorId(id).orElseThrow(), o.telefone());
    }

    @Override
    public ContratoDTO vigentePorOrcamento(long orcamentoId) {
        ContratoModel c = repository.buscarVigentePorOrcamento(orcamentoId)
                .orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_SEM_CONTRATO));
        return dto(c);
    }

    @Override
    public Arquivo pdf(long id) {
        ContratoModel c = buscar(id);
        try {
            return new Arquivo("contrato-orcamento-" + c.getNumeroOrcamento() + ".pdf",
                    pdf.gerar(c, empresa.contratada()));
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível gerar o PDF do contrato.", e);
        }
    }

    private ContratoModel buscar(long id) {
        return repository.buscarPorId(id).orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADO));
    }

    private Map<String, String> campos(Dados o, ContratoModel c, EntradaRestante.Resultado er) {
        Map<String, String> m = new HashMap<>();
        m.put("contratada", empresa.contratada());
        m.put("contratante", contratante(c));
        m.put("objeto", o.objeto());
        m.put("valor", ContratoRenderizador.moeda(o.valorTotal()));
        m.put("entrada", ContratoRenderizador.moeda(er.entrada()));
        m.put("restante", ContratoRenderizador.moeda(er.restante()));
        m.put("entrada_percentual", ContratoRenderizador.percentual(c.getEntradaPercentual()));
        m.put("prazo_dias_uteis", String.valueOf(c.getPrazoDiasUteis()));
        m.put("garantia_meses", String.valueOf(c.getGarantiaMeses()));
        m.put("numero_orcamento", o.numero());
        m.put("data", ContratoRenderizador.data(c.getEmitidoEm()));
        return m;
    }

    private static String contratante(ContratoModel c) {
        return c.getContratanteComplemento() == null ? c.getContratanteNome()
                : c.getContratanteNome() + ", " + c.getContratanteComplemento();
    }

    private ContratoDTO dto(ContratoModel c) {
        String telefone = orcamentos.buscar(c.getOrcamentoId()).map(Dados::telefone).orElse(null);
        return dto(c, telefone);
    }

    private ContratoDTO dto(ContratoModel c, String telefone) {
        BigDecimal restante = c.getValorTotal().subtract(c.getValorEntrada());
        return new ContratoDTO(c.getId(), c.getOrcamentoId(), c.getNumeroOrcamento(), empresa.contratada(),
                c.getContratanteNome(), c.getContratanteComplemento(), c.getTitulo(), c.getTexto(), c.getValorTotal(),
                c.getEntradaPercentual(), c.getValorEntrada(), restante, c.getPrazoDiasUteis(), c.getGarantiaMeses(),
                c.getEmitidoEm(), TelefoneWhatsapp.normalizar(telefone));
    }
}
