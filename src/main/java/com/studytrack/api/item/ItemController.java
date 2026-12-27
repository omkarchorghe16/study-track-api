package com.studytrack.api.item;

import com.studytrack.api.item.ItemDtos.NextItemResponse;
import com.studytrack.api.item.ItemDtos.DuplicateCheckRequest;
import com.studytrack.api.item.ItemDtos.SavedPageResponse;
import com.studytrack.api.item.ItemDtos.DuplicateItemResponse;
import com.studytrack.api.item.ItemDtos.ItemPageResponse;
import com.studytrack.api.item.ItemDtos.ItemRequest;
import com.studytrack.api.item.ItemDtos.ItemResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.Set;

/** Study item routes; a subtopic's or topic's items are listed under it, everything else under {@code /items}. */
@RestController
@Validated
@RequestMapping("/api/v1")
@Tag(name = "Items", description = "Questions, notes, examples and diagrams inside a subtopic")
public class ItemController {
    private final ItemService itemService;

    public ItemController(ItemService itemService) {
        this.itemService = itemService;
    }

    @GetMapping("/subtopics/{subtopicId}/items")
    @Operation(summary = "List a subtopic's items", description = "One page of the subtopic's own items by sort order, or with includeSubtopics=true also the items of all its subtopics (ordered by subtopic, then item), with the current user's status.")
    @ApiResponse(responseCode = "404", description = "No such subtopic for the current user")
    public ItemPageResponse listSubtopicItems(
            @PathVariable Long subtopicId,
            @Parameter(description = "Also list the items of all subtopics (default false)") @RequestParam(defaultValue = "false") boolean includeSubtopics,
            @Parameter(description = "Only items with this difficulty") @RequestParam(required = false) Difficulty difficulty,
            @Parameter(description = "Only items with this tag (case-insensitive)") @RequestParam(required = false) String tag,
            @Parameter(description = "Only items with this study status") @RequestParam(required = false) ItemStatus status,
            @Parameter(description = "true for only multiple choice questions, false for only the others") @RequestParam(required = false) Boolean multipleChoice,
            @Parameter(description = "Only items with every one of these words in the question or its subtopics' names, in any order") @RequestParam(required = false) @Size(max = 200) String search,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return itemService.listSubtopicItems(subtopicId, includeSubtopics, difficulty, tag, status, multipleChoice, search, page, size);
    }

    @GetMapping("/topics/{topicId}/items")
    @Operation(summary = "List a topic's items", description = "One page of the items of all the topic's subtopics, ordered by subtopic and then item, with the current user's status. Each item carries its subtopicId.")
    @ApiResponse(responseCode = "404", description = "No such topic for the current user")
    public ItemPageResponse listTopicItems(
            @PathVariable Long topicId,
            @Parameter(description = "Only items with this difficulty") @RequestParam(required = false) Difficulty difficulty,
            @Parameter(description = "Only items with this tag (case-insensitive)") @RequestParam(required = false) String tag,
            @Parameter(description = "Only items with this study status") @RequestParam(required = false) ItemStatus status,
            @Parameter(description = "true for only multiple choice questions, false for only the others") @RequestParam(required = false) Boolean multipleChoice,
            @Parameter(description = "Only items with every one of these words in the question or its subtopics' names, in any order") @RequestParam(required = false) @Size(max = 200) String search,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return itemService.listTopicItems(topicId, difficulty, tag, status, multipleChoice, search, page, size);
    }

    @GetMapping("/topics/{topicId}/items/subtopic-ids")
    @Operation(summary = "Find the subtopics with matching items", description = "Ids of the topic's subtopics that hold an item the topic's item list finds with the same search and filters.")
    @ApiResponse(responseCode = "404", description = "No such topic for the current user")
    public Set<Long> findMatchingSubtopicIds(
            @PathVariable Long topicId,
            @RequestParam @NotBlank @Size(max = 200) String search,
            @RequestParam(required = false) Difficulty difficulty,
            @RequestParam(required = false) ItemStatus status,
            @RequestParam(required = false) Boolean multipleChoice) {
        return itemService.findMatchingSubtopicIds(topicId, search, difficulty, status, multipleChoice);
    }

    @GetMapping("/topics/{topicId}/items/next")
    @Operation(summary = "The next question to study", description = "The first one in list order that was not answered and is not done.")
    public NextItemResponse findNextItem(@PathVariable Long topicId, @RequestParam(required = false) Long subtopicId,
                                         @RequestParam(required = false) Boolean multipleChoice) {
        return itemService.findNextItem(topicId, subtopicId, multipleChoice);
    }

    @GetMapping("/items/notes")
    @Operation(summary = "List notes", description = "One page of the current user's items that have notes, by topic and subtopic.")
    public SavedPageResponse listNotedItems(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return itemService.listNotedItems(page, size);
    }

    @GetMapping("/items/saved")
    @Operation(summary = "List saved questions", description = "One page of the current user's bookmarked questions and those with notes, most recently changed first.")
    public SavedPageResponse listSavedItems(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
                                            @RequestParam(required = false) Difficulty difficulty,
                                            @RequestParam(required = false) QuestionKind kind) {
        return itemService.listSavedItems(difficulty, kind, page, size);
    }

    @GetMapping("/items/{itemId}")
    @Operation(summary = "Get an item", description = "Includes the ids of the previous and next item in the same subtopic and the current user's progress.")
    public ItemResponse getItem(@PathVariable Long itemId) {
        return itemService.getItem(itemId);
    }

    @PostMapping("/items")
    @Operation(summary = "Create an item")
    @ApiResponse(responseCode = "201", description = "Created")
    public ResponseEntity<ItemResponse> createItem(@Valid @RequestBody ItemRequest request) {
        ItemResponse created = itemService.createItem(request);
        return ResponseEntity.created(URI.create("/api/v1/items/" + created.id())).body(created);
    }

    @PostMapping("/items/duplicate-check")
    @Operation(summary = "Find items with the same question",
            description = "Items of the subtopic's topic whose question (or title, when there is no question) matches the one "
                    + "being written, ignoring case, spacing and formatting. Nothing is saved.")
    public List<DuplicateItemResponse> findDuplicateItems(@Valid @RequestBody DuplicateCheckRequest request) {
        return itemService.findDuplicateItems(request);
    }

    @PutMapping("/items/{itemId}")
    @Operation(summary = "Replace an item", description = "A different subtopicId moves the item to that subtopic.")
    public ItemResponse replaceItem(@PathVariable Long itemId, @Valid @RequestBody ItemRequest request) {
        return itemService.replaceItem(itemId, request);
    }

    @DeleteMapping("/items/{itemId}")
    @Operation(summary = "Delete an item")
    @ApiResponse(responseCode = "204", description = "Deleted")
    public ResponseEntity<Void> deleteItem(@PathVariable Long itemId) {
        itemService.deleteItem(itemId);
        return ResponseEntity.noContent().build();
    }
}
