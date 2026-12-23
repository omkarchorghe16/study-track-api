package com.studytrack.api.ratelimit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The request filters and the shared error body. Own database, because the limit needs its own context. */
@SpringBootTest(properties = {"app.rate-limit.per-minute=2",
        "spring.datasource.url=jdbc:h2:mem:request-handling;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RequestHandlingIntegrationTest {
    @Autowired
    private MockMvc mvc;

    @Test
    void expensivePostsAreLimited() throws Exception {
        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/api/v1/settings/llm/test"));
        }
        mvc.perform(post("/api/v1/settings/llm/test"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.message").exists());
        mvc.perform(get("/api/v1/status")).andExpect(status().isOk());
    }

    @Test
    void errorsAreProblemsAndCarryTheRequestId() throws Exception {
        mvc.perform(get("/api/v1/nothing-here").header("X-Request-ID", "abc-123"))
                .andExpect(status().isNotFound())
                .andExpect(header().string("X-Request-ID", "abc-123"))
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("No endpoint matches this path"));
        mvc.perform(delete("/api/v1/status")).andExpect(status().isMethodNotAllowed());
    }
}
