package br.com.artevidros.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

class SaudeTest extends IntegracaoBase {

    @Test
    void saudeRespondeSemLoginESemDetalhes() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());
    }

    @Test
    void outrosPontosDoActuatorNaoFicamAbertos() throws Exception {
        mvc.perform(get("/api/env")).andExpect(status().isUnauthorized());
    }
}
