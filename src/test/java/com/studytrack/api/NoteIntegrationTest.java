package com.studytrack.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NoteIntegrationTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void addsChangesTicksAndDeletesANote() throws Exception {
        String created = mvc.perform(post("/api/v1/notes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"body\":\"Learn records\",\"done\":false}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.kind").value("NOTE"))
                .andReturn().getResponse().getContentAsString();
        String url = "/api/v1/notes/" + objectMapper.readTree(created).get("id").asLong();

        mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"kind\":\"TODO\",\"title\":\"Java\",\"body\":\"Learn records\\n  indented\",\"done\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.body").value("Learn records\n  indented"))
                .andExpect(jsonPath("$.done").value(true));
        mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Java\",\"body\":\"Without a kind it stays a to-do\",\"done\":false}"))
                .andExpect(jsonPath("$.kind").value("TODO"));
        mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"" + "x".repeat(201) + "\",\"body\":\"\",\"done\":false}"))
                .andExpect(status().isBadRequest());
        mvc.perform(delete(url)).andExpect(status().isNoContent());
        mvc.perform(delete(url)).andExpect(status().isNotFound());
    }
}
