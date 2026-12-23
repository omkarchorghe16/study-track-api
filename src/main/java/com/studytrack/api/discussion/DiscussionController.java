package com.studytrack.api.discussion;

import com.studytrack.api.discussion.DiscussionDtos.DiscussionResponse;
import com.studytrack.api.discussion.DiscussionDtos.SendMessageRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/discussions")
@Tag(name = "Discussions", description = "Chat with the AI about a question or a subtopic")
public class DiscussionController {
    private final DiscussionService discussionService;

    public DiscussionController(DiscussionService discussionService) {
        this.discussionService = discussionService;
    }

    @GetMapping
    @Operation(summary = "Read a discussion", description = "Give either itemId or subtopicId.")
    public DiscussionResponse readDiscussion(@RequestParam(required = false) Long itemId,
                                             @RequestParam(required = false) Long subtopicId) {
        return discussionService.readDiscussion(itemId, subtopicId);
    }

    @PostMapping
    @Operation(summary = "Ask the AI", description = "Sends a message and returns the whole discussion with the reply. 429 past the daily limit, 409 when AI is off or not configured, 424 when the AI fails.")
    public DiscussionResponse sendMessage(@Valid @RequestBody SendMessageRequest request) {
        return discussionService.sendMessage(request);
    }

    @PostMapping("/messages/{messageId}/notes")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Save an AI reply to the question's notes")
    public void saveReplyToNotes(@PathVariable Long messageId) {
        discussionService.saveReplyToNotes(messageId);
    }
}
