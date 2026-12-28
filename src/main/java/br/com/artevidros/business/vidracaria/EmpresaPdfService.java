package br.com.artevidros.business.vidracaria;

import br.com.artevidros.business.contratos.EmpresaProperties;
import br.com.artevidros.business.resumofiscal.ResumoFiscalMontador;
import br.com.artevidros.core.pdf.EmpresaPdf;
import br.com.artevidros.core.pdf.FonteEmpresaPdf;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Dados do cabeçalho dos PDFs: vêm da tela Vidraçaria (cifrados, HU-30) e, campo a campo, caem na configuração da
 * empresa quando a vidraçaria ainda não foi preenchida. Nada do que é lido vai para o log.
 */
@Component
public class EmpresaPdfService implements FonteEmpresaPdf {
    private static final Logger LOG = LoggerFactory.getLogger(EmpresaPdfService.class);

    private final DadosVidracariaService vidracaria;
    private final EmpresaProperties propriedades;
    private final String urlPublica;

    public EmpresaPdfService(DadosVidracariaService vidracaria, EmpresaProperties propriedades,
            @Value("${arte-vidros.url-publica}") String urlPublica) {
        this.vidracaria = vidracaria;
        this.propriedades = propriedades;
        this.urlPublica = urlPublica;
    }

    @Override
    public EmpresaPdf empresa() {
        DadosVidracariaDTO d = null;
        try {
            d = vidracaria.buscar().orElse(null);
        } catch (RuntimeException e) {
            LOG.warn("Dados da vidraçaria indisponíveis para o cabeçalho do PDF; usando a configuração.");
        }
        if (d == null) {
            return new EmpresaPdf(propriedades.nome(), propriedades.documento(), null, null, null, urlPublica);
        }
        String cnpj = vazio(d.cnpj()) ? propriedades.documento() : ResumoFiscalMontador.formatarDocumento(d.cnpj());
        String telefone = vazio(d.telefone()) ? null : ResumoFiscalMontador.formatarTelefone(d.telefone());
        return new EmpresaPdf(vazio(d.nome()) ? propriedades.nome() : d.nome(), cnpj, telefone, d.email(),
                d.contatoPrivacidade(), urlPublica);
    }

    private static boolean vazio(String s) {
        return s == null || s.isBlank();
    }
}
