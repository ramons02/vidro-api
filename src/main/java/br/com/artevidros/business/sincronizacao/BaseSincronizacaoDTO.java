package br.com.artevidros.business.sincronizacao;

import br.com.artevidros.business.orcamentos.IOrcamentoService.RascunhoSincronizado;
import br.com.artevidros.business.tipologias.TipologiaDTO;
import java.time.OffsetDateTime;
import java.util.List;

/** Base que o aparelho guarda para trabalhar sem conexão. Sem usuários, senhas, tokens nem financeiro (FR-017). */
public record BaseSincronizacaoDTO(OffsetDateTime geradaEm, boolean completa, List<ClienteBase> clientes,
        List<MaterialBase> materiais, List<LinhaBase> linhas, List<TipologiaDTO> tipologias,
        List<RascunhoSincronizado> orcamentos, Removidos removidos, List<Aviso> avisos) {

    /** Só o necessário do cliente (LGPD, FR-018). */
    public record ClienteBase(Long id, String nome, String telefone, String endereco, String cidade, String tipoDocumento) {}

    public record MaterialBase(Long id, String nome, String categoria, String unidade, String preco,
            Integer espessuraMm, boolean temperado) {}

    public record LinhaBase(Long id, String nome, String precoMetro, String trespasseCm, String descontoAlturaCm,
            String descontoVidroLarguraCm, String descontoVidroAlturaCm) {}

    public record Removidos(List<Long> clientes, List<Long> materiais, List<Long> linhas, List<Long> tipologias,
            List<Long> orcamentos) {}

    public record Aviso(Long orcamentoId, String mensagem) {}
}
