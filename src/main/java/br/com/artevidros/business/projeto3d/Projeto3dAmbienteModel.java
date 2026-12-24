package br.com.artevidros.business.projeto3d;

import br.com.artevidros.core.domains.BaseModel;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/** Foto do local de um orçamento e, se salva, a posição da peça sobre ela (frações da foto e ângulos em graus). */
@Getter
@Setter
public class Projeto3dAmbienteModel extends BaseModel {
    private Long orcamentoId;
    private String caminho;
    private int larguraPx;
    private int alturaPx;
    private Long itemId;
    /** Verdadeiro quando o item posicionado ainda está ativo no orçamento. */
    private boolean itemAtivo;
    private BigDecimal posX;
    private BigDecimal posY;
    private BigDecimal larguraRel;
    private BigDecimal rotacaoGraus;
    private BigDecimal giroGraus;

    /** Há posição utilizável: salva e com o item ainda presente. */
    public boolean temPosicao() {
        return itemId != null && itemAtivo;
    }
}
