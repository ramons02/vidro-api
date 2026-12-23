package br.com.artevidros.business.planocorte;

import br.com.artevidros.business.clientes.ClienteModel;
import br.com.artevidros.business.clientes.IClienteRepository;
import br.com.artevidros.business.orcamentos.IOrcamentoRepository;
import br.com.artevidros.business.orcamentos.OrcamentoMapper;
import br.com.artevidros.business.orcamentos.OrcamentoModel;
import br.com.artevidros.business.orcamentos.StatusOrcamento;
import br.com.artevidros.core.exceptions.HttpException;
import br.com.artevidros.core.exceptions.NegocioException;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Plano de corte (HU-17): lê a lista de corte da HU-12, encaixa as peças em barras ({@link EncaixeBarrasService}) com
 * os parâmetros vigentes e devolve totais, folgas, avisos e histórico de envios. Recalculado a cada chamada.
 */
@Service
public class PlanoCorteService implements IPlanoCorteService {
    static final String MSG_NAO_ENCONTRADO = "Orçamento não encontrado.";
    static final String MSG_NAO_APROVADO = "O plano de corte só é gerado para orçamento Aprovado.";
    static final String MSG_SEM_ESQUADRIA = "Este orçamento não tem esquadria de alumínio.";
    static final String MSG_PENDENCIAS = "Há pendências no plano de corte.";
    static final String MSG_FALHA_PDF = "Não foi possível gerar o plano de corte. Tente novamente.";
    private static final BigDecimal CEM = BigDecimal.valueOf(100);

    private final IOrcamentoRepository orcamentos;
    private final IClienteRepository clientes;
    private final PecaCorteAdaptador adaptador;
    private final IParametrosProducaoRepository parametros;
    private final IEnvioPlanoCorteRepository envios;
    private final PlanoCortePdf pdf;

    public PlanoCorteService(IOrcamentoRepository orcamentos, IClienteRepository clientes, PecaCorteAdaptador adaptador,
            IParametrosProducaoRepository parametros, IEnvioPlanoCorteRepository envios, PlanoCortePdf pdf) {
        this.orcamentos = orcamentos;
        this.clientes = clientes;
        this.adaptador = adaptador;
        this.parametros = parametros;
        this.envios = envios;
        this.pdf = pdf;
    }

    @Override
    @Transactional(readOnly = true)
    public PlanoCorteDTO plano(Long orcamentoId) {
        return montar(exigirAprovado(orcamentoId));
    }

    @Override
    @Transactional(readOnly = true)
    public Arquivo pdf(Long orcamentoId) {
        OrcamentoModel o = exigirAprovado(orcamentoId);
        PlanoCorteDTO p = montar(o);
        exigirSemPendencias(p);
        try {
            return new Arquivo(pdf.gerar(p), "plano-corte-" + String.format("%04d", o.getNumero()) + ".pdf");
        } catch (IOException e) {
            throw new HttpException(HttpStatus.INTERNAL_SERVER_ERROR, MSG_FALHA_PDF);
        }
    }

    @Override
    @Transactional
    public PlanoCorteDTO.Envio registrarEnvio(Long orcamentoId, Long usuarioId) {
        OrcamentoModel o = exigirAprovado(orcamentoId);
        exigirSemPendencias(montar(o));
        EnvioPlanoCorteModel novo = new EnvioPlanoCorteModel();
        novo.setOrcamentoId(orcamentoId);
        novo.setUsuarioId(usuarioId);
        EnvioPlanoCorteModel gravado = envios.inserir(novo);
        return new PlanoCorteDTO.Envio(gravado.getId(), gravado.getEnviadoEm());
    }

    private OrcamentoModel exigirAprovado(Long orcamentoId) {
        OrcamentoModel o = orcamentos.buscarPorId(orcamentoId)
                .orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADO));
        if (o.getStatus() != StatusOrcamento.APROVADO) {
            throw new NegocioException(MSG_NAO_APROVADO);
        }
        return o;
    }

    private static void exigirSemPendencias(PlanoCorteDTO p) {
        if (!p.podeEnviar()) {
            throw new NegocioException(MSG_PENDENCIAS);
        }
    }

    private PlanoCorteDTO montar(OrcamentoModel o) {
        List<PecaCorteAdaptador.LinhaUsada> linhas = adaptador.linhas(o.getId());
        if (linhas.isEmpty()) {
            throw new NegocioException(MSG_SEM_ESQUADRIA);
        }
        ParametrosProducaoModel par = parametros.buscar();
        BigDecimal barra = par.getComprimentoBarraCm();
        BigDecimal serra = par.getPerdaSerraCm();
        List<PecaCorte> pecas = adaptador.pecas(o.getId());
        EncaixeBarrasService.Resultado r = EncaixeBarrasService.encaixar(pecas, barra, serra);

        List<PlanoCorteDTO.Grupo> grupos = new ArrayList<>();
        int totalBarras = 0;
        for (EncaixeBarrasService.GrupoEncaixe g : r.grupos()) {
            totalBarras += g.barras().size();
            grupos.add(new PlanoCorteDTO.Grupo(g.perfil(), g.cor(), g.pecas().size(), metros(soma(g.pecas())),
                    g.barras().stream().map(PlanoCorteService::barra).toList()));
        }
        Set<String> avisos = new LinkedHashSet<>();
        for (PecaCorte p : r.foraDaBarra()) {
            avisos.add("Peça de " + medida(p.medidaCm()).replace('.', ',') + " cm maior que a barra de "
                    + medida(barra).replace('.', ',') + " cm.");
        }
        ClienteModel cliente = clientes.buscarPorId(o.getClienteId()).orElse(null);
        return new PlanoCorteDTO(o.getId(), OrcamentoMapper.numeroFormatado(o.getNumero()),
                cliente == null ? null : cliente.getNome(), medida(barra), medida(serra), linhasUsadas(linhas),
                metros(soma(pecas)), totalBarras, List.copyOf(grupos),
                r.foraDaBarra().stream().map(p -> new PlanoCorteDTO.ForaDaBarra(p.itemId(), p.peca(), medida(p.medidaCm())))
                        .toList(),
                List.copyOf(avisos), r.foraDaBarra().isEmpty(),
                envios.doOrcamento(o.getId()).stream()
                        .map(e -> new PlanoCorteDTO.Envio(e.getId(), e.getEnviadoEm())).toList());
    }

    private static PlanoCorteDTO.Barra barra(EncaixeBarrasService.Barra b) {
        return new PlanoCorteDTO.Barra(b.numero(), medida(b.usadoCm()), medida(b.sobraCm()),
                b.pecas().stream().map(p -> new PlanoCorteDTO.Peca(p.itemId(), p.peca(), medida(p.medidaCm()), p.angulo()))
                        .toList());
    }

    /** Uma linha por linha de alumínio e par de folgas, na ordem dos itens. */
    private static List<PlanoCorteDTO.LinhaUsada> linhasUsadas(List<PecaCorteAdaptador.LinhaUsada> linhas) {
        return new LinkedHashSet<>(linhas).stream()
                .map(l -> new PlanoCorteDTO.LinhaUsada(l.linha(), medida(l.trespasseCm()), medida(l.descontoAlturaCm())))
                .toList();
    }

    private static BigDecimal soma(List<PecaCorte> pecas) {
        return pecas.stream().map(PecaCorte::medidaCm).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static String metros(BigDecimal cm) {
        return cm.divide(CEM, 2, RoundingMode.HALF_UP).toPlainString();
    }

    private static String medida(BigDecimal cm) {
        return cm.setScale(1, RoundingMode.HALF_UP).toPlainString();
    }
}
