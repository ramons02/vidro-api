package br.com.artevidros.business.projeto3d;

import br.com.artevidros.business.contratos.EmpresaProperties;
import br.com.artevidros.business.orcamentos.IOrcamentoRepository;
import br.com.artevidros.business.projeto3d.dto.EstadoProjeto3dDTO;
import br.com.artevidros.business.projeto3d.dto.Projeto3dLinkDTO;
import br.com.artevidros.business.projeto3d.dto.Projeto3dPublicoDTO;
import br.com.artevidros.business.projeto3d.fonte.OrcamentoProjeto3dConsulta;
import br.com.artevidros.core.exceptions.HttpException;
import br.com.artevidros.core.exceptions.NegocioException;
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

    private static final Logger LOG = LoggerFactory.getLogger(Projeto3dService.class);
    private static final Pattern FORMATO_TOKEN = Pattern.compile("[A-Za-z0-9_-]{43}");

    private final IProjeto3dRepository repository;
    private final IOrcamentoRepository orcamentos;
    private final OrcamentoProjeto3dConsulta itens;
    private final TokenGerador tokens;
    private final QrCodeService qrCode;
    private final EmpresaProperties empresa;
    private final String urlPublica;

    public Projeto3dService(IProjeto3dRepository repository, IOrcamentoRepository orcamentos, OrcamentoProjeto3dConsulta itens,
            TokenGerador tokens, QrCodeService qrCode, EmpresaProperties empresa,
            @Value("${app.url-publica}") String urlPublica) {
        this.repository = repository;
        this.orcamentos = orcamentos;
        this.itens = itens;
        this.tokens = tokens;
        this.qrCode = qrCode;
        this.empresa = empresa;
        this.urlPublica = urlPublica.endsWith("/") ? urlPublica.substring(0, urlPublica.length() - 1) : urlPublica;
    }

    @Override
    @Transactional(readOnly = true)
    public EstadoProjeto3dDTO estado(long orcamentoId) {
        exigirOrcamento(orcamentoId);
        Optional<Projeto3dLinkModel> vigente = repository.vigente(orcamentoId);
        if (vigente.isPresent()) {
            return new EstadoProjeto3dDTO("VIGENTE", url(vigente.get().getToken()));
        }
        return new EstadoProjeto3dDTO(repository.temHistorico(orcamentoId) ? "DESATIVADO" : "NAO_CRIADO", null);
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
                .map(id -> new Projeto3dPublicoDTO(empresa.nome(), itens.itens(id)));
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
