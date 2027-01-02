package br.com.artevidros.business.propostas;

import br.com.artevidros.business.clientes.ClienteModel;
import br.com.artevidros.business.clientes.IClienteRepository;
import br.com.artevidros.business.orcamentos.CatalogoProduto;
import br.com.artevidros.business.orcamentos.IOrcamentoRepository;
import br.com.artevidros.business.orcamentos.IOrcamentoService;
import br.com.artevidros.business.orcamentos.OrcamentoDTO;
import br.com.artevidros.business.orcamentos.OrcamentoModel;
import br.com.artevidros.business.orcamentos.StatusOrcamento;
import br.com.artevidros.business.orcamentos.TipoItemOrcamento;
import br.com.artevidros.business.propostas.assinatura.AssinaturaModel;
import br.com.artevidros.business.propostas.assinatura.CodigoVerificacao;
import br.com.artevidros.business.projeto3d.IProjeto3dService;
import br.com.artevidros.business.propostas.assinatura.IAssinaturaRepository;
import br.com.artevidros.core.exceptions.HttpException;
import br.com.artevidros.core.exceptions.NegocioException;
import java.io.IOException;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PropostaService implements IPropostaService {

    static final String MSG_NAO_SINCRONIZADO = "Sincronize o orçamento antes de enviar.";
    static final String MSG_NAO_ENCONTRADO = "Orçamento não encontrado.";
    static final String MSG_SEM_VALOR = "O orçamento precisa de itens com valor.";
    static final String MSG_CLIENTE_INATIVO = "Cliente inativo. Escolha outro cliente ou reative o cadastro.";
    static final String MSG_SEM_TELEFONE = "O cliente não tem telefone cadastrado.";
    static final String MSG_TELEFONE_INVALIDO = "Telefone do cliente inválido. Corrija o cadastro.";
    static final String MSG_RECUSADO = "Orçamento recusado não pode ser enviado.";
    static final String MSG_FALHA_PDF = "Não foi possível gerar a proposta. Tente novamente.";
    static final String MSG_FALHA_ASSINATURA = "Não foi possível registrar a assinatura. Tente novamente.";
    static final String MSG_LINK = "Proposta não encontrada ou expirada.";

    private static final Pattern FORMATO_TOKEN = Pattern.compile("[A-Za-z0-9_-]{43}");
    private static final int LIMITE_PDF_BYTES = 10 * 1024 * 1024;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final IOrcamentoRepository orcamentos;
    private final IOrcamentoService orcamentoService;
    private final IClienteRepository clientes;
    private final IPropostaRepository repository;
    private final IPropostaPdfGerador gerador;
    private final ArmazenamentoArquivos arquivos;
    private final IAssinaturaRepository assinaturas;
    private final IProjeto3dService projeto3d;
    private final String urlPublica;

    public PropostaService(IOrcamentoRepository orcamentos, IOrcamentoService orcamentoService, IClienteRepository clientes,
            IPropostaRepository repository, IPropostaPdfGerador gerador, ArmazenamentoArquivos arquivos,
            IAssinaturaRepository assinaturas, IProjeto3dService projeto3d,
            @Value("${arte-vidros.url-publica}") String urlPublica) {
        this.orcamentos = orcamentos;
        this.orcamentoService = orcamentoService;
        this.clientes = clientes;
        this.repository = repository;
        this.gerador = gerador;
        this.arquivos = arquivos;
        this.assinaturas = assinaturas;
        this.projeto3d = projeto3d;
        this.urlPublica = urlPublica.endsWith("/") ? urlPublica.substring(0, urlPublica.length() - 1) : urlPublica;
    }

    @Override
    public PropostaDTO proposta(Long orcamentoId) {
        return montar(orcamentoService.buscarPorId(orcamentoId));
    }

    @Override
    @Transactional
    public Arquivo pdf(Long orcamentoId) {
        OrcamentoDTO o = orcamentoService.buscarPorId(orcamentoId);
        String nome = "proposta-" + String.format("%04d", o.numero()) + ".pdf";
        if (o.status() == StatusOrcamento.RASCUNHO) {
            return new Arquivo(gerarOuFalhar(montar(o), o.id()), nome);
        }
        return new Arquivo(arquivoGravado(o), nome);
    }

    @Override
    @Transactional
    public EnvioDTO enviar(Long orcamentoId) {
        OrcamentoModel travado = orcamentos.buscarPorIdTravando(orcamentoId)
                .orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_SINCRONIZADO));
        if (travado.getStatus() == StatusOrcamento.RECUSADO) {
            throw new HttpException(HttpStatus.CONFLICT, MSG_RECUSADO);
        }
        OrcamentoDTO o = orcamentoService.buscarPorId(orcamentoId);
        exigirItensComValor(o);
        String telefone = exigirTelefone(o.clienteId());

        if (travado.getStatus() == StatusOrcamento.RASCUNHO) {
            primeiroEnvio(o, travado);
            o = orcamentoService.buscarPorId(orcamentoId);
        } else {
            arquivoGravado(o);
        }
        PropostaLinkModel link = repository.linkDoOrcamento(orcamentoId).orElseThrow();
        String endereco = urlPublica + "/api/publico/propostas/" + link.getToken();
        String link3d = projeto3d.urlParaEnvio(orcamentoId, usuarioLogado()).orElse(null);
        String mensagem = MensagemWhatsapp.texto(o.clienteNome(), o.numeroFormatado(), new BigDecimal(o.valorTotal()),
                o.validoAte(), endereco, link3d);
        return new EnvioDTO(o.status(), o.enviadoEm(), o.validoAte(), endereco, mensagem,
                MensagemWhatsapp.url(telefone, mensagem));
    }

    @Override
    public String hashDocumento(Long orcamentoId) {
        return repository.ultimoPdfSemAssinatura(orcamentoId).map(PropostaPdfModel::getHashSha256)
                .orElseThrow(() -> new HttpException(HttpStatus.INTERNAL_SERVER_ERROR, MSG_FALHA_ASSINATURA));
    }

    @Override
    @Transactional
    public void gerarVersaoAssinada(Long orcamentoId) {
        OrcamentoDTO o = orcamentoService.buscarPorId(orcamentoId);
        AssinaturaModel assinatura = assinaturas.doOrcamento(orcamentoId)
                .orElseThrow(() -> new HttpException(HttpStatus.INTERNAL_SERVER_ERROR, MSG_FALHA_ASSINATURA));
        int versao = repository.ultimoPdf(orcamentoId).map(l -> l.getVersao() + 1).orElse(1);
        String caminho = caminho(o, versao);
        try {
            byte[] pdf = assinado(montar(o), assinatura.getImagemPng(), orcamentoId);
            if (pdf == null || pdf.length == 0 || pdf.length > LIMITE_PDF_BYTES) {
                throw new IOException("PDF fora do limite de tamanho.");
            }
            arquivos.gravar(caminho, pdf);
            PropostaPdfModel linha = new PropostaPdfModel();
            linha.setOrcamentoId(orcamentoId);
            linha.setVersao(versao);
            linha.setCaminho(caminho);
            linha.setTamanhoBytes(pdf.length);
            linha.setHashSha256(ArmazenamentoArquivos.sha256(pdf));
            linha.setAssinada(true);
            repository.inserirPdf(linha);
        } catch (IOException | RuntimeException e) {
            throw new HttpException(HttpStatus.INTERNAL_SERVER_ERROR, MSG_FALHA_ASSINATURA);
        }
    }

    @Override
    @Transactional
    public Optional<Arquivo> pdfPublico(String token) {
        if (token == null || !FORMATO_TOKEN.matcher(token).matches()) {
            return Optional.empty();
        }
        Optional<PropostaLinkModel> link = repository.linkValido(token);
        if (link.isEmpty()) {
            return Optional.empty();
        }
        OrcamentoDTO o = orcamentoService.buscarPorId(link.get().getOrcamentoId());
        return Optional.of(new Arquivo(arquivoGravado(o), "proposta-" + String.format("%04d", o.numero()) + ".pdf"));
    }

    // ----- envio -----

    private void primeiroEnvio(OrcamentoDTO o, OrcamentoModel travado) {
        OffsetDateTime agora = OffsetDateTime.now();
        LocalDate validoAte = ValidadeProposta.validoAte(agora, travado.getValidadeDias());
        PropostaDTO folha = montar(comEnvio(o, agora, validoAte));
        byte[] pdf = gerarOuFalhar(folha, o.id());
        String caminho = caminho(o, 1);
        try {
            arquivos.gravar(caminho, pdf);
        } catch (IOException | RuntimeException e) {
            throw new HttpException(HttpStatus.INTERNAL_SERVER_ERROR, MSG_FALHA_PDF);
        }
        orcamentoService.congelar(o.id());
        orcamentos.marcarEnviado(o.id(), agora, validoAte);
        PropostaPdfModel linha = new PropostaPdfModel();
        linha.setOrcamentoId(o.id());
        linha.setVersao(1);
        linha.setCaminho(caminho);
        linha.setTamanhoBytes(pdf.length);
        linha.setHashSha256(ArmazenamentoArquivos.sha256(pdf));
        repository.inserirPdf(linha);
        repository.inserirLink(o.id(), novoToken(), ValidadeProposta.expiraEm(validoAte).atOffset(java.time.ZoneOffset.UTC));
    }

    private static OrcamentoDTO comEnvio(OrcamentoDTO o, OffsetDateTime enviadoEm, LocalDate validoAte) {
        return new OrcamentoDTO(o.id(), o.idLocal(), o.numero(), o.numeroFormatado(), o.clienteId(), o.clienteNome(),
                o.descricao(), StatusOrcamento.ENVIADO, o.percentualInstalacao(), o.validadeDias(), o.areaTotalM2(), o.valorItens(),
                o.valorInstalacao(), o.valorTotal(), o.versao(), o.atualizadoEm(), o.congeladoEm(), enviadoEm, validoAte,
                o.desconto(), o.formaPagamento(), o.dataConclusao(), o.solicitarNf(), o.itens());
    }

    private void exigirItensComValor(OrcamentoDTO o) {
        if (o.itens().isEmpty() || new BigDecimal(o.valorTotal()).signum() <= 0) {
            throw new NegocioException(MSG_SEM_VALOR);
        }
    }

    /** Devolve o telefone já no formato internacional; recusa cliente inativo, sem telefone ou com telefone inválido. */
    private String exigirTelefone(Long clienteId) {
        ClienteModel c = clientes.buscarPorId(clienteId).orElseThrow(() -> new NegocioException(MSG_CLIENTE_INATIVO));
        if (!c.isAtivo()) {
            throw new NegocioException(MSG_CLIENTE_INATIVO);
        }
        if (TelefoneWhatsapp.semTelefone(c.getTelefone())) {
            throw new NegocioException(MSG_SEM_TELEFONE);
        }
        String normalizado = TelefoneWhatsapp.normalizar(c.getTelefone());
        if (normalizado == null) {
            throw new NegocioException(MSG_TELEFONE_INVALIDO);
        }
        return normalizado;
    }

    private static String novoToken() {
        byte[] bytes = new byte[32];
        ALEATORIO.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    // ----- arquivo -----

    private static String caminho(OrcamentoDTO o, int versao) {
        return "propostas/" + o.id() + "/proposta-" + String.format("%04d", o.numero()) + "-v" + versao + ".pdf";
    }

    /** O arquivo gravado da versão mais recente; se faltar, regenera dos valores congelados e atualiza hash e tamanho. */
    private byte[] arquivoGravado(OrcamentoDTO o) {
        PropostaPdfModel linha = repository.ultimoPdf(o.id()).orElse(null);
        String caminho = linha == null ? caminho(o, 1) : linha.getCaminho();
        try {
            Optional<byte[]> lido = arquivos.ler(caminho);
            if (lido.isPresent()) {
                return lido.get();
            }
        } catch (IOException | RuntimeException e) {
            throw new HttpException(HttpStatus.INTERNAL_SERVER_ERROR, MSG_FALHA_PDF);
        }
        byte[] pdf = linha != null && linha.isAssinada() ? regenerarAssinado(o) : gerarOuFalhar(montar(o), o.id());
        try {
            arquivos.gravar(caminho, pdf);
        } catch (IOException | RuntimeException e) {
            throw new HttpException(HttpStatus.INTERNAL_SERVER_ERROR, MSG_FALHA_PDF);
        }
        if (linha == null) {
            PropostaPdfModel nova = new PropostaPdfModel();
            nova.setOrcamentoId(o.id());
            nova.setVersao(1);
            nova.setCaminho(caminho);
            nova.setTamanhoBytes(pdf.length);
            nova.setHashSha256(ArmazenamentoArquivos.sha256(pdf));
            repository.inserirPdf(nova);
        } else {
            repository.atualizarPdf(linha.getId(), pdf.length, ArmazenamentoArquivos.sha256(pdf));
        }
        return pdf;
    }

    private byte[] regenerarAssinado(OrcamentoDTO o) {
        try {
            AssinaturaModel a = assinaturas.doOrcamento(o.id()).orElseThrow();
            return assinado(montar(o), a.getImagemPng(), o.id());
        } catch (IOException | RuntimeException e) {
            throw new HttpException(HttpStatus.INTERNAL_SERVER_ERROR, MSG_FALHA_PDF);
        }
    }

    /** Gera o PDF; o QR Code "Veja em 3D" entra se puder ser gerado, e a falta dele nunca bloqueia (HU-28, FR-012). */
    private byte[] gerarOuFalhar(PropostaDTO folha, long orcamentoId) {
        Optional<byte[]> qr = projeto3d.qrCodeParaProposta(orcamentoId, usuarioLogado());
        try {
            byte[] pdf = qr.isPresent() ? gerador.gerar(folha, qr.get()) : gerador.gerar(folha);
            if (pdf == null || pdf.length == 0 || pdf.length > LIMITE_PDF_BYTES) {
                throw new IOException("PDF fora do limite de tamanho.");
            }
            return pdf;
        } catch (IOException | RuntimeException e) {
            throw new HttpException(HttpStatus.INTERNAL_SERVER_ERROR, MSG_FALHA_PDF);
        }
    }

    /** PDF assinado; o QR Code entra só se o link 3D já estiver vigente (a assinatura nunca cria link). */
    private byte[] assinado(PropostaDTO folha, byte[] imagem, long orcamentoId) throws IOException {
        Optional<byte[]> qr = projeto3d.qrCodeParaProposta(orcamentoId, null);
        return qr.isPresent() ? gerador.gerarAssinada(folha, imagem, qr.get()) : gerador.gerarAssinada(folha, imagem);
    }

    /** Id do usuário da sessão, ou nulo sem sessão (rota pública). */
    private static Long usuarioLogado() {
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getName() == null || !auth.getName().matches("\\d{1,18}")) {
            return null;
        }
        return Long.valueOf(auth.getName());
    }

    // ----- folha -----

    private PropostaDTO montar(OrcamentoDTO o) {
        boolean enviada = o.validoAte() != null;
        String validadeTexto = enviada ? "válida até " + FormatoProposta.data(o.validoAte())
                : "válida por " + o.validadeDias() + " dias a partir do envio";
        LocalDate emitida = (o.enviadoEm() != null ? o.enviadoEm() : OffsetDateTime.now())
                .atZoneSameInstant(ValidadeProposta.FUSO).toLocalDate();
        List<PropostaDTO.Item> itens = o.itens().stream().map(PropostaService::item).toList();
        return new PropostaDTO(o.numeroFormatado(), o.status(), emitida,
                new PropostaDTO.Validade(o.validadeDias(), o.validoAte(), validadeTexto),
                new PropostaDTO.Cliente(o.clienteNome()), o.descricao(), itens, o.valorItens(),
                new PropostaDTO.Instalacao(o.percentualInstalacao(), o.valorInstalacao()),
                o.desconto(), o.formaPagamento() == null ? null : o.formaPagamento().rotulo(), o.valorTotal(), resumoAssinatura(o.id()));
    }

    private PropostaDTO.Assinatura resumoAssinatura(Long orcamentoId) {
        return assinaturas.doOrcamento(orcamentoId)
                .map(a -> new PropostaDTO.Assinatura(FormatoProposta.dataHora(a.getAssinadoEm()), a.getAssinadoPor(),
                        CodigoVerificacao.formatar(a.getCodigoVerificacao())))
                .orElse(null);
    }

    private static PropostaDTO.Item item(OrcamentoDTO.ItemDTO i) {
        String medidas = FormatoProposta.medida(new BigDecimal(i.larguraCm())) + " x "
                + FormatoProposta.medida(new BigDecimal(i.alturaCm())) + " cm";
        if (i.tipo() == TipoItemOrcamento.ESQUADRIA && i.esquadria() != null) {
            OrcamentoDTO.EsquadriaDTO e = i.esquadria();
            String detalhe = "Vão " + medidas + ", vidro " + i.vidroNome() + (i.quantidade() > 1 ? ", " + i.quantidade() + " un" : "");
            return new PropostaDTO.Item(i.posicao(), e.tipologiaNome() + ", " + e.linhaNome() + ", " + e.corNome(), detalhe,
                    i.valorItem());
        }
        if (i.modeloPeca() != null) {
            return new PropostaDTO.Item(i.posicao(), CatalogoProduto.descricao(i.modeloPeca(), i.folhas(), i.corFerragem()),
                    "vidro " + i.vidroNome() + ", " + medidas + ", " + i.quantidade() + " un", i.valorItem());
        }
        return new PropostaDTO.Item(i.posicao(), "Vidro " + i.vidroNome(), medidas + ", " + i.quantidade() + " un",
                i.valorItem());
    }
}
