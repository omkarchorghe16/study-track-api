package com.studytrack.api.subtopic;

import com.studytrack.api.subtopic.SubtopicDtos.CreateSubtopicRequest;
import com.studytrack.api.subtopic.SubtopicDtos.MoveSubtopicRequest;
import com.studytrack.api.subtopic.SubtopicDtos.SubtopicMatchResponse;
import com.studytrack.api.subtopic.SubtopicDtos.ReplaceSubtopicRequest;
import com.studytrack.api.subtopic.SubtopicDtos.SubtopicNodeResponse;
import com.studytrack.api.subtopic.SubtopicDtos.SubtopicResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/** Subtopic routes; the tree is read under its topic, everything else under {@code /subtopics}. */
@RestController
@Validated
@RequestMapping("/api/v1")
@Tag(name = "Subtopics", description = "The subtopic tree inside a topic")
public class SubtopicController {
    private final SubtopicService subtopicService;

    private final SubtopicSearchService subtopicSearchService;

    public SubtopicController(SubtopicService subtopicService, SubtopicSearchService subtopicSearchService) {
        this.subtopicSearchService = subtopicSearchService;
        this.subtopicService = subtopicService;
    }

    @GetMapping("/topics/{topicId}/subtopics")
    @Operation(summary = "Get a topic's subtopic tree", description = "Top-level subtopics with nested children and item counts.")
    @ApiResponse(responseCode = "404", description = "No such topic for the current user")
    public List<SubtopicNodeResponse> listSubtopicTree(@PathVariable Long topicId) {
        return subtopicService.listSubtopicTree(topicId);
    }

    @GetMapping("/subtopics/search")
    @Operation(summary = "Find subtopics by name",
            description = "Across the user's topics. Spaces and punctuation are ignored: multi-threading finds Multithreading.")
    public List<SubtopicMatchResponse> searchSubtopics(@RequestParam @NotBlank @Size(max = 200) String q,
                                                       @RequestParam(defaultValue = "10") @Min(1) @Max(50) int limit) {
        return subtopicSearchService.searchSubtopics(q, limit);
    }

    @GetMapping("/subtopics/{subtopicId}")
    @Operation(summary = "Get a subtopic")
    public SubtopicResponse getSubtopic(@PathVariable Long subtopicId) {
        return subtopicService.getSubtopic(subtopicId);
    }

    @PostMapping("/subtopics")
    @Operation(summary = "Create a subtopic")
    @ApiResponse(responseCode = "201", description = "Created")
    @ApiResponse(responseCode = "400", description = "Validation failed or the parent is in another topic")
    public ResponseEntity<SubtopicResponse> createSubtopic(@Valid @RequestBody CreateSubtopicRequest request) {
        SubtopicResponse created = subtopicService.createSubtopic(request);
        return ResponseEntity.created(URI.create("/api/v1/subtopics/" + created.id())).body(created);
    }

    @PutMapping("/subtopics/{subtopicId}")
    @Operation(summary = "Replace a subtopic's name, description and sort order")
    public SubtopicResponse replaceSubtopic(@PathVariable Long subtopicId, @Valid @RequestBody ReplaceSubtopicRequest request) {
        return subtopicService.replaceSubtopic(subtopicId, request);
    }

    @PatchMapping("/subtopics/{subtopicId}/move")
    @Operation(summary = "Move a subtopic", description = "Sets a new parent (null for top level) and sort order within the same topic.")
    @ApiResponse(responseCode = "400", description = "Parent is in another topic, or is the subtopic itself or a subtopic")
    public SubtopicResponse moveSubtopic(@PathVariable Long subtopicId, @Valid @RequestBody MoveSubtopicRequest request) {
        return subtopicService.moveSubtopic(subtopicId, request);
    }

    @DeleteMapping("/subtopics/{subtopicId}")
    @Operation(summary = "Delete a subtopic", description = "Also deletes its subtopics and all their items.")
    @ApiResponse(responseCode = "204", description = "Deleted")
    public ResponseEntity<Void> deleteSubtopic(@PathVariable Long subtopicId) {
        subtopicService.deleteSubtopic(subtopicId);
        return ResponseEntity.noContent().build();
    }
}
