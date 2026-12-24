package br.com.artevidros.business.listacompras;

import br.com.artevidros.business.listacompras.CalculoListaCompras.MaterialCompra;
import br.com.artevidros.business.listacompras.dto.ListaComprasDTO;
import br.com.artevidros.business.listacompras.fonte.EstoqueConsulta;
import br.com.artevidros.business.listacompras.fonte.ItensMaterialConsulta;
import br.com.artevidros.business.listacompras.fonte.NecessidadeMaterial;
import br.com.artevidros.business.listacompras.fonte.OrcamentoConsulta;
import br.com.artevidros.business.listacompras.fonte.PlanoCorteConsulta;
import br.com.artevidros.business.listacompras.fonte.ProjetoTemperaConsulta;
import br.com.artevidros.business.orcamentos.StatusOrcamento;
import br.com.artevidros.core.exceptions.HttpException;
import br.com.artevidros.core.exceptions.NegocioException;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lista de compras (HU-26): reúne as necessidades de material do orçamento Aprovado nas fontes, busca preço e
 * fornecedor atuais, abate o estoque e entrega a lista agrupada. Não grava nada.
 */
@Service
public class ListaComprasService implements IListaComprasService {
    static final String MSG_NAO_ENCONTRADO = "Orçamento não encontrado.";
    static final String MSG_NAO_APROVADO = "A lista de compras só pode ser gerada para orçamento aprovado.";
    static final String MSG_FALHA_ARQUIVO = "Não foi possível gerar o arquivo. Tente novamente.";

    private final OrcamentoConsulta orcamentos;
    private final PlanoCorteConsulta planoCorte;
    private final ProjetoTemperaConsulta projetoTempera;
    private final ItensMaterialConsulta itens;
    private final EstoqueConsulta estoque;
    private final IListaComprasRepository repository;
    private final ExcelExportService excel;

    public ListaComprasService(OrcamentoConsulta orcamentos, PlanoCorteConsulta planoCorte,
            ProjetoTemperaConsulta projetoTempera, ItensMaterialConsulta itens, EstoqueConsulta estoque,
            IListaComprasRepository repository, ExcelExportService excel) {
        this.orcamentos = orcamentos;
        this.planoCorte = planoCorte;
        this.projetoTempera = projetoTempera;
        this.itens = itens;
        this.estoque = estoque;
        this.repository = repository;
        this.excel = excel;
    }

    /** Sem somente-leitura: o projeto para têmpera cria o registro padrão dos itens na primeira abertura. */
    @Override
    @Transactional
    public ListaComprasDTO gerar(Long orcamentoId, boolean abaterEstoque) {
        OrcamentoConsulta.Resumo o = orcamentos.buscar(orcamentoId)
                .orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, MSG_NAO_ENCONTRADO));
        if (o.status() != StatusOrcamento.APROVADO) {
            throw new NegocioException(MSG_NAO_APROVADO);
        }
        List<NecessidadeMaterial> necessidades = new ArrayList<>(planoCorte.barras(orcamentoId));
        necessidades.addAll(projetoTempera.vidros(orcamentoId));
        necessidades.addAll(itens.ferragensEAcessorios(orcamentoId));

        List<Long> ids = necessidades.stream().map(NecessidadeMaterial::materialId).filter(Objects::nonNull)
                .distinct().toList();
        Map<Long, MaterialCompra> materiais = repository.materiais(ids);
        Map<Long, BigDecimal> saldos = abaterEstoque ? estoque.saldos(ids) : Map.of();
        return CalculoListaCompras.calcular(orcamentoId, String.format("%04d", o.numero()), abaterEstoque,
                necessidades, materiais, saldos);
    }

    @Override
    @Transactional
    public Arquivo excel(Long orcamentoId, boolean abaterEstoque) {
        ListaComprasDTO lista = gerar(orcamentoId, abaterEstoque);
        try {
            return new Arquivo(excel.gerar(lista), "lista-compras-orcamento-" + lista.numero() + ".xlsx");
        } catch (IOException | RuntimeException e) {
            throw new HttpException(HttpStatus.INTERNAL_SERVER_ERROR, MSG_FALHA_ARQUIVO);
        }
    }
}
