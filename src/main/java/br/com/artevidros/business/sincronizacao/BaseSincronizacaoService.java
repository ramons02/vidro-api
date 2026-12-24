package br.com.artevidros.business.sincronizacao;

import br.com.artevidros.business.clientes.ClienteModel;
import br.com.artevidros.business.clientes.IClienteRepository;
import br.com.artevidros.business.linhasaluminio.ILinhaAluminioRepository;
import br.com.artevidros.business.linhasaluminio.LinhaAluminioModel;
import br.com.artevidros.business.materiais.IMaterialRepository;
import br.com.artevidros.business.materiais.MaterialModel;
import br.com.artevidros.business.orcamentos.IOrcamentoService;
import br.com.artevidros.business.sincronizacao.BaseSincronizacaoDTO.Aviso;
import br.com.artevidros.business.sincronizacao.BaseSincronizacaoDTO.ClienteBase;
import br.com.artevidros.business.sincronizacao.BaseSincronizacaoDTO.LinhaBase;
import br.com.artevidros.business.sincronizacao.BaseSincronizacaoDTO.MaterialBase;
import br.com.artevidros.business.sincronizacao.BaseSincronizacaoDTO.Removidos;
import br.com.artevidros.business.tipologias.ITipologiaRepository;
import br.com.artevidros.business.tipologias.TipologiaDTO;
import br.com.artevidros.business.tipologias.TipologiaMapper;
import br.com.artevidros.business.tipologias.TipologiaModel;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BaseSincronizacaoService implements IBaseSincronizacaoService {

    static final String MSG_ALTERADO_EM_OUTRO_APARELHO = "Este orçamento foi alterado em outro aparelho.";

    private final IClienteRepository clientes;
    private final IMaterialRepository materiais;
    private final ILinhaAluminioRepository linhas;
    private final ITipologiaRepository tipologias;
    private final TipologiaMapper tipologiaMapper;
    private final IOrcamentoService orcamentos;
    private final IRemocaoSincronizacaoRepository remocoes;
    private final IOperacaoSincronizadaRepository operacoes;
    private final RelogioSincronizacao relogio;

    public BaseSincronizacaoService(IClienteRepository clientes, IMaterialRepository materiais,
            ILinhaAluminioRepository linhas, ITipologiaRepository tipologias, TipologiaMapper tipologiaMapper,
            IOrcamentoService orcamentos, IRemocaoSincronizacaoRepository remocoes,
            IOperacaoSincronizadaRepository operacoes, RelogioSincronizacao relogio) {
        this.clientes = clientes;
        this.materiais = materiais;
        this.linhas = linhas;
        this.tipologias = tipologias;
        this.tipologiaMapper = tipologiaMapper;
        this.orcamentos = orcamentos;
        this.remocoes = remocoes;
        this.operacoes = operacoes;
        this.relogio = relogio;
    }

    /**
     * Linhas de alumínio e tipologias são catálogos pequenos e sem horário de alteração confiável: vão sempre inteiras,
     * e os inativos aparecem em {@code removidos}. Clientes e materiais vão só se alterados depois de {@code desde}.
     */
    @Override
    @Transactional(readOnly = true)
    public BaseSincronizacaoDTO montar(String desdeTexto, String dispositivoTexto) {
        OffsetDateTime desde = Entradas.data(desdeTexto);
        UUID dispositivo = Entradas.uuid(dispositivoTexto);
        OffsetDateTime geradaEm = relogio.agora();
        boolean incremental = desde != null;

        List<ClienteModel> todosClientes = clientes.listarTodosIncluindoInativos();
        List<MaterialModel> todosMateriais = materiais.listarTodosIncluindoInativos();
        List<LinhaAluminioModel> todasLinhas = linhas.listarTodosIncluindoInativos();
        List<TipologiaModel> todasTipologias = tipologias.listarTodosIncluindoInativos();

        List<ClienteBase> clientesBase = todosClientes.stream()
                .filter(c -> c.isAtivo() && alteradoDepois(c.getAtualizadoEm(), desde)).map(BaseSincronizacaoService::cliente)
                .toList();
        List<MaterialBase> materiaisBase = todosMateriais.stream()
                .filter(m -> m.isAtivo() && alteradoDepois(m.getAtualizadoEm(), desde)).map(BaseSincronizacaoService::material)
                .toList();
        List<LinhaBase> linhasBase = todasLinhas.stream().filter(LinhaAluminioModel::isAtivo)
                .map(BaseSincronizacaoService::linha).toList();
        List<TipologiaDTO> tipologiasBase = todasTipologias.stream().filter(TipologiaModel::isAtivo)
                .map(tipologiaMapper::toDto).toList();
        List<IOrcamentoService.RascunhoSincronizado> rascunhos = orcamentos.rascunhosDesde(desde);

        Removidos removidos = incremental ? new Removidos(
                removidos("clientes", desde, todosClientes, c -> !c.isAtivo() && alteradoDepois(c.getAtualizadoEm(), desde)),
                removidos("materiais", desde, todosMateriais, m -> !m.isAtivo() && alteradoDepois(m.getAtualizadoEm(), desde)),
                removidos("linhas", desde, todasLinhas, l -> !l.isAtivo()),
                removidos("tipologias", desde, todasTipologias, t -> !t.isAtivo()),
                orcamentos.idsForaDeRascunhoDesde(desde))
                : new Removidos(List.of(), List.of(), List.of(), List.of(), List.of());

        List<Aviso> avisos = incremental ? operacoes
                .orcamentosSubstituidosPorOutroAparelho(desde, dispositivo, OperacaoService.MSG_SUBSTITUIU)
                .stream().map(id -> new Aviso(id, MSG_ALTERADO_EM_OUTRO_APARELHO)).toList() : List.of();

        return new BaseSincronizacaoDTO(geradaEm, !incremental, clientesBase, materiaisBase, linhasBase, tipologiasBase,
                rascunhos, removidos, avisos);
    }

    private <T extends br.com.artevidros.core.domains.BaseModel> List<Long> removidos(String entidade, OffsetDateTime desde,
            List<T> todos, Predicate<T> inativoRecente) {
        List<Long> ids = new ArrayList<>(todos.stream().filter(inativoRecente).map(T::getId).toList());
        remocoes.removidosDesde(entidade, desde).stream().filter(id -> !ids.contains(id)).forEach(ids::add);
        return ids;
    }

    private static boolean alteradoDepois(OffsetDateTime alterado, OffsetDateTime desde) {
        return desde == null || alterado == null || alterado.isAfter(desde);
    }

    private static ClienteBase cliente(ClienteModel c) {
        return new ClienteBase(c.getId(), c.getNome(), c.getTelefone(), c.getEndereco(), c.getCidade(),
                br.com.artevidros.business.clientes.DocumentoFiscal.tipo(c.getDocumento()));
    }

    private static MaterialBase material(MaterialModel m) {
        return new MaterialBase(m.getId(), m.getNome(), m.getCategoria().name(), m.getUnidade().name(),
                texto(m.getPreco()), m.getEspessuraMm(), m.isTemperado());
    }

    private static LinhaBase linha(LinhaAluminioModel l) {
        return new LinhaBase(l.getId(), l.getNome(), texto(l.getPrecoMetro()), texto(l.getTrespasseCm()),
                texto(l.getDescontoAlturaCm()), texto(l.getDescontoVidroLarguraCm()), texto(l.getDescontoVidroAlturaCm()));
    }

    private static String texto(BigDecimal v) {
        return v == null ? null : v.toPlainString();
    }
}
