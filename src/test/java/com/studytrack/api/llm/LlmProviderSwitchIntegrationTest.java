package com.studytrack.api.llm;

import com.studytrack.api.llm.LlmDtos.LlmConnectionSettings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** A switched-off provider is neither offered nor called. */
@SpringBootTest(properties = {"app.llm.fallback-order=ANTHROPIC,GROQ", "app.llm.provider=ANTHROPIC",
        "app.llm.anthropic.api-key=test-key", "app.llm.groq.api-key=test-key",
        "spring.datasource.url=jdbc:h2:mem:provider-switches;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"})
@ActiveProfiles("test")
@AutoConfigureMockMvc
class LlmProviderSwitchIntegrationTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private LlmSettingsService llmSettingsService;

    @AfterEach
    void switchEverythingOn() {
        jdbcTemplate.update("DELETE FROM study_track.llm_provider_switches");
    }

    @Test
    void aSwitchedOffProviderLeavesTheChainAndCannotBeSavedOrTested() throws Exception {
        mvc.perform(put("/api/v1/settings/llm/providers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":[\"GROQ\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.provider").value("GROQ"))
                .andExpect(jsonPath("$.fallbackOrder.length()").value(1))
                .andExpect(jsonPath("$.providers[?(@.provider == 'ANTHROPIC')].enabled").value(false));

        String anthropic = "{\"provider\":\"ANTHROPIC\",\"model\":\"m\"}";
        mvc.perform(put("/api/v1/settings/llm").contentType(MediaType.APPLICATION_JSON).content(anthropic))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/settings/llm/test").contentType(MediaType.APPLICATION_JSON).content(anthropic))
                .andExpect(jsonPath("$.ok").value(false));
    }

    @Test
    void everyProvidersUseIsListed() throws Exception {
        mvc.perform(get("/api/v1/settings/llm/usage"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(LlmProvider.values().length + 3))
                .andExpect(jsonPath("$[?(@.provider == 'GEMINI')].model").value(org.hamcrest.Matchers.contains(
                        "gemini-3.6-flash", "gemini-3-flash-preview", "gemini-3.5-flash-lite", "gemini-3.1-flash-lite")))
                .andExpect(jsonPath("$[0].requests").value(0))
                .andExpect(jsonPath("$[0].dailyLimit").doesNotExist());
    }

    @Test
    void withEveryProviderOffNoClientIsBuilt() throws Exception {
        mvc.perform(put("/api/v1/settings/llm/providers").contentType(MediaType.APPLICATION_JSON)
                .content("{\"enabled\":[]}")).andExpect(status().isOk());

        mvc.perform(get("/api/v1/settings/llm")).andExpect(jsonPath("$.fallbackOrder.length()").value(0));
        LlmConnectionSettings connection = new LlmConnectionSettings(LlmProvider.ANTHROPIC, "m", "http://localhost");
        assertThrows(LlmException.class, () -> llmSettingsService.createClient(connection));
    }
}
