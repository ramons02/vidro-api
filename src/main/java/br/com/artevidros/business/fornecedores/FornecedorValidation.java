package br.com.artevidros.business.fornecedores;

import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.exceptions.CamposInvalidosException;
import br.com.artevidros.core.validations.GenericValidation;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class FornecedorValidation extends GenericValidation<FornecedorModel> implements IFornecedorValidation {
    static final int NOME_MAX = 120;
    static final int DESCRICAO_MAX = 200;
    static final int PRAZO_MAX = 365;

    static final String MSG_NOME = "Informe o nome do fornecedor.";
    static final String MSG_NOME_MAX = "O nome deve ter no máximo 120 caracteres.";
    static final String MSG_CONTATO = "Informe um telefone ou WhatsApp.";
    static final String MSG_TELEFONE = "Informe o telefone com DDD.";
    static final String MSG_WHATSAPP = "Informe o WhatsApp com DDD.";
    static final String MSG_CATEGORIA = "Marque ao menos um item que o fornecedor fornece.";
    static final String MSG_PRAZO = "Informe o prazo em dias, de 0 a 365.";
    static final String MSG_DESCRICAO = "A descrição deve ter no máximo 200 caracteres.";

    /** Última barreira sobre o modelo já normalizado. */
    @Override
    public void validar(FornecedorModel m) {
        List<ErroCampo> erros = new ArrayList<>();
        validarNome(m.getNome(), erros);
        if (m.getTelefone() == null && m.getWhatsapp() == null) {
            erros.add(new ErroCampo("telefone", MSG_CONTATO));
        }
        if (m.getTelefone() != null && !m.getTelefone().matches("\\d{10,11}")) {
            erros.add(new ErroCampo("telefone", MSG_TELEFONE));
        }
        if (m.getWhatsapp() != null && !m.getWhatsapp().matches("\\d{10,11}")) {
            erros.add(new ErroCampo("whatsapp", MSG_WHATSAPP));
        }
        if (m.getCategorias() == null || m.getCategorias().isEmpty()) {
            erros.add(new ErroCampo("categorias", MSG_CATEGORIA));
        }
        if (m.getPrazoMedioDias() < 0 || m.getPrazoMedioDias() > PRAZO_MAX) {
            erros.add(new ErroCampo("prazoMedioDias", MSG_PRAZO));
        }
        if (m.getDescricao() != null && m.getDescricao().length() > DESCRICAO_MAX) {
            erros.add(new ErroCampo("descricao", MSG_DESCRICAO));
        }
        if (!erros.isEmpty()) {
            throw new CamposInvalidosException(erros.get(0).mensagem(), erros);
        }
    }

    @Override
    public List<ErroCampo> validarRequest(FornecedorRequest req) {
        List<ErroCampo> erros = new ArrayList<>();
        validarNome(req.nome(), erros);
        String telefone = NormalizacaoFornecedor.digitos(req.telefone());
        String whatsapp = NormalizacaoFornecedor.digitos(req.whatsapp());
        boolean telefoneDigitado = req.telefone() != null && !req.telefone().isBlank();
        boolean whatsappDigitado = req.whatsapp() != null && !req.whatsapp().isBlank();
        if (!telefoneDigitado && !whatsappDigitado) {
            erros.add(new ErroCampo("telefone", MSG_CONTATO));
        }
        if (telefoneDigitado && (telefone == null || !telefone.matches("\\d{10,11}"))) {
            erros.add(new ErroCampo("telefone", MSG_TELEFONE));
        }
        if (whatsappDigitado && (whatsapp == null || !whatsapp.matches("\\d{10,11}"))) {
            erros.add(new ErroCampo("whatsapp", MSG_WHATSAPP));
        }
        if (req.categorias() == null || req.categorias().isEmpty()
                || req.categorias().stream().anyMatch(c -> categoria(c) == null)) {
            erros.add(new ErroCampo("categorias", MSG_CATEGORIA));
        }
        if (req.prazoMedioDias() == null || req.prazoMedioDias() < 0 || req.prazoMedioDias() > PRAZO_MAX) {
            erros.add(new ErroCampo("prazoMedioDias", MSG_PRAZO));
        }
        String descricao = NormalizacaoFornecedor.textoOpcional(req.descricao());
        if (descricao != null && descricao.length() > DESCRICAO_MAX) {
            erros.add(new ErroCampo("descricao", MSG_DESCRICAO));
        }
        return erros;
    }

    private static void validarNome(String nome, List<ErroCampo> erros) {
        String n = NormalizacaoFornecedor.nome(nome);
        if (n.isEmpty()) {
            erros.add(new ErroCampo("nome", MSG_NOME));
        } else if (n.length() > NOME_MAX) {
            erros.add(new ErroCampo("nome", MSG_NOME_MAX));
        }
    }

    /** Categoria pelo nome do enum; nulo quando não existe. */
    static CategoriaFornecedor categoria(String texto) {
        return texto == null ? null : Arrays.stream(CategoriaFornecedor.values())
                .filter(c -> c.name().equals(texto.trim())).findFirst().orElse(null);
    }
}
