package br.com.artevidros.business.resumofiscal;

import br.com.artevidros.business.clientes.ClienteModel;
import br.com.artevidros.business.clientes.DocumentoFiscal;
import br.com.artevidros.business.clientes.IClienteRepository;
import br.com.artevidros.business.orcamentos.IOrcamentoService;
import br.com.artevidros.business.orcamentos.OrcamentoDTO;
import br.com.artevidros.business.orcamentos.StatusOrcamento;
import br.com.artevidros.business.vidracaria.DadosVidracariaDTO;
import br.com.artevidros.business.vidracaria.DadosVidracariaService;
import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.exceptions.NegocioException;
import br.com.artevidros.core.exceptions.RegraComCamposException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ResumoFiscalService implements IResumoFiscalService {
    static final String MSG_NAO_APROVADO = "O resumo só pode ser gerado para orçamento aprovado.";
    static final String MSG_FALTAM_DADOS = "Complete os dados antes de gerar o resumo.";

    private final IOrcamentoService orcamentos;
    private final IClienteRepository clientes;
    private final DadosVidracariaService vidracaria;
    private final FiscalProperties fiscal;
    private final ResumoFiscalPdfGerador gerador;

    public ResumoFiscalService(IOrcamentoService orcamentos, IClienteRepository clientes,
            DadosVidracariaService vidracaria, FiscalProperties fiscal, ResumoFiscalPdfGerador gerador) {
        this.orcamentos = orcamentos;
        this.clientes = clientes;
        this.vidracaria = vidracaria;
        this.fiscal = fiscal;
        this.gerador = gerador;
    }

    @Override
    public Arquivo gerar(Long orcamentoId) {
        OrcamentoDTO o = orcamentos.buscarPorId(orcamentoId);
        if (o.status() != StatusOrcamento.APROVADO) {
            throw new NegocioException(MSG_NAO_APROVADO);
        }
        ClienteModel cliente = clientes.buscarPorId(o.clienteId()).orElseThrow();
        DadosVidracariaDTO dados = vidracaria.buscar().orElse(null);
        List<ErroCampo> faltas = pendencias(o, cliente, dados);
        if (!faltas.isEmpty()) {
            throw new RegraComCamposException(MSG_FALTAM_DADOS, faltas);
        }
        // documento corrigido para CNPJ depois da aprovação: o resumo sai como solicitado
        boolean solicitar = o.solicitarNf()
                || DocumentoFiscal.CNPJ.equals(DocumentoFiscal.tipo(cliente.getDocumento()));
        try {
            byte[] pdf = gerador.gerar(ResumoFiscalMontador.montar(o, cliente, dados, fiscal, solicitar));
            return new Arquivo(pdf, "resumo-fiscal-" + String.format("%04d", o.numero()) + ".pdf");
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao gerar o resumo fiscal.", e);
        }
    }

    /** Um item por campo faltante; as mensagens não repetem nenhum dado pessoal. */
    static List<ErroCampo> pendencias(OrcamentoDTO o, ClienteModel c, DadosVidracariaDTO v) {
        List<ErroCampo> e = new ArrayList<>();
        if (vazio(c.getDocumento())) {
            e.add(new ErroCampo("cliente.documento", "Informe o CPF ou CNPJ do cliente."));
        }
        if (vazio(c.getEndereco())) {
            e.add(new ErroCampo("cliente.endereco", "Informe o logradouro do cliente."));
        }
        if (vazio(c.getNumero())) {
            e.add(new ErroCampo("cliente.numero", "Informe o número do endereço do cliente."));
        }
        if (vazio(c.getBairro())) {
            e.add(new ErroCampo("cliente.bairro", "Informe o bairro do cliente."));
        }
        if (vazio(c.getCidade())) {
            e.add(new ErroCampo("cliente.cidade", "Informe a cidade do cliente."));
        }
        if (vazio(c.getUf())) {
            e.add(new ErroCampo("cliente.uf", "Informe a UF do cliente."));
        }
        if (vazio(c.getCep())) {
            e.add(new ErroCampo("cliente.cep", "Informe o CEP do cliente."));
        }
        if (v == null) {
            e.add(new ErroCampo("vidracaria", "Preencha os dados da vidraçaria."));
        }
        if (o.dataConclusao() == null) {
            e.add(new ErroCampo("dataConclusao", "Informe a data de conclusão da obra."));
        }
        return e;
    }

    private static boolean vazio(String s) {
        return s == null || s.isBlank();
    }
}
