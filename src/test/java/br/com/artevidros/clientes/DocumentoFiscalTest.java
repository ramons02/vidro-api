package br.com.artevidros.clientes;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.clientes.DocumentoFiscal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** HU-30 (T002): vetores de CPF e CNPJ; os mesmos valem no app (SC-001). */
class DocumentoFiscalTest {

    @ParameterizedTest
    @ValueSource(strings = {"52998224725", "529.982.247-25", "11144477735"})
    void cpfComVerificadoresCorretosEAceito(String cpf) {
        assertThat(DocumentoFiscal.tipo(DocumentoFiscal.normalizar(cpf))).isEqualTo("CPF");
    }

    @ParameterizedTest
    @ValueSource(strings = {"52998224726", "5299822472", "529982247250", "00000000000", "11111111111", "abc98224725"})
    void cpfInvalidoERecusado(String cpf) {
        assertThat(DocumentoFiscal.valido(DocumentoFiscal.normalizar(cpf))).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"11222333000181", "11.222.333/0001-81", "12ABC34501DE35", "12abc34501de35", "12.ABC.345/01DE-35"})
    void cnpjNumericoEAlfanumericoValidos(String cnpj) {
        assertThat(DocumentoFiscal.tipo(DocumentoFiscal.normalizar(cnpj))).isEqualTo("CNPJ");
    }

    @ParameterizedTest
    @ValueSource(strings = {"11222333000182", "12ABC34501DE36", "00000000000000", "AAAAAAAAAAAAAA", "12ABC34501DEAB",
            "1122233300018", "11222333000181X", "12ABC34501DE3"})
    void cnpjInvalidoERecusado(String cnpj) {
        assertThat(DocumentoFiscal.valido(DocumentoFiscal.normalizar(cnpj))).isFalse();
    }

    @Test
    void normalizarIgnoraPontuacaoEPassaParaMaiusculasEVazioViraNulo() {
        assertThat(DocumentoFiscal.normalizar(" 12.abc.345/01de-35 ")).isEqualTo("12ABC34501DE35");
        assertThat(DocumentoFiscal.normalizar("   ")).isNull();
        assertThat(DocumentoFiscal.normalizar(null)).isNull();
        assertThat(DocumentoFiscal.tipo(null)).isNull();
    }
}
