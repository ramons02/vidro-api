package br.com.artevidros.fornecedores;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;

import br.com.artevidros.business.fornecedores.CategoriaFornecedor;
import br.com.artevidros.business.fornecedores.FornecedorDTO;
import br.com.artevidros.business.fornecedores.IFornecedorService;
import br.com.artevidros.core.exceptions.HttpException;
import br.com.artevidros.core.exceptions.NegocioException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** HU-21 (T014): consultas de leitura reaproveitadas pelas HUs 16 e 26. FR-015. */
class FornecedorConsultaTest extends FornecedorTesteBase {
    @Autowired
    private IFornecedorService service;

    @Test
    void buscaAtivosPorCategoriaOrdenadosPorNome() throws Exception {
        cadastrarBruto(corpo("Zeta", "3133334444", null, "[\"VIDRO\",\"FERRAGEM\"]", null, "1"));
        cadastrarBruto(corpo("Alfa", "3133334445", null, "[\"VIDRO\"]", null, "2"));
        cadastrarBruto(corpo("Beta", "3133334446", null, "[\"ALUMINIO\"]", null, "3"));
        long inativo = cadastrar("Gama");
        chamar(patch("/api/fornecedores/" + inativo + "/inativar"));

        List<FornecedorDTO> vidro = service.buscarAtivosPorCategoria(CategoriaFornecedor.VIDRO);
        assertThat(vidro).extracting(FornecedorDTO::getNome).containsExactly("Alfa", "Zeta");
        assertThat(service.buscarAtivosPorCategoria(CategoriaFornecedor.ACESSORIO)).isEmpty();
        assertThat(service.buscarAtivosPorCategoria(CategoriaFornecedor.ALUMINIO)).hasSize(1);
        assertThat(service.buscarAtivosPorCategoria(CategoriaFornecedor.VIDRO).get(0).getWhatsapp()).isNull();
    }

    @Test
    void contarUsosSomaMaterialAtivoEIgnoraInativoEInexistente() throws Exception {
        long f = cadastrar("Vidros Exemplo");
        assertThat(service.contarUsos(f)).isZero();
        long m1 = materialVidro("Incolor 6mm", f);
        materialVidro("Incolor 8mm", f);
        assertThat(service.contarUsos(f)).isEqualTo(2);
        chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/materiais/" + m1 + "/inativar"));
        assertThat(service.contarUsos(f)).isEqualTo(1);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.contarUsos(999999)).isInstanceOf(HttpException.class);
    }

    @Test
    void exigirAtivoParaVinculoRecusaInexistenteEInativo() throws Exception {
        long f = cadastrar("Vidros Exemplo");
        service.exigirAtivoParaVinculo(f);
        chamar(patch("/api/fornecedores/" + f + "/inativar"));
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.exigirAtivoParaVinculo(f))
                .isInstanceOf(NegocioException.class).hasMessage("Fornecedor inativo não pode ser vinculado.");
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.exigirAtivoParaVinculo(999999))
                .isInstanceOf(NegocioException.class).hasMessage("Fornecedor não encontrado.");
    }
}
