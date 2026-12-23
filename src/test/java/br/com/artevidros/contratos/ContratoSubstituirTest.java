package br.com.artevidros.contratos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** HU-27 (T014): gerar de novo substitui o contrato vigente. FR-004. */
class ContratoSubstituirTest extends DocumentosTesteBase {

    @Test
    void gerarDeNovoInativaOAnteriorEMantemUmVigente() throws Exception {
        long primeiro = gerarContrato("").get("id").asLong();
        long segundo = gerarContrato(",\"prazoDiasUteis\":30").get("id").asLong();
        assertThat(segundo).isNotEqualTo(primeiro);
        assertThat(jdbc.queryForObject("SELECT ativo FROM contratos WHERE id = ?", Boolean.class, primeiro)).isFalse();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM contratos WHERE orcamento_id = ? AND ativo", Integer.class,
                orcamentoId)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT prazo_dias_uteis FROM contratos WHERE ativo", Integer.class)).isEqualTo(30);
    }

    @Test
    void contratosDeOrcamentosDiferentesConvivem() throws Exception {
        gerarContrato("");
        long outro = aprovadoDe4600();
        gerarContratoBruto(outro, "");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM contratos WHERE ativo", Integer.class)).isEqualTo(2);
    }
}
