package br.com.artevidros.business.projeto3d;

import br.com.artevidros.business.contratos.EmpresaProperties;
import br.com.artevidros.business.orcamentos.IOrcamentoRepository;
import br.com.artevidros.business.orcamentos.StatusOrcamento;
import br.com.artevidros.business.projeto3d.dto.AmbientePublicoDTO;
import br.com.artevidros.business.projeto3d.dto.EstadoProjeto3dDTO;
import br.com.artevidros.business.projeto3d.dto.FotoAmbienteDTO;
import br.com.artevidros.business.projeto3d.dto.PosicaoAmbienteDTO;
import br.com.artevidros.business.projeto3d.dto.PosicaoRequest;
import br.com.artevidros.business.projeto3d.dto.Projeto3dLinkDTO;
import br.com.artevidros.business.projeto3d.dto.Projeto3dPublicoDTO;
import br.com.artevidros.business.projeto3d.fonte.OrcamentoProjeto3dConsulta;
import br.com.artevidros.business.propostas.ArmazenamentoArquivos;
import br.com.artevidros.core.exceptions.HttpException;
import br.com.artevidros.core.exceptions.NegocioException;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Projeto3dService implements IProjeto3dService {
    static final String MSG_NAO_ENCONTRADO = "Orçamento não encontrado.";
    static final String MSG_DESATIVADO = "O link 3D está desativado. Gere um novo link.";
    static final String MSG_TAMANHO = "Tamanho inválido.";
    static final String MSG_RECUSADO = "Orçamento recusado não pode ser alterado.";
    static final String MSG_SEM_FOTO = "Anexe a foto do local antes de posicionar a peça.";
    static final String MSG_ITEM = "O item não pertence ao orçamento.";
    static final String MSG_POSICAO = "Posição inválida.";
    static final String MSG_FOTO_NAO_ENCONTRADA = "Foto não encontrada.";
    static final String MSG_FALHA_FOTO = "Não foi possível salvar a foto. Tente novamente.";

    private static final Logger LOG = LoggerFactory.getLogger(Projeto3dService.class);
    private static final Pattern FORMATO_TOKEN = Pattern.compile("[A-Za-z0-9_-]{43}");

    private final IProjeto3dRepository repository;
    private final IOrcamentoRepository orcamentos;
    private final OrcamentoProjeto3dConsulta itens;
    private final TokenGerador tokens;
    private final QrCodeService qrCode;
    private final EmpresaProperties empresa;
    private final ArmazenamentoArquivos arquivos;
    private final String urlPublica;

    public Projeto3dService(IProjeto3dRepository repository, IOrcamentoRepository orcamentos, OrcamentoProjeto3dConsulta itens,
            TokenGerador tokens, QrCodeService qrCode, EmpresaProperties empresa,
            ArmazenamentoArquivos arquivos, @Value("${arte-vidros.url-publica}") String urlPublica) {
        this.repository = repository;
        this.orcamentos = orcamentos;
        this.itens = itens;
        this.tokens = tokens;
        this.qrCode = qrCode;
        this.empresa = empresa;
        this.arquivos = arquivos;
        this.urlPublica = urlPublica.endsWith("/") ? urlPublica.substring(0, urlPublica.length() - 1) : urlPublica;
    }

    @Override
    @Transactional(readOnly = true)
    public EstadoProjeto3dDTO estado(long orcamentoId) {
        exigirOrcamento(orcamentoId);
        Optional<Projeto3dLinkModel> vigente = repository.vigente(orcamentoId);
        Optional<Projeto3dAmbienteModel> ambiente = repository.ambiente(orcamentoId);
        FotoAmbienteDTO foto = ambiente.map(a -> new FotoAmbienteDTO(a.getLarguraPx(), a.getAlturaPx())).orElse(null);
        PosicaoAmbienteDTO posicao = ambiente.filter(Projeto3dAmbienteModel::temPosicao)
                .map(a -> new PosicaoAmbienteDTO(a.getItemId(), a.getPosX(), a.getPosY(), a.getLarguraRel(), a.getRotacaoGraus(),
                        a.getGiroGraus()))
                .orElse(null);
        if (vigente.isPresent()) {
            return new EstadoProjeto3dDTO("VIGENTE", url(vigente.get().getToken()), foto, posicao);
        }
        return new EstadoProjeto3dDTO(repository.temHistorico(orcamentoId) ? "DESATIVADO" : "NAO_CRIADO", null, foto, posicao);
    }

    @Override
    @Transactional
    public ResultadoLink obterOuCriar(long orcamentoId, long usuarioId) {
        travarOrcamento(orcamentoId);
        Optional<Projeto3dLinkModel> vigente = repository.vigente(orcamentoId);
        if (vigente.isPresent()) {
            return new ResultadoLink(paraDto(vigente.get()), false);
        }
        if (repository.temHistorico(orcamentoId)) {
            throw new NegocioException(MSG_DESATIVADO);
        }
        return new ResultadoLink(paraDto(criar(orcamentoId, usuarioId)), true);
    }

    @Override
    @Transactional
    public byte[] qrCodePng(long orcamentoId, Integer tamanho, long usuarioId) {
        int lado = tamanho == null ? QrCodeService.TAMANHO_PADRAO : tamanho;
        if (lado < QrCodeService.TAMANHO_MINIMO || lado > QrCodeService.TAMANHO_MAXIMO) {
            throw new HttpException(HttpStatus.BAD_REQUEST, MSG_TAMANHO);
        }
        ResultadoLink r = obterOuCriar(orcamentoId, usuarioId);
        return qrCode.png(r.link().url(), lado);
    }

    @Override
    @Transactional
    public void desativar(long orcamentoId) {
        travarOrcamento(orcamentoId);
        repository.desativar(orcamentoId);
    }

    @Override
    @Transactional
    public Projeto3dLinkDTO renovar(long orcamentoId, long usuarioId) {
        travarOrcamento(orcamentoId);
        repository.desativar(orcamentoId);
        return paraDto(criar(orcamentoId, usuarioId));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Projeto3dPublicoDTO> publico(String token) {
        if (token == null || !FORMATO_TOKEN.matcher(token).matches()) {
            return Optional.empty();
        }
        return repository.orcamentoDoTokenVigente(token)
                .map(id -> new Projeto3dPublicoDTO(empresa.nome(), itens.itens(id), ambientePublico(id)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FotoArquivo> fotoPublica(String token) {
        if (token == null || !FORMATO_TOKEN.matcher(token).matches()) {
            return Optional.empty();
        }
        return repository.orcamentoDoTokenVigente(token).flatMap(repository::ambiente)
                .filter(Projeto3dAmbienteModel::temPosicao).flatMap(this::lerFoto);
    }

    @Override
    @Transactional
    public FotoAmbienteDTO salvarFoto(long orcamentoId, byte[] conteudo) {
        exigirAlteravel(orcamentoId);
        FotoAmbiente.Regravada foto = FotoAmbiente.regravar(conteudo);
        String anterior = repository.ambiente(orcamentoId).map(Projeto3dAmbienteModel::getCaminho).orElse(null);
        String caminho = "projeto3d/orcamento-" + orcamentoId + "-" + tokens.gerar() + "." + foto.extensao();
        try {
            arquivos.gravar(caminho, foto.bytes());
        } catch (IOException | RuntimeException e) {
            throw new HttpException(HttpStatus.INTERNAL_SERVER_ERROR, MSG_FALHA_FOTO);
        }
        repository.gravarAmbiente(orcamentoId, caminho, foto.larguraPx(), foto.alturaPx());
        apagarArquivo(anterior);
        return new FotoAmbienteDTO(foto.larguraPx(), foto.alturaPx());
    }

    @Override
    @Transactional(readOnly = true)
    public FotoArquivo foto(long orcamentoId) {
        exigirOrcamento(orcamentoId);
        return repository.ambiente(orcamentoId).flatMap(this::lerFoto)
                .orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_FOTO_NAO_ENCONTRADA));
    }

    @Override
    @Transactional
    public void excluirFoto(long orcamentoId) {
        exigirAlteravel(orcamentoId);
        Optional<Projeto3dAmbienteModel> ambiente = repository.ambiente(orcamentoId);
        repository.excluirAmbiente(orcamentoId);
        ambiente.ifPresent(a -> apagarArquivo(a.getCaminho()));
    }

    @Override
    @Transactional
    public void salvarPosicao(long orcamentoId, PosicaoRequest req) {
        exigirAlteravel(orcamentoId);
        BigDecimal x = fracao(req == null ? null : req.x(), false);
        BigDecimal y = fracao(req == null ? null : req.y(), false);
        BigDecimal largura = fracao(req == null ? null : req.largura(), true);
        BigDecimal rotacao = graus(req == null ? null : req.rotacao(), 45);
        BigDecimal giro = graus(req == null ? null : req.giro(), 60);
        if (req.itemId() == null) {
            throw new HttpException(HttpStatus.BAD_REQUEST, MSG_POSICAO);
        }
        if (repository.ambiente(orcamentoId).isEmpty()) {
            throw new NegocioException(MSG_SEM_FOTO);
        }
        if (!repository.itemAtivoDoOrcamento(orcamentoId, req.itemId())) {
            throw new NegocioException(MSG_ITEM);
        }
        repository.salvarPosicao(orcamentoId, req.itemId(), x, y, largura, rotacao, giro);
    }

    @Override
    @Transactional
    public Optional<byte[]> qrCodeParaProposta(long orcamentoId, Long usuarioId) {
        try {
            Optional<Projeto3dLinkModel> vigente = repository.vigente(orcamentoId);
            Projeto3dLinkModel link;
            if (vigente.isPresent()) {
                link = vigente.get();
            } else if (usuarioId == null || repository.temHistorico(orcamentoId)) {
                return Optional.empty();
            } else {
                travarOrcamento(orcamentoId);
                link = repository.vigente(orcamentoId).orElseGet(() -> criar(orcamentoId, usuarioId));
            }
            return Optional.of(qrCode.png(url(link.getToken()), QrCodeService.TAMANHO_PADRAO));
        } catch (RuntimeException e) {
            LOG.warn("O QR Code da proposta {} não pôde ser gerado; o PDF segue sem ele.", orcamentoId);
            return Optional.empty();
        }
    }

    @Override
    @Transactional
    public Optional<String> urlParaEnvio(long orcamentoId, Long usuarioId) {
        try {
            Optional<Projeto3dLinkModel> vigente = repository.vigente(orcamentoId);
            if (vigente.isPresent()) {
                return Optional.of(url(vigente.get().getToken()));
            }
            if (usuarioId == null || repository.temHistorico(orcamentoId)) {
                return Optional.empty();
            }
            travarOrcamento(orcamentoId);
            return Optional.of(url(repository.vigente(orcamentoId).orElseGet(() -> criar(orcamentoId, usuarioId)).getToken()));
        } catch (RuntimeException e) {
            LOG.warn("O link 3D do orçamento {} não pôde ser obtido; a mensagem segue sem ele.", orcamentoId);
            return Optional.empty();
        }
    }

    private AmbientePublicoDTO ambientePublico(long orcamentoId) {
        Optional<Projeto3dAmbienteModel> ambiente = repository.ambiente(orcamentoId).filter(Projeto3dAmbienteModel::temPosicao)
                .filter(a -> arquivos.existe(a.getCaminho()));
        if (ambiente.isEmpty()) {
            return null;
        }
        Projeto3dAmbienteModel a = ambiente.get();
        List<Long> ids = itens.idsDosItens(orcamentoId);
        int indice = ids.indexOf(a.getItemId());
        if (indice < 0) {
            return null;
        }
        return new AmbientePublicoDTO(indice, a.getPosX(), a.getPosY(), a.getLarguraRel(), a.getRotacaoGraus(), a.getGiroGraus(),
                a.getLarguraPx(), a.getAlturaPx());
    }

    private Optional<FotoArquivo> lerFoto(Projeto3dAmbienteModel a) {
        try {
            return arquivos.ler(a.getCaminho()).map(b -> new FotoArquivo(b, a.getCaminho().endsWith(".png") ? "image/png" : "image/jpeg"));
        } catch (IOException | RuntimeException e) {
            return Optional.empty();
        }
    }

    private void apagarArquivo(String caminho) {
        if (caminho == null) {
            return;
        }
        try {
            arquivos.excluir(caminho);
        } catch (IOException | RuntimeException e) {
            LOG.warn("Não foi possível apagar um arquivo de foto do projeto 3D.");
        }
    }

    /** Orçamento existente e fora de Recusado: foto e posição podem mudar em qualquer outra situação (FR-010). */
    private void exigirAlteravel(long orcamentoId) {
        travarOrcamento(orcamentoId);
        if (orcamentos.buscarPorId(orcamentoId).orElseThrow().getStatus() == StatusOrcamento.RECUSADO) {
            throw new HttpException(HttpStatus.CONFLICT, MSG_RECUSADO);
        }
    }

    /** Fração da foto entre 0 e 1 (a largura, maior que 0), com 5 casas e HALF_UP, como no banco. */
    private static BigDecimal fracao(BigDecimal v, boolean positivo) {
        if (v == null || v.compareTo(BigDecimal.ONE) > 0 || (positivo ? v.signum() <= 0 : v.signum() < 0)) {
            throw new HttpException(HttpStatus.BAD_REQUEST, MSG_POSICAO);
        }
        BigDecimal r = v.setScale(5, RoundingMode.HALF_UP);
        if (positivo && r.signum() <= 0) {
            throw new HttpException(HttpStatus.BAD_REQUEST, MSG_POSICAO);
        }
        return r;
    }

    /** Ângulo em graus dentro de -limite e +limite, com 1 casa e HALF_UP, como no banco. */
    private static BigDecimal graus(BigDecimal v, int limite) {
        if (v == null || v.abs().compareTo(BigDecimal.valueOf(limite)) > 0) {
            throw new HttpException(HttpStatus.BAD_REQUEST, MSG_POSICAO);
        }
        return v.setScale(1, RoundingMode.HALF_UP);
    }

    private Projeto3dLinkModel criar(long orcamentoId, long usuarioId) {
        return repository.inserir(orcamentoId, tokens.gerar(), usuarioId);
    }

    private void exigirOrcamento(long orcamentoId) {
        orcamentos.buscarPorId(orcamentoId).orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADO));
    }

    /** Serializa as operações sobre o mesmo orçamento: um só link vigente mesmo com chamadas simultâneas. */
    private void travarOrcamento(long orcamentoId) {
        orcamentos.buscarPorIdTravando(orcamentoId)
                .orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADO));
    }

    private String url(String token) {
        return urlPublica + "/3d/" + token;
    }

    private Projeto3dLinkDTO paraDto(Projeto3dLinkModel m) {
        return new Projeto3dLinkDTO(m.getOrcamentoId(), url(m.getToken()), m.getDataHoraCriacao(), m.isAtivo());
    }
}
