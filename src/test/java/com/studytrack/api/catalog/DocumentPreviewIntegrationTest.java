package com.studytrack.api.catalog;

import com.studytrack.api.llm.FakeLlmClientFactory;
import com.studytrack.api.llm.LlmException;
import com.studytrack.api.support.TestDocuments;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DocumentPreviewIntegrationTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private FakeLlmClientFactory llm;

    @BeforeEach
    @AfterEach
    void resetTheFakeProvider() {
        llm.reset();
    }

    @Test
    void showsTheDocumentsOwnFormattingWithItsPicture() throws Exception {
        llm.answerWith(request -> """
                {"items":[{"question":[1],"answer":[2],"code":[],"topic":"Preview topic","subtopic":"Maps"}]}""");

        String body = mvc.perform(multipart("/api/v1/admin/catalog/documents/preview").file(document()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parts").value(1))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].topic").value("Preview topic"))
                .andExpect(jsonPath("$.items[0].newTopic").value(true))
                .andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("<strong>What is a map?</strong>"), body);
        assertTrue(body.contains("data:image/png;base64,"), body);
    }

    @Test
    void showsTheClearerWordingWithTheDocumentsOwnBesideIt() throws Exception {
        llm.answerWith(request -> """
                {"items":[{"question":[1],"answer":[2],"code":[],"clear":"Q1. What is a Map in Java?",
                "topic":"Preview topic","subtopic":"Maps"}]}""");

        mvc.perform(multipart("/api/v1/admin/catalog/documents/preview").file(document()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].questionHtml").value("<p>What is a Map in Java?</p>"))
                .andExpect(jsonPath("$.items[0].originalQuestionHtml").value("<p><strong>What is a map?</strong></p>"));
    }

    @Test
    void keepsALongQuestionThatTheAiSawCutShort() throws Exception {
        llm.answerWith(request -> """
                {"items":[{"question":[1],"answer":[],"code":[],"clear":"Short?","topic":"T","subtopic":"S"}]}""");
        String question = "What is a map? " + "It has keys. ".repeat(50);
        MockMultipartFile file = new MockMultipartFile("file", "notes.docx", "application/octet-stream",
                TestDocuments.docxWithImage("Collections", question, TestDocuments.pngBytes(4, 4)));

        mvc.perform(multipart("/api/v1/admin/catalog/documents/preview").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].questionHtml", org.hamcrest.Matchers.containsString("It has keys.")))
                .andExpect(jsonPath("$.items[0].originalQuestionHtml").doesNotExist());
    }

    @Test
    void asksAgainInHalvesWhenTheAnswerIsCutOff() throws Exception {
        List<String> lines = new java.util.ArrayList<>();
        for (int number = 0; number < 8; number++) {
            lines.add("What is part " + number + "?");
        }
        llm.answerWith(request -> {
            List<Integer> shown = java.util.regex.Pattern.compile("(?m)^\\[(\\d+)]").matcher(request.userPrompt())
                    .results().map(found -> Integer.valueOf(found.group(1))).toList();
            if (shown.size() > 4) {
                throw new LlmException(LlmException.Reason.TRUNCATED, "cut off");
            }
            return "{\"items\":[" + shown.stream().map(number -> "{\"question\":[" + number
                            + "],\"answer\":[],\"code\":[],\"topic\":\"T\",\"subtopic\":\"S\"}")
                    .collect(java.util.stream.Collectors.joining(",")) + "]}";
        });
        MockMultipartFile pdf = new MockMultipartFile("file", "notes.pdf", "application/pdf", TestDocuments.pdfWithPages(lines));

        mvc.perform(multipart("/api/v1/admin/catalog/documents/preview").file(pdf))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parts").value(1))
                .andExpect(jsonPath("$.items.length()").value(8))
                .andExpect(jsonPath("$.items[7].questionHtml").value("<p>What is part 7?</p>"));
    }

    @Test
    void givesUpWhenEvenSmallPiecesAreCutOff() throws Exception {
        llm.answerWith(request -> {
            throw new LlmException(LlmException.Reason.TRUNCATED, "Groq's answer was cut off");
        });

        mvc.perform(multipart("/api/v1/admin/catalog/documents/preview").file(document()))
                .andExpect(status().isFailedDependency());
        assertTrue(llm.getRequests().size() <= 4, "calls: " + llm.getRequests().size());
    }

    @Test
    void takesTheTextBelowAQuestionAsTheAnswerTheAiLeftOut() throws Exception {
        llm.answerWith(request -> """
                {"items":[{"question":[0],"answer":[],"code":[],"topic":"T","subtopic":"S"},
                {"question":[3],"answer":[4],"code":[],"topic":"T","subtopic":"S"}]}""");
        MockMultipartFile pdf = new MockMultipartFile("file", "notes.pdf", "application/pdf", TestDocuments.pdfWithPages(
                List.of("What is a map?", "It stores keys.", "Is this lost?", "What is a set?", "Unique values.")));

        mvc.perform(multipart("/api/v1/admin/catalog/documents/preview").file(pdf))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].answerHtml").value("<p>It stores keys.</p>"))
                .andExpect(jsonPath("$.items[1].answerHtml").value("<p>Unique values.</p>"))
                .andExpect(jsonPath("$.items[2].topic").doesNotExist())
                .andExpect(jsonPath("$.items[2].answerHtml").value("<p>Is this lost?</p>"));
    }

    @Test
    void putsCodeInACodeBoxAndThePictureBelowInTheAnswer() throws Exception {
        llm.answerWith(request -> """
                {"items":[{"question":[1],"answer":[],"code":[1],"topic":"Preview topic","subtopic":""}]}""");

        String body = mvc.perform(multipart("/api/v1/admin/catalog/documents/preview").file(document()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].answerHtml", org.hamcrest.Matchers.containsString("data:image/png")))
                .andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("<pre><code>What is a map?</code></pre>"), body);
    }

    @Test
    void readsAPdfLineByLineAndJoinsTheLinesOfAnAnswer() throws Exception {
        llm.answerWith(request -> """
                {"items":[{"question":[0],"answer":[1,2],"code":[],"topic":"Preview topic","subtopic":"Maps"}]}""");
        MockMultipartFile pdf = new MockMultipartFile("file", "notes.pdf", "application/pdf",
                TestDocuments.pdfWithPages(List.of("What is a map?", "It stores keys", "and values.")));

        String body = mvc.perform(multipart("/api/v1/admin/catalog/documents/preview").file(pdf))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].questionHtml").value("<p>What is a map?</p>"))
                .andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("<p>It stores keys<br>and values.</p>"), body);
    }

    @Test
    void refusesAFileThatIsNotWordOrPdf() throws Exception {
        mvc.perform(multipart("/api/v1/admin/catalog/documents/preview")
                        .file(new MockMultipartFile("file", "notes.txt", "text/plain", "Hello".getBytes())))
                .andExpect(status().isUnsupportedMediaType());
    }

    private static MockMultipartFile document() throws Exception {
        return new MockMultipartFile("file", "notes.docx", "application/octet-stream",
                TestDocuments.docxWithImage("Collections", "What is a map?", TestDocuments.pngBytes(4, 4)));
    }
}
