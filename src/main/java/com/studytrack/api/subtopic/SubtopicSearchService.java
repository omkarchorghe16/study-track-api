package com.studytrack.api.subtopic;

import com.studytrack.api.subtopic.SubtopicDtos.SubtopicMatchResponse;
import com.studytrack.api.subtopic.SubtopicRepository.NamedSubtopic;
import com.studytrack.api.user.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Finds the user's subtopics by name. Spaces and punctuation inside a name are ignored, so "multi-threading" finds
 * "Multithreading" and the other way round. Matching is done here: a person has at most a few thousand subtopics.
 */
@Service
public class SubtopicSearchService {
    /** Kept: letters, digits, and the signs that tell C, C++ and C# apart. */
    private static final Pattern IGNORED = Pattern.compile("[^\\p{L}\\p{N}+#]");
    private static final Pattern SPACES = Pattern.compile("\\s+");

    private final SubtopicRepository subtopicRepository;
    private final CurrentUser currentUser;

    public SubtopicSearchService(SubtopicRepository subtopicRepository, CurrentUser currentUser) {
        this.subtopicRepository = subtopicRepository;
        this.currentUser = currentUser;
    }

    /**
     * Subtopics where every word of {@code query} is in the topic name or the subtopic's path, and at least one is in
     * the path. Those whose own name holds all the words come first.
     */
    @Transactional(readOnly = true)
    public List<SubtopicMatchResponse> searchSubtopics(String query, int limit) {
        List<String> words = Arrays.stream(SPACES.split(query.strip())).map(SubtopicSearchService::squash)
                .filter(word -> !word.isEmpty()).toList();
        if (words.isEmpty()) {
            return List.of();
        }
        List<NamedSubtopic> all = subtopicRepository.findNamedSubtopics(currentUser.getUserId());
        Map<Long, NamedSubtopic> byId = all.stream()
                .collect(Collectors.toMap(NamedSubtopic::getSubtopicId, Function.identity()));
        Comparator<SubtopicMatchResponse> order = Comparator
                .<SubtopicMatchResponse, Boolean>comparing(match -> !containsAll(squash(match.name()), words))
                .thenComparingInt(match -> match.path().length())
                .thenComparing(SubtopicMatchResponse::subtopicId);
        return all.stream()
                .map(subtopic -> new SubtopicMatchResponse(subtopic.getSubtopicId(), subtopic.getName(),
                        path(subtopic, byId), subtopic.getTopicId(), subtopic.getTopicName(), subtopic.getItemCount()))
                .filter(match -> {
                    String path = squash(match.path());
                    return words.stream().anyMatch(path::contains)
                            && containsAll(squash(match.topicName()) + ' ' + path, words);
                })
                .sorted(order)
                .limit(limit)
                .toList();
    }

    private static String path(NamedSubtopic subtopic, Map<Long, NamedSubtopic> byId) {
        StringBuilder path = new StringBuilder(subtopic.getName());
        NamedSubtopic parent = byId.get(subtopic.getParentId());
        // Bounded, so a broken parent loop cannot hang the request.
        for (int depth = 0; parent != null && depth < 20; depth++) {
            path.insert(0, parent.getName() + " › ");
            parent = byId.get(parent.getParentId());
        }
        return path.toString();
    }

    private static boolean containsAll(String text, List<String> words) {
        return words.stream().allMatch(text::contains);
    }

    private static String squash(String text) {
        return IGNORED.matcher(text.toLowerCase(Locale.ROOT)).replaceAll("");
    }
}
