package br.com.artevidros.business.guiaobra;

import br.com.artevidros.business.orcamentos.IOrcamentoRepository;
import br.com.artevidros.business.orcamentos.OrcamentoMapper;
import br.com.artevidros.business.orcamentos.OrcamentoModel;
import br.com.artevidros.business.orcamentos.StatusOrcamento;
import br.com.artevidros.business.orcamentos.TipoItemOrcamento;
import br.com.artevidros.business.propostas.assinatura.ImagemAssinaturaValidador;
import br.com.artevidros.core.exceptions.HttpException;
import br.com.artevidros.core.exceptions.NegocioException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Guia do instalador e do cliente (HU-18): cria as etapas na primeira abertura a partir do modelo padrão, marca e
 * desmarca etapas de forma idempotente e registra a entrega única e definitiva. Alterações travam a linha do orçamento
 * para serializar marcações e assinaturas simultâneas.
 */
@Service
public class GuiaObraService implements IGuiaObraService {
    static final String MSG_NAO_ENCONTRADO = "Orçamento não encontrado.";
    static final String MSG_NAO_APROVADO = "A guia só existe para orçamento Aprovado.";
    static final String MSG_ETAPA_NAO_ENCONTRADA = "Etapa não encontrada.";
    static final String MSG_JA_ASSINADA = "A entrega já foi assinada.";
    static final String MSG_PENDENTE = "Conclua todas as etapas antes de assinar.";
    static final String MSG_ASSINATURA_INVALIDA = "Assinatura inválida.";
    static final String MSG_SEM_ENTREGA = "Entrega não registrada.";
    static final String MSG_SEM_VALOR = "Informe se a etapa está concluída.";

    private final IOrcamentoRepository orcamentos;
    private final IGuiaEtapaRepository etapas;
    private final IEntregaObraRepository entregas;

    public GuiaObraService(IOrcamentoRepository orcamentos, IGuiaEtapaRepository etapas, IEntregaObraRepository entregas) {
        this.orcamentos = orcamentos;
        this.etapas = etapas;
        this.entregas = entregas;
    }

    @Override
    @Transactional
    public GuiaObraDTO guia(Long orcamentoId) {
        OrcamentoModel o = exigirAprovado(orcamentos.buscarPorId(orcamentoId));
        List<GuiaEtapaModel> lista = garantirEtapas(o);
        return montar(o, lista, entregas.doOrcamento(o.getId()).orElse(null));
    }

    @Override
    @Transactional
    public GuiaObraDTO.EtapaAtualizada marcarEtapa(Long orcamentoId, Long etapaId, EtapaRequest req) {
        if (req == null || req.concluida() == null) {
            throw new HttpException(HttpStatus.BAD_REQUEST, MSG_SEM_VALOR);
        }
        OrcamentoModel o = exigirAprovado(orcamentos.buscarPorIdTravando(orcamentoId));
        GuiaEtapaModel etapa = etapas.buscar(o.getId(), etapaId)
                .orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_ETAPA_NAO_ENCONTRADA));
        if (entregas.existe(o.getId())) {
            throw new HttpException(HttpStatus.CONFLICT, MSG_JA_ASSINADA);
        }
        boolean desejada = req.concluida();
        if (etapa.isConcluida() != desejada) {
            OffsetDateTime quando = desejada ? OffsetDateTime.now() : null;
            etapas.atualizarConclusao(etapa.getId(), desejada, quando);
            etapa.setConcluida(desejada);
            etapa.setConcluidaEm(quando);
        }
        List<GuiaEtapaModel> todas = etapas.doOrcamento(o.getId());
        List<GuiaEtapaModel> daLista = todas.stream().filter(e -> e.getLista() == etapa.getLista()).toList();
        return new GuiaObraDTO.EtapaAtualizada(dto(etapa), etapa.getLista(), concluidas(daLista), daLista.size(),
                todasConcluidas(todas));
    }

    @Override
    @Transactional
    public GuiaObraDTO.Entrega registrarEntrega(Long orcamentoId, EntregaRequest req, Long usuarioId) {
        OrcamentoModel o = exigirAprovado(orcamentos.buscarPorIdTravando(orcamentoId));
        if (entregas.existe(o.getId())) {
            throw new HttpException(HttpStatus.CONFLICT, MSG_JA_ASSINADA);
        }
        byte[] png = validarImagem(req);
        if (!todasConcluidas(garantirEtapas(o))) {
            throw new NegocioException(MSG_PENDENTE);
        }
        EntregaObraModel e = entregas.inserir(o.getId(), png, usuarioId)
                .orElseThrow(() -> new HttpException(HttpStatus.CONFLICT, MSG_JA_ASSINADA));
        return new GuiaObraDTO.Entrega(e.getAssinadoEm(), e.getUsuarioNome());
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] assinatura(Long orcamentoId) {
        return entregas.doOrcamento(orcamentoId).map(EntregaObraModel::getAssinaturaPng)
                .orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_SEM_ENTREGA));
    }

    private static byte[] validarImagem(EntregaRequest req) {
        try {
            return ImagemAssinaturaValidador.validar(req == null ? null : req.assinaturaPng());
        } catch (HttpException e) {
            if (e.getStatus() == HttpStatus.BAD_REQUEST) {
                throw new HttpException(HttpStatus.BAD_REQUEST, MSG_ASSINATURA_INVALIDA);
            }
            throw e;
        }
    }

    private static OrcamentoModel exigirAprovado(java.util.Optional<OrcamentoModel> achado) {
        OrcamentoModel o = achado.orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADO));
        if (o.getStatus() != StatusOrcamento.APROVADO) {
            throw new NegocioException(MSG_NAO_APROVADO);
        }
        return o;
    }

    /** Cria as etapas que faltam; o modelo do instalador vale na primeira criação (esquadria ou só vidro). */
    private List<GuiaEtapaModel> garantirEtapas(OrcamentoModel o) {
        List<GuiaEtapaModel> existentes = etapas.doOrcamento(o.getId());
        if (!existentes.isEmpty()) {
            return existentes;
        }
        boolean comEsquadria = orcamentos.itensAtivos(o.getId()).stream().anyMatch(i -> i.getTipo() == TipoItemOrcamento.ESQUADRIA);
        etapas.criarSeAusentes(o.getId(), ListaGuia.INSTALADOR, ModeloGuia.instalador(comEsquadria));
        etapas.criarSeAusentes(o.getId(), ListaGuia.CLIENTE, ModeloGuia.CLIENTE);
        return etapas.doOrcamento(o.getId());
    }

    private static GuiaObraDTO montar(OrcamentoModel o, List<GuiaEtapaModel> todas, EntregaObraModel entrega) {
        List<GuiaObraDTO.Lista> listas = new ArrayList<>();
        for (ListaGuia l : ListaGuia.values()) {
            List<GuiaEtapaModel> daLista = todas.stream().filter(e -> e.getLista() == l).toList();
            listas.add(new GuiaObraDTO.Lista(l, l.getTitulo(), concluidas(daLista), daLista.size(),
                    daLista.stream().map(GuiaObraService::dto).toList()));
        }
        // A lista do instalador vem primeiro; o enum já está nessa ordem.
        boolean esquadria = todas.stream().filter(e -> e.getLista() == ListaGuia.INSTALADOR)
                .anyMatch(e -> e.getDescricao().equals(ModeloGuia.INSTALADOR_ESQUADRIA.get(0)));
        GuiaObraDTO.Entrega e = entrega == null ? null
                : new GuiaObraDTO.Entrega(entrega.getAssinadoEm(), entrega.getUsuarioNome());
        return new GuiaObraDTO(o.getId(), OrcamentoMapper.numeroFormatado(o.getNumero()), o.getClienteNome(),
                esquadria ? "ESQUADRIA" : "VIDRO", listas, entrega == null && todasConcluidas(todas), e);
    }

    private static GuiaObraDTO.Etapa dto(GuiaEtapaModel e) {
        return new GuiaObraDTO.Etapa(e.getId(), e.getOrdem(), e.getDescricao(), e.isConcluida(), e.getConcluidaEm());
    }

    private static int concluidas(List<GuiaEtapaModel> lista) {
        return (int) lista.stream().filter(GuiaEtapaModel::isConcluida).count();
    }

    private static boolean todasConcluidas(List<GuiaEtapaModel> todas) {
        return !todas.isEmpty() && todas.stream().allMatch(GuiaEtapaModel::isConcluida);
    }
}
