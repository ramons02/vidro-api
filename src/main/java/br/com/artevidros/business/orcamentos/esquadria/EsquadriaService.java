package br.com.artevidros.business.orcamentos.esquadria;

import br.com.artevidros.business.cores.CorAluminioModel;
import br.com.artevidros.business.cores.ICorAluminioRepository;
import br.com.artevidros.business.linhasaluminio.ILinhaAluminioRepository;
import br.com.artevidros.business.linhasaluminio.LinhaAluminioModel;
import br.com.artevidros.business.orcamentos.OrcamentoRequest;
import br.com.artevidros.business.orcamentos.calculo.CalculoEsquadria;
import br.com.artevidros.business.orcamentos.calculo.Corte;
import br.com.artevidros.business.orcamentos.calculo.ParametrosEsquadria;
import br.com.artevidros.business.orcamentos.calculo.ResultadoEsquadria;
import br.com.artevidros.business.tipologias.CategoriaTipologia;
import br.com.artevidros.business.tipologias.ITipologiaRepository;
import br.com.artevidros.business.tipologias.TipologiaModel;
import br.com.artevidros.core.exceptions.NegocioException;
import java.math.BigDecimal;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class EsquadriaService implements IEsquadriaService {
    static final String MSG_TIPOLOGIA = "Tipologia inválida. Escolha uma tipologia de alumínio.";
    static final String MSG_LINHA = "Linha inativa. Escolha outra linha.";
    static final String MSG_COR = "Cor inválida.";

    private final IEsquadriaRepository repository;
    private final ITipologiaRepository tipologias;
    private final ILinhaAluminioRepository linhas;
    private final ICorAluminioRepository cores;

    public EsquadriaService(IEsquadriaRepository repository, ITipologiaRepository tipologias,
            ILinhaAluminioRepository linhas, ICorAluminioRepository cores) {
        this.repository = repository;
        this.tipologias = tipologias;
        this.linhas = linhas;
        this.cores = cores;
    }

    @Override
    public Calculada calcular(OrcamentoRequest.EsquadriaRequest req, BigDecimal larguraCm, BigDecimal alturaCm,
            int quantidade, BigDecimal precoM2Vidro) {
        TipologiaModel tipologia = tipologias.buscarPorId(req.tipologiaId())
                .filter(t -> t.isAtivo() && t.getCategoria() == CategoriaTipologia.ALUMINIO)
                .orElseThrow(() -> new NegocioException(MSG_TIPOLOGIA));
        LinhaAluminioModel linha = linhas.buscarPorId(req.linhaId()).filter(LinhaAluminioModel::isAtivo)
                .orElseThrow(() -> new NegocioException(MSG_LINHA));
        CorAluminioModel cor = cores.buscarPorId(req.corId()).filter(CorAluminioModel::isAtivo)
                .orElseThrow(() -> new NegocioException(MSG_COR));

        ParametrosEsquadria p = ParametrosEsquadria.resolver(tipologia.getFolhas(), Boolean.TRUE.equals(tipologia.getMeiaEsquadria()),
                linha.getId(), linha.getNome(), linha.getPrecoMetro(), linha.getTrespasseCm(), linha.getDescontoAlturaCm(),
                tipologia.getLinhaAluminioId(), tipologia.getTrespasseCm(), tipologia.getDescontoAlturaCm());
        ResultadoEsquadria r = CalculoEsquadria.calcular(larguraCm, alturaCm, quantidade, p, precoM2Vidro);

        ItemEsquadriaModel s = new ItemEsquadriaModel();
        s.setTipologiaId(tipologia.getId());
        s.setTipologiaNome(tipologia.getNome());
        s.setLinhaId(linha.getId());
        s.setLinhaNome(linha.getNome());
        s.setCorId(cor.getId());
        s.setCorNome(cor.getNome());
        s.setNumFolhas(p.folhas());
        s.setMarcoMeiaEsquadria(p.meiaEsquadria());
        s.setPrecoMetro(p.precoMetro());
        s.setTrespasseCm(p.trespasseCm());
        s.setDescontoAlturaCm(p.descontoAlturaCm());
        s.setPerfilTotalM(r.perfilTotalM());
        s.setValorPerfil(r.valorPerfil());
        for (Corte c : r.cortes()) {
            CorteModel m = new CorteModel();
            m.setOrdem(c.ordem());
            m.setPeca(c.peca());
            m.setPerfil(c.perfil());
            m.setQuantidade(c.quantidade());
            m.setMedidaCm(c.medidaCm());
            m.setAnguloGraus(c.anguloGraus());
            s.getCortes().add(m);
        }
        return new Calculada(s, r);
    }

    @Override
    public void gravar(long itemId, ItemEsquadriaModel snapshot) {
        repository.substituir(itemId, snapshot);
    }

    @Override
    public void descartar(long itemId) {
        repository.descartar(itemId);
    }

    @Override
    public Optional<ItemEsquadriaModel> carregar(long itemId) {
        return repository.buscarPorItem(itemId);
    }
}
