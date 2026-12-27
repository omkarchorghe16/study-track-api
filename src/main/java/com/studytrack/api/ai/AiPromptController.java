package com.studytrack.api.ai;

import com.studytrack.api.ai.AiPromptDtos.AiPromptRequest;
import com.studytrack.api.ai.AiPromptDtos.AiPromptResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/ai/prompts")
@Tag(name = "AI prompts", description = "Instructions to the AI, kept in the database (admin only)")
public class AiPromptController {
    private final AiPromptService aiPromptService;

    public AiPromptController(AiPromptService aiPromptService) {
        this.aiPromptService = aiPromptService;
    }

    @GetMapping
    @Operation(summary = "Every prompt an admin can change")
    @ApiResponse(responseCode = "403", description = "The current user is not an admin")
    public List<AiPromptResponse> listPrompts() {
        return aiPromptService.listPrompts();
    }

    @PutMapping("/{key}")
    @Operation(summary = "Change a prompt's text",
            description = "Used from the next AI call on. Answers saved earlier stay as they are.")
    @ApiResponse(responseCode = "403", description = "The current user is not an admin")
    @ApiResponse(responseCode = "404", description = "No such prompt")
    public AiPromptResponse updatePrompt(@PathVariable String key, @Valid @RequestBody AiPromptRequest request) {
        return aiPromptService.updatePrompt(key, request.content());
    }
}
