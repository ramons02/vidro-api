package br.com.artevidros.business.projetotempera;

import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.exceptions.CamposInvalidosException;
import java.math.BigDecimal;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/** Valida os pedidos do projeto para têmpera (HU-16) sem repetir o valor digitado nas mensagens. */
@Component
public class ProjetoTemperaValidation {
    static final int FUROS_MAX = 50;
    static final int OBSERVACAO_MAX = 200;
    static final BigDecimal DIAMETRO_MAX = new BigDecimal("999.9");
    static final String MSG_LAPIDACAO = "Lapidação inválida.";
    static final String MSG_FUROS = "Quantidade de furos inválida.";
    static final String MSG_DIAMETRO = "Informe o diâmetro dos furos.";
    static final String MSG_DIAMETRO_INVALIDO = "Diâmetro dos furos inválido.";
    static final String MSG_OBSERVACAO = "A observação deve ter no máximo 200 caracteres.";
    static final String MSG_CANAL = "Canal inválido.";
    private static final Pattern NUMERO = Pattern.compile("[0-9]+([.,][0-9]+)?");

    /** Dados de um item já validados e normalizados. */
    public record DadosItem(Lapidacao lapidacao, int furos, BigDecimal diametroMm, String observacao) {}

    public DadosItem validarItem(ProjetoTemperaItemRequest req) {
        Lapidacao lapidacao = Lapidacao.ler(req.lapidacao());
        if (lapidacao == null) {
            falhar("lapidacao", MSG_LAPIDACAO);
        }
        int furos = req.furosQuantidade() == null ? 0 : req.furosQuantidade();
        if (furos < 0 || furos > FUROS_MAX) {
            falhar("furosQuantidade", MSG_FUROS);
        }
        BigDecimal diametro = null;
        if (furos > 0) {
            diametro = diametro(req.furoDiametroMm());
        }
        String observacao = req.observacao() == null ? null : req.observacao().trim();
        if (observacao != null && observacao.length() > OBSERVACAO_MAX) {
            falhar("observacao", MSG_OBSERVACAO);
        }
        return new DadosItem(lapidacao, furos, diametro, observacao == null || observacao.isEmpty() ? null : observacao);
    }

    private static BigDecimal diametro(String texto) {
        if (texto == null || texto.isBlank()) {
            falhar("furoDiametroMm", MSG_DIAMETRO);
        }
        String t = texto.trim();
        if (!NUMERO.matcher(t).matches()) {
            falhar("furoDiametroMm", MSG_DIAMETRO_INVALIDO);
        }
        BigDecimal v = new BigDecimal(t.replace(',', '.'));
        if (v.signum() <= 0) {
            falhar("furoDiametroMm", MSG_DIAMETRO);
        }
        if (v.scale() > 1 || v.compareTo(DIAMETRO_MAX) > 0) {
            falhar("furoDiametroMm", MSG_DIAMETRO_INVALIDO);
        }
        return v.setScale(1);
    }

    public CanalEnvio validarCanal(String canal) {
        CanalEnvio c = CanalEnvio.ler(canal);
        if (c == null) {
            falhar("canal", MSG_CANAL);
        }
        return c;
    }

    private static void falhar(String campo, String mensagem) {
        throw new CamposInvalidosException(mensagem, List.of(new ErroCampo(campo, mensagem)));
    }
}
