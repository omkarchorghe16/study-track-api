package com.studytrack.api.topic;

import com.studytrack.api.topic.TopicDtos.TopicRequest;
import com.studytrack.api.topic.TopicDtos.TopicResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/topics")
@Tag(name = "Topics", description = "Courses or prep tracks that hold a subtopic tree")
public class TopicController {
    private final TopicService topicService;

    public TopicController(TopicService topicService) {
        this.topicService = topicService;
    }

    @GetMapping
    @Operation(summary = "List topics", description = "All topics of the current user, by sort order then name, with subtopic and item counts.")
    public List<TopicResponse> listTopics() {
        return topicService.listTopics();
    }

    @GetMapping("/{topicId}")
    @Operation(summary = "Get a topic")
    @ApiResponse(responseCode = "404", description = "No such topic for the current user")
    public TopicResponse getTopic(@PathVariable Long topicId) {
        return topicService.getTopic(topicId);
    }

    @PostMapping
    @Operation(summary = "Create a topic")
    @ApiResponse(responseCode = "201", description = "Created")
    @ApiResponse(responseCode = "409", description = "The user already has a topic with this name")
    public ResponseEntity<TopicResponse> createTopic(@Valid @RequestBody TopicRequest request) {
        TopicResponse created = topicService.createTopic(request);
        return ResponseEntity.created(URI.create("/api/v1/topics/" + created.id())).body(created);
    }

    @PutMapping("/{topicId}")
    @Operation(summary = "Replace a topic")
    @ApiResponse(responseCode = "409", description = "The user already has another topic with this name")
    public TopicResponse replaceTopic(@PathVariable Long topicId, @Valid @RequestBody TopicRequest request) {
        return topicService.replaceTopic(topicId, request);
    }

    @PostMapping("/{topicId}/remove")
    @Operation(summary = "Remove a topic from my topics", description = "Progress is kept; restore brings it back.")
    public TopicResponse removeTopic(@PathVariable Long topicId) {
        return topicService.setRemoved(topicId, true);
    }

    @PostMapping("/{topicId}/restore")
    @Operation(summary = "Put a removed topic back into my topics")
    public TopicResponse restoreTopic(@PathVariable Long topicId) {
        return topicService.setRemoved(topicId, false);
    }

    @DeleteMapping("/{topicId}")
    @Operation(summary = "Delete a topic", description = "Also deletes all its subtopics and items.")
    @ApiResponse(responseCode = "204", description = "Deleted")
    public ResponseEntity<Void> deleteTopic(@PathVariable Long topicId) {
        topicService.deleteTopic(topicId);
        return ResponseEntity.noContent().build();
    }
}
