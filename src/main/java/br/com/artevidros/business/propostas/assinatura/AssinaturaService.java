package br.com.artevidros.business.propostas.assinatura;

import br.com.artevidros.business.orcamentos.IOrcamentoRepository;
import br.com.artevidros.business.orcamentos.IOrcamentoService;
import br.com.artevidros.business.orcamentos.OrcamentoDTO;
import br.com.artevidros.business.orcamentos.OrcamentoModel;
import br.com.artevidros.business.orcamentos.StatusOrcamento;
import br.com.artevidros.business.propostas.FormatoProposta;
import br.com.artevidros.business.propostas.IPropostaService;
import br.com.artevidros.core.exceptions.HttpException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Assinatura eletrônica da proposta (HU-14): uma por orçamento, imutável, sem mudar o status. */
@Service
public class AssinaturaService implements IAssinaturaService {
    static final String MSG_NAO_ENCONTRADO = "Orçamento não encontrado.";
    static final String MSG_ENVIE = "Envie a proposta para colher a assinatura.";
    static final String MSG_JA_ASSINADA = "Proposta já assinada.";
    static final String MSG_SEM_ASSINATURA = "Proposta ainda não assinada.";
    static final String MSG_FALHA = "Não foi possível registrar a assinatura. Tente novamente.";
    private static final int LIMITE_NOME = 120;
    private static final int LIMITE_APARELHO = 300;
    private static final int LIMITE_IP = 45;
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private final IOrcamentoRepository orcamentos;
    private final IOrcamentoService orcamentoService;
    private final IAssinaturaRepository repository;
    private final IPropostaService propostas;

    public AssinaturaService(IOrcamentoRepository orcamentos, IOrcamentoService orcamentoService,
            IAssinaturaRepository repository, IPropostaService propostas) {
        this.orcamentos = orcamentos;
        this.orcamentoService = orcamentoService;
        this.repository = repository;
        this.propostas = propostas;
    }

    @Override
    @Transactional
    public AssinaturaDTO assinar(Long orcamentoId, AssinaturaRequest req, String ip, String aparelho) {
        OrcamentoModel travado = orcamentos.buscarPorIdTravando(orcamentoId)
                .orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADO));
        if (travado.getStatus() != StatusOrcamento.ENVIADO && travado.getStatus() != StatusOrcamento.APROVADO) {
            throw new HttpException(HttpStatus.CONFLICT, MSG_ENVIE);
        }
        if (repository.existePara(orcamentoId)) {
            throw new HttpException(HttpStatus.CONFLICT, MSG_JA_ASSINADA);
        }
        byte[] png = ImagemAssinaturaValidador.validar(req == null ? null : req.imagemPng());
        OrcamentoDTO o = orcamentoService.buscarPorId(orcamentoId);

        String documentoHash = propostas.hashDocumento(orcamentoId);
        String imagemHash = sha256(png);
        OffsetDateTime assinadoEm = OffsetDateTime.now(FUSO).truncatedTo(ChronoUnit.SECONDS);

        AssinaturaModel a = new AssinaturaModel();
        a.setOrcamentoId(orcamentoId);
        a.setImagemPng(png);
        a.setImagemSha256(imagemHash);
        a.setDocumentoHash(documentoHash);
        a.setAssinadoEm(assinadoEm);
        a.setAssinadoPor(cortar(o.clienteNome(), LIMITE_NOME));
        a.setIp(cortar(ip, LIMITE_IP));
        a.setAparelho(cortar(aparelho, LIMITE_APARELHO));
        a.setCodigoVerificacao(CodigoVerificacao.calcular(documentoHash, imagemHash, assinadoEm.toInstant())
                .replace("-", ""));
        try {
            repository.inserir(a);
        } catch (DuplicateKeyException e) {
            throw new HttpException(HttpStatus.CONFLICT, MSG_JA_ASSINADA);
        }
        propostas.gerarVersaoAssinada(orcamentoId);
        return dto(repository.doOrcamento(orcamentoId)
                .orElseThrow(() -> new HttpException(HttpStatus.INTERNAL_SERVER_ERROR, MSG_FALHA)));
    }

    @Override
    public AssinaturaDTO consultar(Long orcamentoId) {
        orcamentos.buscarPorId(orcamentoId).orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADO));
        return dto(repository.doOrcamento(orcamentoId)
                .orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_SEM_ASSINATURA)));
    }

    @Override
    public boolean existePara(long orcamentoId) {
        return repository.existePara(orcamentoId);
    }

    private static AssinaturaDTO dto(AssinaturaModel a) {
        OffsetDateTime em = a.getAssinadoEm().atZoneSameInstant(FUSO).toOffsetDateTime();
        return new AssinaturaDTO(em, FormatoProposta.dataHora(em), a.getAssinadoPor(),
                CodigoVerificacao.formatar(a.getCodigoVerificacao()),
                Base64.getEncoder().encodeToString(a.getImagemPng()));
    }

    private static String cortar(String texto, int limite) {
        String t = texto == null ? "" : texto.strip();
        return t.length() > limite ? t.substring(0, limite) : t;
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
