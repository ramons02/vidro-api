package br.com.artevidros.projeto3d;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import br.com.artevidros.business.contratos.EmpresaProperties;
import br.com.artevidros.business.orcamentos.IOrcamentoRepository;
import br.com.artevidros.business.projeto3d.IProjeto3dRepository;
import br.com.artevidros.business.projeto3d.Projeto3dLinkModel;
import br.com.artevidros.business.projeto3d.Projeto3dService;
import br.com.artevidros.business.projeto3d.QrCodeService;
import br.com.artevidros.business.projeto3d.TokenGerador;
import br.com.artevidros.business.projeto3d.fonte.OrcamentoProjeto3dConsulta;
import br.com.artevidros.business.propostas.ArmazenamentoArquivos;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** HU-28 (T016): falha ao gerar o QR Code para o PDF vira "sem QR Code", nunca erro. FR-012. */
class QrCodeParaPropostaFalhaTest {
    private final IProjeto3dRepository repo = mock(IProjeto3dRepository.class);
    private final QrCodeService qr = mock(QrCodeService.class);
    private final Projeto3dService service = new Projeto3dService(repo, mock(IOrcamentoRepository.class),
            mock(OrcamentoProjeto3dConsulta.class), new TokenGerador(), qr, new EmpresaProperties("Arte Vidros", ""),
            mock(ArmazenamentoArquivos.class), "https://app.exemplo.com.br");

    private static Projeto3dLinkModel vigente() {
        Projeto3dLinkModel m = new Projeto3dLinkModel();
        m.setOrcamentoId(1L);
        m.setToken("A".repeat(43));
        return m;
    }

    @Test
    void falhaNoGeradorDevolveVazio() {
        when(repo.vigente(anyLong())).thenReturn(Optional.of(vigente()));
        when(qr.png(anyString(), anyInt())).thenThrow(new IllegalStateException("falha simulada"));
        assertThat(service.qrCodeParaProposta(1L, 7L)).isEmpty();
    }

    @Test
    void falhaNoBancoDevolveVazio() {
        when(repo.vigente(anyLong())).thenThrow(new IllegalStateException("falha simulada"));
        assertThat(service.qrCodeParaProposta(1L, 7L)).isEmpty();
    }

    @Test
    void semUsuarioENenhumLinkNaoCria() {
        when(repo.vigente(anyLong())).thenReturn(Optional.empty());
        assertThat(service.qrCodeParaProposta(1L, null)).isEmpty();
        org.mockito.Mockito.verify(repo, org.mockito.Mockito.never()).inserir(anyLong(), any(), anyLong());
    }
}
