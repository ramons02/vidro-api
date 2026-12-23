package br.com.artevidros.business.orcamentos;

import java.util.List;

/** Uma página de resultados com o total geral. */
public record PaginaDTO<T>(List<T> itens, int pagina, int tamanho, long total) {}
