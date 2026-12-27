package com.studytrack.api.ai;

import com.studytrack.api.ai.AiPromptDtos.AiPromptResponse;
import com.studytrack.api.user.CurrentUser;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.List;
import java.util.NoSuchElementException;

/** Instructions to the AI that are kept in the database, so an admin can change them without a new release. */
@Service
public class AiPromptService {
    /** How a topic or subtopic is explained. */
    public static final String SUBTOPIC_LESSON = "SUBTOPIC_LESSON";

    private final AiPromptRepository aiPromptRepository;
    private final CurrentUser currentUser;
    private final Clock clock;

    public AiPromptService(AiPromptRepository aiPromptRepository, CurrentUser currentUser, Clock clock) {
        this.aiPromptRepository = aiPromptRepository;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    /** The text to send now; for the features, whoever the user is. */
    public String readContent(String key) {
        return findPrompt(key).content();
    }

    public List<AiPromptResponse> listPrompts() {
        currentUser.requireAdmin("see the AI prompts");
        return aiPromptRepository.listPrompts();
    }

    public AiPromptResponse updatePrompt(String key, String content) {
        currentUser.requireAdmin("change the AI prompts");
        if (!aiPromptRepository.updateContent(key, content.strip(), clock.instant())) {
            throw notFound(key);
        }
        return findPrompt(key);
    }

    private AiPromptResponse findPrompt(String key) {
        return aiPromptRepository.findPrompt(key).orElseThrow(() -> notFound(key));
    }

    private static NoSuchElementException notFound(String key) {
        return new NoSuchElementException("Prompt " + key + " not found");
    }
}
