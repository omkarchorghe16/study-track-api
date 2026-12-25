package com.studytrack.api.stats;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StudyTimeIntegrationTest {
    @Autowired
    private MockMvc mvc;

    @Test
    void addsUpTodaysStudyTimeAndRefusesTooMuchAtOnce() throws Exception {
        for (int i = 0; i < 2; i++) {
            mvc.perform(post("/api/v1/stats/study-time").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"seconds\":60}")).andExpect(status().isNoContent());
        }
        mvc.perform(post("/api/v1/stats/study-time").contentType(MediaType.APPLICATION_JSON)
                .content("{\"seconds\":4000}")).andExpect(status().isBadRequest());

        mvc.perform(get("/api/v1/stats/activity").param("days", "1"))
                .andExpect(jsonPath("$[0].studySeconds").value(120));
    }
}
