package com.studytrack.api.llm;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Counts every question sent to one model, repeats included, and reads what its answer says about the limit. */
record LlmUsageInterceptor(LlmModel model, LlmUsage usage) implements ClientHttpRequestInterceptor {

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        // A connection test only reads the model list, which is not limited.
        if (request.getMethod() != HttpMethod.POST) {
            return execution.execute(request, body);
        }
        ClientHttpResponse response;
        try {
            response = execution.execute(request, body);
        } catch (IOException exception) {
            usage.recordRequest(model, true);
            throw exception;
        }
        usage.recordRequest(model, response.getStatusCode().isError());
        usage.readHeaders(model, response.getHeaders());
        if (response.getStatusCode().value() == HttpStatus.TOO_MANY_REQUESTS.value()) {
            // The factory buffers answers, so the client can read the body again.
            usage.readLimitAnswer(model, new String(response.getBody().readAllBytes(), StandardCharsets.UTF_8));
        }
        return response;
    }
}
