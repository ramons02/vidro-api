package br.com.artevidros.business.resumofiscal;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Código e descrição de referência do serviço no resumo fiscal (HU-29); a regra fiscal ainda muda, por isso é configurável. */
@Component
public class FiscalProperties {
    private final String codigoServico;
    private final String descricaoServico;

    public FiscalProperties(@Value("${arte-vidros.fiscal.codigo-servico:07.06.02}") String codigoServico,
            @Value("${arte-vidros.fiscal.descricao-servico:Serviços de vidraçaria}") String descricaoServico) {
        this.codigoServico = codigoServico;
        this.descricaoServico = descricaoServico;
    }

    public String codigoServico() {
        return codigoServico;
    }

    public String descricaoServico() {
        return descricaoServico;
    }
}
