package br.com.artevidros.business.privacidade;

import br.com.artevidros.business.clientes.NormalizacaoCliente;
import java.util.List;

/** Inventário completo (data-model.md): tudo o que a migração preenche, verifica e regrava. */
public final class InventarioProtegido {
    private InventarioProtegido() {}

    /** Campos criados depois da contração V34_6 (HU-35), que um banco legado parado antes dela ainda não tem. */
    static final java.util.Set<String> POSTERIORES = java.util.Set.of("dados_vidracaria.contato_privacidade");

    public static final List<CampoProtegido> CAMPOS = List.of(
            CampoProtegido.comIndice("clientes", "nome", "nome_idx", "cliente.nome", NormalizacaoCliente::paraBusca),
            CampoProtegido.comIndice("clientes", "telefone", "telefone_idx", "cliente.telefone", v -> v),
            CampoProtegido.comIndice("clientes", "email", "email_idx", "cliente.email", v -> v),
            CampoProtegido.texto("clientes", "endereco"),
            CampoProtegido.soCifradoComIndice("clientes", "documento", "documento_idx", "cliente.documento"),
            CampoProtegido.soCifrado("clientes", "numero"),
            CampoProtegido.soCifrado("clientes", "bairro"),
            CampoProtegido.soCifrado("clientes", "cep"),
            CampoProtegido.comIndice("usuarios", "email", "email_idx", "usuario.email", v -> v),
            CampoProtegido.texto("fornecedores", "telefone"),
            CampoProtegido.texto("fornecedores", "whatsapp"),
            CampoProtegido.texto("agendamentos", "endereco"),
            CampoProtegido.texto("agendamentos", "observacao"),
            CampoProtegido.texto("contratos", "contratante_nome"),
            CampoProtegido.texto("contratos", "contratante_complemento"),
            CampoProtegido.texto("contratos", "texto"),
            CampoProtegido.texto("recibos", "cliente_nome"),
            CampoProtegido.texto("recibos", "referencia"),
            CampoProtegido.texto("assinaturas_proposta", "assinado_por"),
            CampoProtegido.texto("assinaturas_proposta", "ip"),
            CampoProtegido.texto("assinaturas_proposta", "aparelho"),
            CampoProtegido.bytes("assinaturas_proposta", "imagem_png", "imagem_cif"),
            CampoProtegido.bytes("entregas_obra", "assinatura_png", "assinatura_cif"),
            CampoProtegido.texto("orcamentos", "descricao"),
            CampoProtegido.texto("lancamentos_financeiros", "descricao"),
            CampoProtegido.texto("vendas_externas", "descricao"),
            new CampoProtegido("sincronizacao_operacoes", "resposta", "resposta_cif", CampoProtegido.Tipo.JSON, null, null, null),
            CampoProtegido.soCifrado("dados_vidracaria", "cnpj"),
            CampoProtegido.soCifrado("dados_vidracaria", "logradouro"),
            CampoProtegido.soCifrado("dados_vidracaria", "numero"),
            CampoProtegido.soCifrado("dados_vidracaria", "bairro"),
            CampoProtegido.soCifrado("dados_vidracaria", "cep"),
            CampoProtegido.soCifrado("dados_vidracaria", "telefone"),
            CampoProtegido.soCifrado("dados_vidracaria", "email"),
            CampoProtegido.soCifrado("dados_vidracaria", "contato_privacidade"));
}
