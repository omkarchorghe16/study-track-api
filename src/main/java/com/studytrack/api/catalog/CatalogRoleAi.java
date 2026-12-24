package com.studytrack.api.catalog;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.studytrack.api.ai.AiFeature;
import com.studytrack.api.ai.AiGuard;
import com.studytrack.api.llm.LlmDtos.LlmExtractionRequest;
import com.studytrack.api.llm.LlmException;
import com.studytrack.api.llm.LlmSettingsService;
import com.studytrack.api.llm.LlmSettingsService.ImportLlmSettings;
import com.studytrack.api.user.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

/** The AI call behind adding roles, and the tidying of what it answers. */
@Component
class CatalogRoleAi {
    static final int MAX_NAME_LENGTH = 120;

    private final CurrentUser currentUser;
    private final LlmSettingsService llmSettingsService;
    private final ObjectMapper objectMapper;
    private final AiGuard aiGuard;

    CatalogRoleAi(CurrentUser currentUser, LlmSettingsService llmSettingsService, ObjectMapper objectMapper,
                  AiGuard aiGuard) {
        this.currentUser = currentUser;
        this.llmSettingsService = llmSettingsService;
        this.objectMapper = objectMapper;
        this.aiGuard = aiGuard;
    }

    /** One AI call, outside any transaction. */
    <T> T ask(LlmExtractionRequest request, Class<T> type) {
        ImportLlmSettings settings = llmSettingsService.findImportSettings(currentUser.getUserId());
        if (!settings.enabled()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "AI is switched off in Settings");
        }
        aiGuard.use(AiFeature.ROLES, null);
        try {
            return objectMapper.readValue(
                    llmSettingsService.createClient(settings.connection()).extract(request).text(), type);
        } catch (LlmException exception) {
            throw new ResponseStatusException(exception.getReason() == LlmException.Reason.CONFIGURATION
                    ? HttpStatus.CONFLICT : HttpStatus.FAILED_DEPENDENCY, exception.getMessage(), exception);
        } catch (JacksonException exception) {
            throw new ResponseStatusException(HttpStatus.FAILED_DEPENDENCY, "The AI answer could not be read", exception);
        }
    }

    static <T> List<T> orEmpty(List<T> list) {
        return list == null ? List.of() : list;
    }

    static String clean(String text, int maxLength) {
        String cleaned = text == null ? "" : text.strip().replaceAll("\\s+", " ");
        return cleaned.length() > maxLength ? cleaned.substring(0, maxLength).strip() : cleaned;
    }

    static String keyOf(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
