package br.com.artevidros.auth;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.auth.MensagemEmail;
import br.com.artevidros.business.auth.TextoEmailRecuperacao;
import org.junit.jupiter.api.Test;

class TextoEmailRecuperacaoTest {

    @Test
    void textoEmPortuguesComPrazoEAvisoDeIgnorar() {
        MensagemEmail m = TextoEmailRecuperacao.montar("ana@exemplo.com.br", "Ana", "https://app.exemplo.com.br", "abc123");
        assertThat(m.para()).isEqualTo("ana@exemplo.com.br");
        assertThat(m.assunto()).isEqualTo("Recuperação de senha - Arte Vidros");
        assertThat(m.texto()).startsWith("Olá, Ana.")
                .contains("https://app.exemplo.com.br/sistema/redefinir-senha?token=abc123")
                .contains("O link vale por 30 minutos e só pode ser usado uma vez.")
                .contains("Se você não pediu a recuperação, ignore esta mensagem; sua senha não muda.");
        assertThat(m.html()).contains("href=\"https://app.exemplo.com.br/sistema/redefinir-senha?token=abc123\"");
    }

    @Test
    void escapaONomeNoHtmlERemoveBarraFinalDaUrl() {
        MensagemEmail m = TextoEmailRecuperacao.montar("a@b.com", "<b>Ana</b>", "https://app.exemplo.com.br/", "t");
        assertThat(m.html()).doesNotContain("<b>Ana</b>").contains("&lt;b&gt;Ana&lt;/b&gt;");
        assertThat(m.texto()).contains("https://app.exemplo.com.br/sistema/redefinir-senha?token=t");
    }
}
