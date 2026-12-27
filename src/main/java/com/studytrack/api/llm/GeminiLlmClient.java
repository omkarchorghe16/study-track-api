package com.studytrack.api.llm;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.studytrack.api.llm.LlmDtos.LlmConnectionCheck;
import com.studytrack.api.llm.LlmDtos.LlmExtractionRequest;
import com.studytrack.api.llm.LlmDtos.LlmExtractionResult;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Google's Gemini {@code generateContent} with a JSON Schema response, as in Folio Pro. The key goes in the
 * {@code x-goog-api-key} header, never in the URL.
 */
public class GeminiLlmClient implements LlmClient {
    private static final String NAME = "Gemini";

    private final RestClient restClient;
    private final String model;
    private final int maxOutputTokens;

    /** {@code restClient} must already carry the base URL, timeouts and the key header. */
    public GeminiLlmClient(RestClient restClient, String model, int maxOutputTokens) {
        this.restClient = restClient;
        this.model = model;
        this.maxOutputTokens = maxOutputTokens;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record GenerateResponse(List<Candidate> candidates, Usage usageMetadata) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Candidate(Content content, String finishReason) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Content(List<Part> parts) {
    }

    /** {@code thought} parts are the model's reasoning, not its answer. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Part(String text, Boolean thought) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Usage(long promptTokenCount, long candidatesTokenCount) {
    }

    @Override
    public LlmExtractionResult extract(LlmExtractionRequest request) {
        List<Map<String, Object>> contents = new ArrayList<>();
        contents.add(turn("user", request.userPrompt()));
        if (request.isRetry()) {
            contents.add(turn("model", request.previousAnswer()));
            contents.add(turn("user", request.correction()));
        }
        Map<String, Object> body = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", request.systemPrompt()))),
                "contents", contents,
                "generationConfig", Map.of(
                        "responseMimeType", MediaType.APPLICATION_JSON_VALUE,
                        "responseJsonSchema", request.outputSchema(),
                        "maxOutputTokens", maxOutputTokens));
        GenerateResponse response;
        try {
            response = restClient.post().uri("/models/{model}:generateContent", model)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body).retrieve().body(GenerateResponse.class);
        } catch (RestClientException exception) {
            throw LlmErrors.translateFailure(NAME, exception);
        }
        if (response == null || response.candidates() == null || response.candidates().isEmpty()) {
            throw new LlmException(LlmException.Reason.REFUSED, "Gemini returned no answer");
        }
        Candidate candidate = response.candidates().getFirst();
        if ("MAX_TOKENS".equals(candidate.finishReason())) {
            throw new LlmException(LlmException.Reason.TRUNCATED, NAME + "'s answer was cut off at its output token limit");
        }
        if (!"STOP".equals(candidate.finishReason()) || candidate.content() == null || candidate.content().parts() == null) {
            throw new LlmException(LlmException.Reason.REFUSED, "The model declined to answer");
        }
        String text = candidate.content().parts().stream()
                .filter(part -> !Boolean.TRUE.equals(part.thought()) && part.text() != null)
                .map(Part::text)
                .collect(Collectors.joining());
        Usage usage = response.usageMetadata();
        return new LlmExtractionResult(text, usage == null ? 0 : usage.promptTokenCount(),
                usage == null ? 0 : usage.candidatesTokenCount());
    }

    @Override
    public LlmConnectionCheck testConnection() {
        try {
            restClient.get().uri("/models/{model}", model).retrieve().toBodilessEntity();
            return new LlmConnectionCheck(true, "Connected to Gemini; model " + model + " is available");
        } catch (RestClientException exception) {
            return new LlmConnectionCheck(false, LlmErrors.translateFailure(NAME, exception).getMessage());
        }
    }

    private static Map<String, Object> turn(String role, String text) {
        return Map.of("role", role, "parts", List.of(Map.of("text", text)));
    }
}
