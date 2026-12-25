package com.studytrack.api.catalog;

import com.studytrack.api.catalog.CatalogDtos.CatalogTopicResponse;
import com.studytrack.api.catalog.CatalogDtos.CatalogSubtopicNodeResponse;
import com.studytrack.api.catalog.CatalogDtos.CatalogRoleSummary;
import com.studytrack.api.catalog.CatalogDtos.CatalogTrackResponse;
import com.studytrack.api.topic.TopicDtos.TopicResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/v1/catalog")
@Tag(name = "Catalog", description = "Shared tracks, topics and subtopics that users can copy into their own topics")
public class CatalogController {
    private static final String CSV_TEMPLATE = """
            track,topic,subtopic_path,question,answer,difficulty
            Sample Role (delete these rows),Java,Collections,,,
            Sample Role (delete these rows),Java,Collections > HashMap,What is the default load factor of a HashMap?,"0.75: the table doubles in size when it is 75% full.",EASY
            Sample Role (delete these rows),Java,Collections > HashMap,How do you read a value with a fallback?,"Use getOrDefault:

            ```
            int count = counts.getOrDefault(word, 0);
            ```",MEDIUM
            Sample Role (delete these rows),Java,Collections > ArrayList,When is ArrayList slow?,"- Inserting in the middle
            - Removing from the front",MEDIUM
            Sample Role (delete these rows),Spring Boot,,,,
            """;

    private final CatalogService catalogService;
    private final PreferredRoleService preferredRoleService;

    public CatalogController(CatalogService catalogService, PreferredRoleService preferredRoleService) {
        this.catalogService = catalogService;
        this.preferredRoleService = preferredRoleService;
    }

    @GetMapping("/preferred-roles")
    @Operation(summary = "List my roles", description = "Ids of the tracks the current user is preparing for.")
    public List<Long> listPreferredRoles() {
        return preferredRoleService.listPreferredRoles();
    }

    @PutMapping("/preferred-roles/{trackId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Add a role to my roles", description = "Its topics are then listed first among my topics.")
    @ApiResponse(responseCode = "404", description = "No such track")
    public void addPreferredRole(@PathVariable Long trackId) {
        preferredRoleService.addPreferredRole(trackId);
    }

    @DeleteMapping("/preferred-roles/{trackId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove a role from my roles")
    public void removePreferredRole(@PathVariable Long trackId) {
        preferredRoleService.removePreferredRole(trackId);
    }

    @GetMapping("/roles")
    @Operation(summary = "List every role", description = "Approved or not; only an approved (ready) role shows topics.")
    public List<CatalogRoleSummary> listRoles() {
        return catalogService.listRoles();
    }

    @GetMapping("/tracks")
    @Operation(summary = "List tracks", description = "All catalog tracks with their topic counts.")
    public List<CatalogTrackResponse> listTracks() {
        return catalogService.listTracks();
    }

    @GetMapping("/tracks/{trackId}/topics")
    @Operation(summary = "List the topics of a track",
            description = "With subtopic counts, and the id of the user's own topic when it was already added.")
    @ApiResponse(responseCode = "404", description = "No such track")
    public List<CatalogTopicResponse> listTrackTopics(@PathVariable Long trackId) {
        return catalogService.listTrackTopics(trackId);
    }

    @GetMapping("/topics/{catalogTopicId}/subtopics")
    @Operation(summary = "Get the subtopic tree of a catalog topic")
    @ApiResponse(responseCode = "404", description = "No such catalog topic")
    public List<CatalogSubtopicNodeResponse> listTopicSubtopics(@PathVariable Long catalogTopicId) {
        return catalogService.listTopicSubtopics(catalogTopicId);
    }

    @PostMapping("/topics/{catalogTopicId}/enroll")
    @Operation(summary = "Add a catalog topic to my topics",
            description = "Creates the user's own topic with a copy of the whole subtopic tree and its starter questions.")
    @ApiResponse(responseCode = "201", description = "Created")
    @ApiResponse(responseCode = "404", description = "No such catalog topic")
    @ApiResponse(responseCode = "409", description = "Already added, or the user has a topic with this name")
    public ResponseEntity<TopicResponse> enrollInTopic(@PathVariable Long catalogTopicId) {
        TopicResponse created = catalogService.enrollInTopic(catalogTopicId);
        return ResponseEntity.created(URI.create("/api/v1/topics/" + created.id())).body(created);
    }

    @GetMapping("/template.csv")
    @Operation(summary = "Download a sample catalog CSV",
            description = "Columns: track, topic, subtopic_path (levels separated by \">\"), and optionally question, answer, "
                    + "difficulty for a question. An admin uploads such a file; everything in it is approved and visible at once.")
    public ResponseEntity<byte[]> getCsvTemplate() {
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("catalog-template.csv").build().toString())
                .body(CSV_TEMPLATE.getBytes(StandardCharsets.UTF_8));
    }
}
