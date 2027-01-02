package br.com.artevidros.business.orcamentos;

import br.com.artevidros.business.clientes.ClienteModel;
import br.com.artevidros.business.clientes.IClienteRepository;
import br.com.artevidros.business.materiais.CategoriaMaterial;
import br.com.artevidros.business.materiais.IMaterialRepository;
import br.com.artevidros.business.materiais.MaterialModel;
import br.com.artevidros.business.materiais.UnidadeMaterial;
import br.com.artevidros.business.orcamentos.calculo.CalculoOrcamento;
import br.com.artevidros.business.orcamentos.calculo.CalculoOrcamento.ItemCalculado;
import br.com.artevidros.business.orcamentos.calculo.CalculoVidro;
import br.com.artevidros.business.orcamentos.calculo.ResultadoOrcamento;
import br.com.artevidros.business.orcamentos.calculo.ResultadoVidro;
import br.com.artevidros.business.orcamentos.esquadria.IEsquadriaService;
import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.exceptions.CamposInvalidosException;
import br.com.artevidros.core.exceptions.HttpException;
import br.com.artevidros.core.exceptions.NegocioException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrcamentoService implements IOrcamentoService {

    static final String MSG_NAO_ENCONTRADO = "Orçamento não encontrado.";
    static final String MSG_CLIENTE = "Escolha o cliente.";
    static final String MSG_SEM_ITEM = "O orçamento precisa de ao menos um item.";
    static final String MSG_MATERIAL = "Material inativo. Escolha outro tipo de vidro.";
    static final String MSG_ITEM = "Item não pertence a este orçamento.";
    static final String MSG_SOMENTE_LEITURA = "Orçamento enviado não pode ser alterado.";
    static final String MSG_NF_RECUSADO = "Orçamento recusado não pode ser alterado.";
    static final String MSG_NF_PJ = "Para clientes PJ (CNPJ), a emissão de nota fiscal é obrigatória para MEI.";
    static final String MSG_CONCLUSAO_STATUS = "A data de conclusão só vale para orçamento aprovado.";
    static final String MSG_CONCLUSAO_DATA = "Informe uma data entre a aprovação e hoje.";
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    static final String MSG_CONFLITO = "O orçamento foi alterado em outro aparelho.";

    private final IOrcamentoRepository repository;
    private final IClienteRepository clientes;
    private final IMaterialRepository materiais;
    private final OrcamentoMapper mapper;
    private final IOrcamentoValidation validation;
    private final OrcamentoProperties propriedades;
    private final IEsquadriaService esquadrias;

    public OrcamentoService(IOrcamentoRepository repository, IClienteRepository clientes, IMaterialRepository materiais,
            OrcamentoMapper mapper, IOrcamentoValidation validation, OrcamentoProperties propriedades,
            IEsquadriaService esquadrias) {
        this.repository = repository;
        this.clientes = clientes;
        this.materiais = materiais;
        this.mapper = mapper;
        this.validation = validation;
        this.propriedades = propriedades;
        this.esquadrias = esquadrias;
    }

    @Override
    @Transactional
    public ResultadoCriacao criar(OrcamentoRequest req) {
        exigirValido(validation.validarRequest(req, false));
        UUID idLocal = req.idLocal() == null || req.idLocal().isBlank() ? UUID.randomUUID()
                : OrcamentoValidation.lerIdLocal(req.idLocal());
        Optional<OrcamentoModel> existente = repository.buscarPorIdLocal(idLocal);
        if (existente.isPresent()) {
            return new ResultadoCriacao(dto(existente.get()), false);
        }
        ClienteModel cliente = exigirClienteAtivo(req.clienteId());
        List<OrcamentoRequest.ItemRequest> pedidos = exigirItens(req);
        List<OrcamentoItemModel> itens = montarItens(pedidos, Map.of(), null);

        OrcamentoModel o = new OrcamentoModel();
        o.setIdLocal(idLocal);
        o.setClienteId(req.clienteId());
        o.setDescricao(OrcamentoValidation.descricao(req.descricao()));
        o.setPercentualInstalacao(percentual(req));
        o.setValidadeDias(validade(req));
        o.setDesconto(req.desconto() == null ? ZERO : OrcamentoValidation.lerDesconto(req.desconto()));
        o.setFormaPagamento(FormaPagamento.ler(req.formaPagamento()));
        o.setSolicitarNf(ehCnpj(cliente) || (req.solicitarNf() == null || req.solicitarNf()));
        aplicarTotais(o, itens);
        Optional<Long> id = repository.inserir(o);
        if (id.isEmpty()) {
            // reenvio simultâneo com o mesmo idLocal: vale o primeiro
            return new ResultadoCriacao(dto(repository.buscarPorIdLocal(idLocal).orElseThrow()), false);
        }
        for (OrcamentoItemModel item : itens) {
            item.setOrcamentoId(id.get());
            persistirItem(item);
        }
        return new ResultadoCriacao(dto(repository.buscarPorId(id.get()).orElseThrow()), true);
    }

    @Override
    public OrcamentoDTO buscarPorId(Long id) {
        return dto(repository.buscarPorId(id).orElseThrow(OrcamentoService::naoEncontrado));
    }

    @Override
    @Transactional
    public OrcamentoDTO salvar(Long id, OrcamentoRequest req) {
        OrcamentoModel o = repository.buscarPorIdTravando(id).orElseThrow(OrcamentoService::naoEncontrado);
        exigirValido(validation.validarRequest(req, true));
        if (o.getStatus() != StatusOrcamento.RASCUNHO || o.getCongeladoEm() != null) {
            throw new HttpException(HttpStatus.CONFLICT, MSG_SOMENTE_LEITURA);
        }
        if (req.versao() != o.getVersao()) {
            throw new HttpException(HttpStatus.CONFLICT, MSG_CONFLITO, dto(o));
        }
        boolean trocouCliente = !java.util.Objects.equals(req.clienteId(), o.getClienteId());
        ClienteModel cliente = trocouCliente ? exigirClienteAtivo(req.clienteId())
                : clientes.buscarPorId(o.getClienteId()).orElse(null);
        List<OrcamentoRequest.ItemRequest> pedidos = exigirItens(req);
        List<OrcamentoItemModel> atuais = repository.itensAtivos(id);
        Map<Long, OrcamentoItemModel> porId = new HashMap<>();
        atuais.forEach(i -> porId.put(i.getId(), i));
        List<OrcamentoItemModel> itens = montarItens(pedidos, porId, id);

        o.setClienteId(req.clienteId());
        o.setDescricao(OrcamentoValidation.descricao(req.descricao()));
        o.setPercentualInstalacao(req.percentualInstalacao() == null ? o.getPercentualInstalacao() : percentual(req));
        o.setValidadeDias(req.validadeDias() == null ? o.getValidadeDias() : validade(req));
        if (req.desconto() != null) {
            o.setDesconto(OrcamentoValidation.lerDesconto(req.desconto()));
        }
        if (req.formaPagamento() != null) {
            o.setFormaPagamento(FormaPagamento.ler(req.formaPagamento()));
        }
        // HU-29: escolha explícita vale; sem ela, trocar o cliente marca; CNPJ fica sempre marcado
        boolean solicitar = req.solicitarNf() != null ? req.solicitarNf() : (trocouCliente || o.isSolicitarNf());
        o.setSolicitarNf(solicitar || ehCnpj(cliente));
        aplicarTotais(o, itens);
        repository.atualizar(o);

        Set<Long> mantidos = new HashSet<>();
        for (OrcamentoItemModel item : itens) {
            if (item.getId() != null) {
                mantidos.add(item.getId());
            }
            persistirItem(item);
        }
        for (OrcamentoItemModel antigo : atuais) {
            if (!mantidos.contains(antigo.getId())) {
                repository.inativarItem(antigo.getId());
                esquadrias.descartar(antigo.getId());
            }
        }
        return dto(repository.buscarPorId(id).orElseThrow());
    }

    @Override
    @Transactional
    public OrcamentoDTO definirSolicitarNf(Long id, Boolean solicitar) {
        OrcamentoModel o = repository.buscarPorIdTravando(id).orElseThrow(OrcamentoService::naoEncontrado);
        if (solicitar == null) {
            throw new CamposInvalidosException("Informe se a nota fiscal será solicitada.",
                    List.of(new ErroCampo("solicitarNf", "Informe se a nota fiscal será solicitada.")));
        }
        if (o.getStatus() == StatusOrcamento.RECUSADO) {
            throw new HttpException(HttpStatus.CONFLICT, MSG_NF_RECUSADO);
        }
        if (!solicitar && ehCnpj(clientes.buscarPorId(o.getClienteId()).orElse(null))) {
            throw new NegocioException(MSG_NF_PJ);
        }
        repository.definirSolicitarNf(id, solicitar);
        return dto(repository.buscarPorId(id).orElseThrow());
    }

    private static boolean ehCnpj(ClienteModel c) {
        return c != null && br.com.artevidros.business.clientes.DocumentoFiscal.CNPJ
                .equals(br.com.artevidros.business.clientes.DocumentoFiscal.tipo(c.getDocumento()));
    }

    @Override
    @Transactional
    public OrcamentoDTO definirConclusao(Long id, String dataTexto) {
        OrcamentoModel o = repository.buscarPorIdTravando(id).orElseThrow(OrcamentoService::naoEncontrado);
        if (o.getStatus() != StatusOrcamento.APROVADO) {
            throw new HttpException(HttpStatus.UNPROCESSABLE_ENTITY, MSG_CONCLUSAO_STATUS);
        }
        java.time.LocalDate data = null;
        if (dataTexto != null && !dataTexto.isBlank()) {
            try {
                data = java.time.LocalDate.parse(dataTexto.trim());
            } catch (java.time.format.DateTimeParseException e) {
                throw conclusaoInvalida();
            }
            java.time.ZoneId fuso = br.com.artevidros.business.propostas.ValidadeProposta.FUSO;
            java.time.LocalDate hoje = java.time.LocalDate.now(fuso);
            java.time.LocalDate aprovacao = o.getDecididoEm() == null ? null
                    : o.getDecididoEm().atZoneSameInstant(fuso).toLocalDate();
            if (data.isAfter(hoje) || (aprovacao != null && data.isBefore(aprovacao))) {
                throw conclusaoInvalida();
            }
        }
        repository.definirDataConclusao(id, data);
        return dto(repository.buscarPorId(id).orElseThrow());
    }

    private static CamposInvalidosException conclusaoInvalida() {
        return new CamposInvalidosException(MSG_CONCLUSAO_DATA, List.of(new ErroCampo("dataConclusao", MSG_CONCLUSAO_DATA)));
    }

    /** Grava o item e, conforme o tipo, grava ou descarta a esquadria dele. */
    private void persistirItem(OrcamentoItemModel item) {
        if (item.getId() == null) {
            item.setId(repository.inserirItem(item));
        } else {
            repository.atualizarItem(item);
        }
        if (item.getEsquadria() != null) {
            esquadrias.gravar(item.getId(), item.getEsquadria());
        } else {
            esquadrias.descartar(item.getId());
        }
    }

    @Override
    @Transactional
    public void congelar(Long id) {
        repository.buscarPorIdTravando(id).orElseThrow(OrcamentoService::naoEncontrado);
        repository.congelar(id);
    }

    @Override
    @Transactional
    public Optional<EstadoSincronizacao> travarParaSincronizacao(Long id, UUID idLocal) {
        Optional<Long> alvo = id != null ? Optional.of(id)
                : idLocal == null ? Optional.empty() : repository.buscarPorIdLocal(idLocal).map(OrcamentoModel::getId);
        return alvo.flatMap(repository::buscarPorIdTravando).map(o -> new EstadoSincronizacao(o.getId(), o.getVersao(),
                o.getStatus(), o.getCongeladoEm() != null, o.getEditadoEm(), o.getIdLocal().toString()));
    }

    @Override
    public List<RascunhoSincronizado> rascunhosDesde(java.time.OffsetDateTime desde) {
        return repository.rascunhosDesde(desde).stream().map(o -> new RascunhoSincronizado(dto(o), o.getEditadoEm()))
                .toList();
    }

    @Override
    public List<Long> idsForaDeRascunhoDesde(java.time.OffsetDateTime desde) {
        return repository.idsForaDeRascunhoDesde(desde);
    }

    @Override
    @Transactional
    public void registrarEdicao(Long id, java.time.OffsetDateTime editadoEm) {
        repository.definirEditadoEm(id, editadoEm);
    }

    private OrcamentoDTO dto(OrcamentoModel o) {
        List<OrcamentoItemModel> itens = repository.itensAtivos(o.getId());
        for (OrcamentoItemModel item : itens) {
            if (item.getTipo() == TipoItemOrcamento.ESQUADRIA) {
                esquadrias.carregar(item.getId()).ifPresent(item::setEsquadria);
            }
        }
        return mapper.toDto(o, itens);
    }

    private ClienteModel exigirClienteAtivo(Long clienteId) {
        Optional<ClienteModel> c = clienteId == null ? Optional.empty() : clientes.buscarPorId(clienteId);
        if (c.isEmpty() || !c.get().isAtivo()) {
            throw new NegocioException(MSG_CLIENTE);
        }
        return c.get();
    }

    private static List<OrcamentoRequest.ItemRequest> exigirItens(OrcamentoRequest req) {
        if (req.itens() == null || req.itens().isEmpty()) {
            throw new NegocioException(MSG_SEM_ITEM);
        }
        return req.itens();
    }

    private BigDecimal percentual(OrcamentoRequest req) {
        return req.percentualInstalacao() == null ? propriedades.instalacaoPadraoPercentual()
                : OrcamentoValidation.lerPercentual(req.percentualInstalacao());
    }

    private int validade(OrcamentoRequest req) {
        return req.validadeDias() == null ? propriedades.validadePadraoDias()
                : OrcamentoValidation.lerValidade(req.validadeDias());
    }

    /**
     * Monta os itens com o nome e o preço vigentes do material, recalculando tudo no servidor. Item com {@code id} deve
     * ser um dos itens ativos do orçamento ({@code existentes}); sem {@code id}, é novo.
     */
    private List<OrcamentoItemModel> montarItens(List<OrcamentoRequest.ItemRequest> pedidos,
            Map<Long, OrcamentoItemModel> existentes, Long orcamentoId) {
        List<OrcamentoItemModel> itens = new ArrayList<>();
        Set<Long> usados = new HashSet<>();
        int posicao = 1;
        for (OrcamentoRequest.ItemRequest p : pedidos) {
            MaterialModel material = vidroAtivo(p.materialId());
            OrcamentoItemModel item = new OrcamentoItemModel();
            if (p.id() != null) {
                if (!existentes.containsKey(p.id()) || !usados.add(p.id())) {
                    throw new NegocioException(MSG_ITEM);
                }
                item.setId(p.id());
            }
            item.setOrcamentoId(orcamentoId);
            item.setPosicao(posicao++);
            boolean esquadria = "ESQUADRIA".equals(p.tipo());
            item.setTipo(esquadria ? TipoItemOrcamento.ESQUADRIA : TipoItemOrcamento.VIDRO);
            item.setMaterialId(material.getId());
            item.setVidroNome(material.getNome());
            item.setVidroPrecoM2(material.getPreco());
            item.setLarguraCm(OrcamentoValidation.lerMedida(p.larguraCm()));
            item.setAlturaCm(OrcamentoValidation.lerMedida(p.alturaCm()));
            item.setQuantidade(OrcamentoValidation.lerQuantidade(p.quantidade()));
            if (esquadria) {
                IEsquadriaService.Calculada c = esquadrias.calcular(p.esquadria(), item.getLarguraCm(),
                        item.getAlturaCm(), item.getQuantidade(), material.getPreco());
                item.setEsquadria(c.snapshot());
                item.setAreaM2(c.resultado().area());
                item.setValorVidro(c.resultado().valorVidro());
                item.setValorItem(c.resultado().valorItem());
            } else {
                ResultadoVidro r = CalculoVidro.calcular(item.getLarguraCm(), item.getAlturaCm(), item.getQuantidade(),
                        material.getPreco());
                item.setAreaM2(r.area());
                item.setValorVidro(r.valor());
                item.setValorItem(r.valor());
                aplicarProduto(item, p, p.id() == null ? null : existentes.get(p.id()));
            }
            itens.add(item);
        }
        return itens;
    }

    /** Escolhas do pedido; sem elas, o item mantém o que já estava gravado (HU-36, research D4). Não mexe no valor. */
    private static void aplicarProduto(OrcamentoItemModel item, OrcamentoRequest.ItemRequest p, OrcamentoItemModel atual) {
        if (p.produto() != null) {
            item.setProduto(p.produto());
            item.setModeloPeca(p.modeloPeca());
            item.setNumFolhas(OrcamentoValidation.lerQuantidade(p.folhas()));
            item.setCorFerragem(p.corFerragem() == null ? CatalogoProduto.COR_PADRAO : p.corFerragem());
        } else if (atual != null) {
            item.setProduto(atual.getProduto());
            item.setModeloPeca(atual.getModeloPeca());
            item.setNumFolhas(atual.getNumFolhas());
            item.setCorFerragem(atual.getCorFerragem());
        }
    }

    private MaterialModel vidroAtivo(Long materialId) {
        Optional<MaterialModel> m = materialId == null ? Optional.empty() : materiais.buscarPorId(materialId);
        if (m.isEmpty() || !m.get().isAtivo() || m.get().getCategoria() != CategoriaMaterial.VIDRO
                || m.get().getUnidade() != UnidadeMaterial.M2) {
            throw new NegocioException(MSG_MATERIAL);
        }
        return m.get();
    }

    private static void aplicarTotais(OrcamentoModel o, List<OrcamentoItemModel> itens) {
        ResultadoOrcamento t = CalculoOrcamento.calcular(
                itens.stream().map(i -> new ItemCalculado(i.getAreaM2(), i.getValorItem())).toList(),
                o.getPercentualInstalacao(), null);
        // o desconto gravado pode ficar maior que o novo subtotal quando os itens mudam: recusa com a mensagem do desconto
        if (!CalculoOrcamento.descontoValido(o.getDesconto(), t.valorItens(), t.valorInstalacao())) {
            throw new CamposInvalidosException(OrcamentoValidation.MSG_DESCONTO,
                    List.of(new ErroCampo("desconto", OrcamentoValidation.MSG_DESCONTO)));
        }
        t = CalculoOrcamento.calcular(
                itens.stream().map(i -> new ItemCalculado(i.getAreaM2(), i.getValorItem())).toList(),
                o.getPercentualInstalacao(), o.getDesconto());
        o.setAreaTotalM2(t.areaTotal());
        o.setValorItens(t.valorItens());
        o.setValorInstalacao(t.valorInstalacao());
        o.setValorTotal(t.valorTotal());
    }

    private static HttpException naoEncontrado() {
        return new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADO);
    }

    private static void exigirValido(List<ErroCampo> erros) {
        if (!erros.isEmpty()) {
            throw new CamposInvalidosException(erros.get(0).mensagem(), erros);
        }
    }
}
