package com.studytrack.api.document;

import com.studytrack.api.catalog.CatalogTopicIndexService.RoleTopic;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Picks the one role and topic a document belongs to. The file name counts most, then how much of a topic's subtopics
 * the text talks about; how often the text says a role's own words (such as Java) settles which role. No AI.
 */
final class DocumentGrouper {
    private static final int NAMED_IN_FILE_NAME = 100;
    private static final int NAMED_IN_TEXT = 3;
    private static final int MOST_FOR_A_ROLE_WORD = 20;
    private static final int ENOUGH = 3;
    private static final int ONE_OF_MY_ROLES = 30;
    private static final int SHORTEST_PHRASE = 4;
    private static final Set<String> GENERAL = Set.of("introduction", "basics", "overview", "summary", "examples",
            "example", "best practices", "fundamentals", "advanced", "concepts", "interview questions", "types",
            "tools", "testing", "design", "data", "performance", "security");
    private static final Set<String> GENERAL_ROLE_WORDS = Set.of("developer", "engineer", "analyst", "designer",
            "administrator", "specialist", "manager", "architect", "and", "of",
            // Everyday words: "it" or "support" in a text does not name a role.
            "it", "support", "project", "business", "system", "systems", "software", "data", "web", "application",
            "test", "service", "services", "product", "solution", "solutions", "technical", "stack", "full", "end");
    private static final Pattern NOT_A_WORD = Pattern.compile("[^\\p{L}\\p{N}+#]+");
    private static final Pattern PHRASE_END = Pattern.compile("[:,()/&;]| and | vs ");

    private final List<Candidate> candidates;
    private final Set<String> myRoles;

    private record Candidate(String role, String topic, List<String> names, List<String> phrases,
                             List<String> roleWords) {
    }

    DocumentGrouper(List<RoleTopic> catalog, Set<String> myRoles) {
        this.myRoles = myRoles;
        candidates = catalog.stream()
                .map(each -> new Candidate(each.role(), each.topic(),
                        // "Design Patterns and Principles" is also named by "Design Patterns", but a single word such as
                        // "Control" out of "Execution and Control" says too little.
                        Stream.concat(Stream.of(pad(each.topic())),
                                        phrases(Stream.of(each.topic())).filter(phrase -> phrase.strip().contains(" ")))
                                .distinct()
                                .toList(),
                        phrases(each.subtopics().stream()).toList(),
                        Arrays.stream(pad(each.role()).strip().split(" "))
                                .filter(word -> !GENERAL_ROLE_WORDS.contains(word))
                                .toList()))
                .sorted((a, b) -> a.role().equals(b.role()) ? a.topic().compareTo(b.topic())
                        : a.role().length() != b.role().length() ? a.role().length() - b.role().length()
                        : a.role().compareTo(b.role()))
                .toList();
    }

    private static Stream<String> phrases(Stream<String> names) {
        return names.flatMap(name -> Arrays.stream(PHRASE_END.split(name.toLowerCase(Locale.ROOT))))
                .map(DocumentGrouper::pad)
                .filter(phrase -> phrase.strip().length() >= SHORTEST_PHRASE && !GENERAL.contains(phrase.strip()))
                .distinct();
    }

    record Group(String role, String topic) {
    }

    /** Empty when nothing in the catalog fits well enough. */
    Optional<Group> group(String fileName, String text) {
        String title = pad(fileName.replaceFirst("\\.[^.]+$", ""));
        String joinedTitle = title.replace(" ", "");
        String body = pad(text);
        Candidate best = null;
        int bestScore = 0;
        for (Candidate candidate : candidates) {
            int score = score(candidate, title, joinedTitle, body);
            if (score < ENOUGH) {
                continue;
            }
            for (String word : candidate.roleWords()) {
                score += title.contains(" " + word + " ") || joinedTitle.contains(word)
                        ? MOST_FOR_A_ROLE_WORD
                        : Math.min(count(body, " " + word + " "), MOST_FOR_A_ROLE_WORD);
            }
            // A role the person is preparing for wins over one that fits about as well.
            if (myRoles.contains(candidate.role())) {
                score += ONE_OF_MY_ROLES;
            }
            if (score > bestScore) {
                best = candidate;
                bestScore = score;
            }
        }
        return Optional.ofNullable(best).map(found -> new Group(found.role(), found.topic()));
    }

    private static int score(Candidate candidate, String title, String joinedTitle, String body) {
        // "CoreJava.docx" names Core Java; a short name such as Git has to stand as a word of its own.
        boolean named = candidate.names().stream().anyMatch(name -> {
            String joined = name.replace(" ", "");
            return title.contains(name) || joined.length() >= SHORTEST_PHRASE && joinedTitle.contains(joined);
        });
        int score = named ? NAMED_IN_FILE_NAME : 0;
        if (candidate.names().stream().anyMatch(body::contains)) {
            score += NAMED_IN_TEXT;
        }
        for (String phrase : candidate.phrases()) {
            if (body.contains(phrase)) {
                score++;
            }
        }
        return score;
    }

    private static int count(String text, String word) {
        int found = 0;
        for (int at = text.indexOf(word); at >= 0; at = text.indexOf(word, at + word.length() - 1)) {
            found++;
        }
        return found;
    }

    /** Lower-case words with a space at both ends, so that only whole words match. */
    private static String pad(String text) {
        return " " + NOT_A_WORD.matcher(text.toLowerCase(Locale.ROOT)).replaceAll(" ").strip() + " ";
    }
}
