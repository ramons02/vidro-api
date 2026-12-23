package br.com.artevidros.business.linhasaluminio;

import br.com.artevidros.core.helpers.IGenericMapper;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

@Component
public class LinhaAluminioMapper implements IGenericMapper<LinhaAluminioModel, LinhaAluminioDTO> {

    @Override
    public LinhaAluminioDTO toDto(LinhaAluminioModel model) {
        LinhaAluminioDTO dto = new LinhaAluminioDTO();
        dto.setId(model.getId());
        dto.setAtivo(model.isAtivo());
        dto.setNome(model.getNome());
        dto.setPrecoMetro(model.getPrecoMetro().setScale(2).toPlainString());
        dto.setTrespasseCm(model.getTrespasseCm().setScale(1).toPlainString());
        dto.setDescontoAlturaCm(model.getDescontoAlturaCm().setScale(1).toPlainString());
        dto.setDescontoVidroLarguraCm(escala1(model.getDescontoVidroLarguraCm()));
        dto.setDescontoVidroAlturaCm(escala1(model.getDescontoVidroAlturaCm()));
        dto.setDataHoraCriacao(model.getDataHoraCriacao());
        dto.setDataHoraAtualizacao(model.getDataHoraAtualizacao());
        return dto;
    }

    /** Copia os campos do pedido (já validado) para o modelo, com a escala de cada coluna. */
    public void aplicar(LinhaAluminioModel l, LinhaAluminioRequest req) {
        l.setNome(NormalizacaoLinha.nome(req.nome()));
        l.setPrecoMetro(lido(req.precoMetro()).setScale(2));
        l.setTrespasseCm(lido(req.trespasseCm()).setScale(1));
        l.setDescontoAlturaCm(lido(req.descontoAlturaCm()).setScale(1));
        l.setDescontoVidroLarguraCm(opcional(req.descontoVidroLarguraCm()));
        l.setDescontoVidroAlturaCm(opcional(req.descontoVidroAlturaCm()));
    }

    private static String escala1(BigDecimal v) {
        return v == null ? null : v.setScale(1).toPlainString();
    }

    private static BigDecimal opcional(String texto) {
        return texto == null || texto.isBlank() ? null : lido(texto).setScale(1);
    }

    private static BigDecimal lido(String texto) {
        return LinhaAluminioValidation.ler(texto);
    }

    @Override
    public LinhaAluminioModel toEntity(LinhaAluminioDTO dto) {
        throw new UnsupportedOperationException("Linha é montada a partir de LinhaAluminioRequest");
    }
}
