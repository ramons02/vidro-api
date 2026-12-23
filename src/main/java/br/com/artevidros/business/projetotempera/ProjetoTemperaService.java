package br.com.artevidros.business.projetotempera;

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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Projeto para têmpera (HU-16): monta a lista de vidros temperados do orçamento Aprovado a cada chamada, agrupada por
 * fornecedor, guarda lapidação, furos e folgas por item, gera o PDF e registra os envios. O cálculo fica em
 * {@link CalculoVidroService}.
 */
@Service
public class ProjetoTemperaService implements IProjetoTemperaService {
    static final String MSG_NAO_ENCONTRADO = "Orçamento não encontrado.";
    static final String MSG_NAO_APROVADO = "O projeto para têmpera só é gerado para orçamento Aprovado.";
    static final String MSG_ITEM_FORA = "Este item não faz parte do projeto para têmpera.";
    static final String MSG_ENVIO_REGISTRADO = "Há envio registrado; as folgas não podem mais ser atualizadas.";
    static final String MSG_PENDENCIAS = "Há pendências no projeto para têmpera.";
    static final String MSG_SEM_PECAS = "Não há peças para este fornecedor.";
    static final String MSG_SEM_WHATSAPP = "O fornecedor não tem WhatsApp cadastrado.";
    static final String MSG_FALHA_PDF = "Não foi possível gerar o projeto para têmpera. Tente novamente.";
    static final String SEM_FORNECEDOR = "Sem fornecedor";

    private final IOrcamentoRepository orcamentos;
    private final IClienteRepository clientes;
    private final IProjetoTemperaRepository repository;
    private final IEnvioTemperaRepository envios;
    private final ProjetoTemperaValidation validation;
    private final ProjetoTemperaPdf pdf;

    public ProjetoTemperaService(IOrcamentoRepository orcamentos, IClienteRepository clientes,
            IProjetoTemperaRepository repository, IEnvioTemperaRepository envios, ProjetoTemperaValidation validation,
            ProjetoTemperaPdf pdf) {
        this.orcamentos = orcamentos;
        this.clientes = clientes;
        this.repository = repository;
        this.envios = envios;
        this.validation = validation;
        this.pdf = pdf;
    }

    @Override
    @Transactional
    public ProjetoTemperaDTO projeto(Long orcamentoId) {
        return montar(exigirAprovado(orcamentoId));
    }

    @Override
    @Transactional
    public ProjetoTemperaDTO.Peca salvarItem(Long orcamentoId, Long itemId, ProjetoTemperaItemRequest req) {
        ProjetoTemperaValidation.DadosItem dados = validation.validarItem(req);
        OrcamentoModel o = exigirAprovado(orcamentoId);
        boolean faz = repository.itensDoOrcamento(orcamentoId).stream()
                .anyMatch(i -> i.itemId() == itemId && i.temperado());
        if (!faz) {
            throw new NegocioException(MSG_ITEM_FORA);
        }
        repository.salvarDados(itemId, dados.lapidacao(), dados.furos(), dados.diametroMm(), dados.observacao());
        ProjetoTemperaDTO p = montar(o);
        return p.grupos().stream().flatMap(g -> g.pecas().stream()).filter(x -> Objects.equals(x.itemId(), itemId))
                .findFirst().orElseThrow(() -> new NegocioException(MSG_ITEM_FORA));
    }

    @Override
    @Transactional
    public ProjetoTemperaDTO atualizarFolgas(Long orcamentoId) {
        OrcamentoModel o = exigirAprovado(orcamentoId);
        if (envios.existeParaOrcamento(orcamentoId)) {
            throw new HttpException(HttpStatus.CONFLICT, MSG_ENVIO_REGISTRADO);
        }
        List<ItemVidroTempera> esquadrias = repository.itensDoOrcamento(orcamentoId).stream()
                .filter(i -> i.temperado() && i.esquadria()).toList();
        for (ItemVidroTempera i : esquadrias) {
            if (i.linhaFolgaLarguraCm() == null || i.linhaFolgaAlturaCm() == null) {
                throw new NegocioException(avisoFolga(i.linhaNome()));
            }
        }
        for (ItemVidroTempera i : esquadrias) {
            repository.criarRegistroSeFaltar(i.itemId());
            repository.substituirFolgas(i.itemId(), i.linhaFolgaLarguraCm(), i.linhaFolgaAlturaCm());
        }
        return montar(o);
    }

    @Override
    @Transactional
    public Arquivo pdf(Long orcamentoId, Long fornecedorId) {
        OrcamentoModel o = exigirAprovado(orcamentoId);
        ProjetoTemperaDTO p = montar(o);
        exigirSemPendencias(p);
        ProjetoTemperaDTO.Grupo grupo = grupoDe(p, fornecedorId);
        try {
            byte[] bytes = pdf.gerar(p, grupo);
            return new Arquivo(bytes, "tempera-" + String.format("%04d", o.getNumero()) + ".pdf");
        } catch (IOException e) {
            throw new HttpException(HttpStatus.INTERNAL_SERVER_ERROR, MSG_FALHA_PDF);
        }
    }

    @Override
    @Transactional
    public ProjetoTemperaDTO.Envio registrarEnvio(Long orcamentoId, EnvioTemperaRequest req, Long usuarioId) {
        CanalEnvio canal = validation.validarCanal(req.canal());
        OrcamentoModel o = exigirAprovado(orcamentoId);
        if (canal == CanalEnvio.WHATSAPP && req.fornecedorId() == null) {
            throw new NegocioException(MSG_SEM_WHATSAPP);
        }
        ProjetoTemperaDTO p = montar(o);
        exigirSemPendencias(p);
        ProjetoTemperaDTO.Grupo grupo = grupoDe(p, req.fornecedorId());
        if (canal == CanalEnvio.WHATSAPP
                && (grupo.fornecedor().whatsapp() == null || grupo.fornecedor().whatsapp().isBlank())) {
            throw new NegocioException(MSG_SEM_WHATSAPP);
        }
        EnvioTemperaModel novo = new EnvioTemperaModel();
        novo.setOrcamentoId(orcamentoId);
        novo.setFornecedorId(req.fornecedorId());
        novo.setCanal(canal);
        novo.setUsuarioId(usuarioId);
        EnvioTemperaModel gravado = envios.inserir(novo);
        return new ProjetoTemperaDTO.Envio(gravado.getId(), canal.name(),
                grupo.fornecedor() == null ? SEM_FORNECEDOR : grupo.fornecedor().nome(), gravado.getEnviadoEm());
    }

    // ----- montagem -----

    private OrcamentoModel exigirAprovado(Long orcamentoId) {
        OrcamentoModel o = orcamentos.buscarPorId(orcamentoId)
                .orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADO));
        if (o.getStatus() != StatusOrcamento.APROVADO) {
            throw new NegocioException(MSG_NAO_APROVADO);
        }
        return o;
    }

    private static void exigirSemPendencias(ProjetoTemperaDTO p) {
        if (!p.podeEnviar()) {
            throw new NegocioException(MSG_PENDENCIAS);
        }
    }

    private static ProjetoTemperaDTO.Grupo grupoDe(ProjetoTemperaDTO p, Long fornecedorId) {
        return p.grupos().stream()
                .filter(g -> fornecedorId == null ? g.fornecedor() == null
                        : g.fornecedor() != null && fornecedorId.equals(g.fornecedor().id()))
                .findFirst().orElseThrow(() -> new NegocioException(MSG_SEM_PECAS));
    }

    private static String avisoFolga(String linha) {
        return "Informe as folgas de vidro da linha " + linha + ".";
    }

    /** Peça calculada mais o fornecedor, para agrupar. */
    private record Linha(ProjetoTemperaDTO.Peca peca, BigDecimal areaExata, FornecedorTempera fornecedor) {}

    private ProjetoTemperaDTO montar(OrcamentoModel o) {
        List<ItemVidroTempera> itens = repository.itensDoOrcamento(o.getId());
        int fora = 0;
        List<ItemVidroTempera> temperados = new ArrayList<>();
        for (ItemVidroTempera i : itens) {
            if (i.temperado()) {
                temperados.add(i);
            } else {
                fora++;
            }
        }
        Map<Long, FornecedorTempera> porMaterial = repository.fornecedoresDosMateriais(
                temperados.stream().map(ItemVidroTempera::materialId).distinct().toList());

        Set<String> avisos = new LinkedHashSet<>();
        List<Linha> linhas = new ArrayList<>();
        for (ItemVidroTempera i : temperados) {
            ItemVidroTempera atual = garantirRegistro(i);
            linhas.add(linha(atual, avisos, porMaterial.get(atual.materialId())));
        }

        List<ProjetoTemperaDTO.Grupo> grupos = agrupar(linhas);
        BigDecimal total = CalculoVidroService.areaTotal(linhas.stream().map(Linha::areaExata).toList());
        boolean temErro = linhas.stream().anyMatch(l -> l.peca().erro() != null);
        boolean podeEnviar = !linhas.isEmpty() && !temErro && avisos.isEmpty();
        ClienteModel cliente = clientes.buscarPorId(o.getClienteId()).orElse(null);
        return new ProjetoTemperaDTO(o.getId(), OrcamentoMapper.numeroFormatado(o.getNumero()),
                cliente == null ? null : cliente.getNome(), grupos, total.toPlainString(), fora,
                List.copyOf(avisos), podeEnviar, historico(o.getId()));
    }

    /** Cria o registro padrão e, na primeira abertura em que a linha tiver as folgas, guarda-as no item. */
    private ItemVidroTempera garantirRegistro(ItemVidroTempera i) {
        if (i.registroId() == null) {
            repository.criarRegistroSeFaltar(i.itemId());
        }
        if (i.esquadria() && i.folgaGuardadaLarguraCm() == null && i.linhaFolgaLarguraCm() != null
                && i.linhaFolgaAlturaCm() != null) {
            repository.guardarFolgasSeFaltar(i.itemId(), i.linhaFolgaLarguraCm(), i.linhaFolgaAlturaCm());
            return new ItemVidroTempera(i.itemId(), i.tipo(), i.materialId(), i.materialNome(), i.espessuraMm(),
                    i.temperado(), i.larguraCm(), i.alturaCm(), i.quantidade(), i.numFolhas(), i.trespasseCm(),
                    i.descontoAlturaCm(), i.linhaNome(), i.linhaFolgaLarguraCm(), i.linhaFolgaAlturaCm(),
                    i.registroId(), i.lapidacao(), i.furosQuantidade(), i.furoDiametroMm(), i.observacao(),
                    i.linhaFolgaLarguraCm(), i.linhaFolgaAlturaCm());
        }
        return i;
    }

    private Linha linha(ItemVidroTempera i, Set<String> avisos, FornecedorTempera fornecedor) {
        Lapidacao lapidacao = i.lapidacao() == null ? Lapidacao.RETA : Lapidacao.valueOf(i.lapidacao());
        int furos = i.furosQuantidade() == null ? 0 : i.furosQuantidade();
        String diametro = i.furoDiametroMm() == null ? null : i.furoDiametroMm().setScale(1).toPlainString();
        CalculoVidroService.PecaCalculada c;
        String nome;
        String folgaL = null;
        String folgaA = null;
        if (i.esquadria()) {
            nome = "Folha da esquadria";
            if (i.folgaGuardadaLarguraCm() == null || i.folgaGuardadaAlturaCm() == null) {
                String aviso = avisoFolga(i.linhaNome());
                avisos.add(aviso);
                int pecas = i.numFolhas() * i.quantidade();
                return new Linha(new ProjetoTemperaDTO.Peca(i.itemId(), nome, pecas, null, null, i.espessuraMm(),
                        i.materialNome(), lapidacao.name(), furos, diametro, i.observacao(), null, aviso, null, null),
                        BigDecimal.ZERO, fornecedor);
            }
            c = CalculoVidroService.esquadria(i.larguraCm(), i.alturaCm(), i.quantidade(), i.numFolhas(),
                    i.trespasseCm(), i.descontoAlturaCm(), i.folgaGuardadaLarguraCm(), i.folgaGuardadaAlturaCm());
            folgaL = i.folgaGuardadaLarguraCm().setScale(1).toPlainString();
            folgaA = i.folgaGuardadaAlturaCm().setScale(1).toPlainString();
        } else {
            nome = "Vidro avulso";
            c = CalculoVidroService.avulso(i.larguraCm(), i.alturaCm(), i.quantidade());
        }
        String area = c.erro() == null ? CalculoVidroService.exibirArea(c.areaM2()).toPlainString() : null;
        return new Linha(new ProjetoTemperaDTO.Peca(i.itemId(), nome, c.quantidade(),
                c.larguraCm().setScale(1).toPlainString(), c.alturaCm().setScale(1).toPlainString(), i.espessuraMm(),
                i.materialNome(), lapidacao.name(), furos, diametro, i.observacao(), area, c.erro(), folgaL, folgaA),
                c.areaM2(), fornecedor);
    }

    /** Fornecedores por nome, e o grupo "Sem fornecedor" por último. */
    private static List<ProjetoTemperaDTO.Grupo> agrupar(List<Linha> linhas) {
        Map<Long, List<Linha>> porFornecedor = new LinkedHashMap<>();
        Map<Long, FornecedorTempera> dados = new HashMap<>();
        List<Linha> sem = new ArrayList<>();
        for (Linha l : linhas) {
            if (l.fornecedor() == null) {
                sem.add(l);
            } else {
                dados.put(l.fornecedor().id(), l.fornecedor());
                porFornecedor.computeIfAbsent(l.fornecedor().id(), k -> new ArrayList<>()).add(l);
            }
        }
        List<ProjetoTemperaDTO.Grupo> grupos = new ArrayList<>();
        porFornecedor.keySet().stream()
                .sorted(Comparator.comparing((Long id) -> dados.get(id).nome().toLowerCase()).thenComparing(id -> id))
                .forEach(id -> {
                    FornecedorTempera f = dados.get(id);
                    grupos.add(grupo(new ProjetoTemperaDTO.Fornecedor(f.id(), f.nome(), f.whatsapp()),
                            porFornecedor.get(id)));
                });
        if (!sem.isEmpty()) {
            grupos.add(grupo(null, sem));
        }
        return grupos;
    }

    private static ProjetoTemperaDTO.Grupo grupo(ProjetoTemperaDTO.Fornecedor fornecedor, List<Linha> linhas) {
        BigDecimal area = CalculoVidroService.areaTotal(linhas.stream().map(Linha::areaExata).toList());
        return new ProjetoTemperaDTO.Grupo(fornecedor, linhas.stream().map(Linha::peca).toList(), area.toPlainString());
    }

    private List<ProjetoTemperaDTO.Envio> historico(Long orcamentoId) {
        List<EnvioTemperaModel> lista = envios.doOrcamento(orcamentoId);
        Map<Long, FornecedorTempera> nomes = repository.fornecedores(
                lista.stream().map(EnvioTemperaModel::getFornecedorId).filter(Objects::nonNull).distinct().toList());
        return lista.stream().map(e -> new ProjetoTemperaDTO.Envio(e.getId(), e.getCanal().name(),
                nomeDoFornecedor(e.getFornecedorId(), nomes), e.getEnviadoEm())).toList();
    }

    private static String nomeDoFornecedor(Long id, Map<Long, FornecedorTempera> nomes) {
        if (id == null) {
            return SEM_FORNECEDOR;
        }
        FornecedorTempera f = nomes.get(id);
        return f == null ? "Fornecedor " + id : f.nome();
    }
}
