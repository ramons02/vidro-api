package br.com.artevidros.business.projeto3d;

import br.com.artevidros.business.projeto3d.dto.EstadoProjeto3dDTO;
import br.com.artevidros.business.projeto3d.dto.FotoAmbienteDTO;
import br.com.artevidros.business.projeto3d.dto.Projeto3dLinkDTO;
import br.com.artevidros.business.projeto3d.dto.PosicaoRequest;
import br.com.artevidros.business.projeto3d.dto.Projeto3dPublicoDTO;
import java.util.Optional;

public interface IProjeto3dService {

    /** Link e se ele foi criado agora. */
    record ResultadoLink(Projeto3dLinkDTO link, boolean criado) {}

    EstadoProjeto3dDTO estado(long orcamentoId);

    /** Obtém o link vigente ou cria um, mas só cria quando o orçamento nunca teve link; desativado: 422. */
    ResultadoLink obterOuCriar(long orcamentoId, long usuarioId);

    /** PNG do QR Code do link (criado se nunca existiu); {@code tamanho} nulo usa o padrão. */
    byte[] qrCodePng(long orcamentoId, Integer tamanho, long usuarioId);

    void desativar(long orcamentoId);

    /** Desativa o vigente (se houver) e cria outro, na mesma transação. */
    Projeto3dLinkDTO renovar(long orcamentoId, long usuarioId);

    /** Leitura pública pelo token; vazio para token inexistente, desativado, malformado ou de orçamento inativo. */
    Optional<Projeto3dPublicoDTO> publico(String token);

    /**
     * QR Code para o PDF da proposta. Nunca lança: qualquer falha vira vazio e o PDF sai sem ele. Com {@code usuarioId}
     * nulo só usa um link já vigente; com usuário, cria o link se o orçamento nunca teve um.
     */
    Optional<byte[]> qrCodeParaProposta(long orcamentoId, Long usuarioId);

    /** Foto do local servida ao público: só com posição salva; vazio nos demais casos (404 uniforme). */
    Optional<FotoArquivo> fotoPublica(String token);

    /** Valida pelo conteúdo, regrava sem metadados e guarda a foto; troca a anterior e apaga a posição. */
    FotoAmbienteDTO salvarFoto(long orcamentoId, byte[] conteudo);

    FotoArquivo foto(long orcamentoId);

    void excluirFoto(long orcamentoId);

    void salvarPosicao(long orcamentoId, PosicaoRequest posicao);

    /**
     * Endereço do link 3D para a mensagem do WhatsApp. Nunca lança. Com {@code usuarioId} nulo só usa link já vigente; com
     * usuário, cria o link se o orçamento nunca teve um. Link desativado: vazio.
     */
    Optional<String> urlParaEnvio(long orcamentoId, Long usuarioId);
}
