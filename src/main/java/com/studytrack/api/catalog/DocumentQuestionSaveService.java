package com.studytrack.api.catalog;

import com.studytrack.api.catalog.DocumentPreviewDtos.ImportedQuestion;
import com.studytrack.api.catalog.DocumentPreviewDtos.SaveResult;
import com.studytrack.api.config.CacheConfig;
import com.studytrack.api.content.HtmlSanitizer;
import com.studytrack.api.item.Difficulty;
import com.studytrack.api.media.MediaService;
import com.studytrack.api.user.CurrentUser;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

/**
 * Saves the questions read from a document, to await approval, with their formatting; pictures become media files. A
 * question the catalog already has, or one repeated in the request, is left out. Admin only.
 */
@Service
public class DocumentQuestionSaveService {
    private static final int LONGEST_QUESTION = 4000;
    private static final int LONGEST_ANSWER = 20000;
    private static final String SOURCE = "imported";
    private static final String NO_SUBTOPIC = "General";

    private final CatalogTrackRepository catalogTrackRepository;
    private final CatalogTopicRepository catalogTopicRepository;
    private final CatalogSubtopicRepository catalogSubtopicRepository;
    private final CatalogQuestionRepository catalogQuestionRepository;
    private final HtmlSanitizer htmlSanitizer;
    private final MediaService mediaService;
    private final CurrentUser currentUser;
    private final JdbcTemplate jdbcTemplate;

    public DocumentQuestionSaveService(CatalogTrackRepository catalogTrackRepository,
                                       CatalogTopicRepository catalogTopicRepository,
                                       CatalogSubtopicRepository catalogSubtopicRepository,
                                       CatalogQuestionRepository catalogQuestionRepository, HtmlSanitizer htmlSanitizer,
                                       MediaService mediaService, CurrentUser currentUser, JdbcTemplate jdbcTemplate) {
        this.catalogTrackRepository = catalogTrackRepository;
        this.catalogTopicRepository = catalogTopicRepository;
        this.catalogSubtopicRepository = catalogSubtopicRepository;
        this.catalogQuestionRepository = catalogQuestionRepository;
        this.htmlSanitizer = htmlSanitizer;
        this.mediaService = mediaService;
        this.currentUser = currentUser;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    @CacheEvict(cacheNames = {CacheConfig.CATALOG_TRACKS, CacheConfig.CATALOG_SUBTOPICS}, allEntries = true)
    public SaveResult save(List<ImportedQuestion> questions) {
        currentUser.requireAdmin();
        QuestionDuplicates known = QuestionDuplicates.ofCatalog(jdbcTemplate);
        List<CatalogTrackEntity> tracks = catalogTrackRepository.findAllByOrderBySortOrderAscNameAsc();
        List<String> rejected = new ArrayList<>();
        int saved = 0;
        int duplicates = 0;
        for (ImportedQuestion each : questions) {
            String text = HtmlText.of(each.questionHtml());
            String original = HtmlText.of(each.originalQuestionHtml());
            Optional<CatalogTrackEntity> track = tracks.stream()
                    .filter(candidate -> candidate.getName().equalsIgnoreCase(each.role().strip())).findFirst();
            if (text.isBlank() || text.length() > LONGEST_QUESTION) {
                rejected.add((text.isBlank() ? "A question with no text" : "Too long: " + text.substring(0, 80) + "…"));
            } else if (track.isEmpty()) {
                rejected.add("No such role: " + each.role());
            } else if (!known.addIfNew(text, original.isBlank() ? text : original)) {
                duplicates++;
            } else {
                save(track.get().getId(), each, text, original.isBlank() ? null : original);
                saved++;
            }
        }
        return new SaveResult(saved, duplicates, rejected);
    }

    private void save(Long trackId, ImportedQuestion each, String text, String original) {
        Long subtopicId = findOrAddSubtopic(findOrAddTopic(trackId, each.topic().strip()), each.subtopic());
        String questionHtml = store(each.questionHtml());
        String answerHtml = store(each.answerHtml());
        String answer = HtmlText.of(answerHtml);
        int order = catalogQuestionRepository.findByCatalogSubtopicIdOrderBySortOrderAscIdAsc(subtopicId).size();
        CatalogQuestionEntity question = new CatalogQuestionEntity(subtopicId, text,
                answer.length() > LONGEST_ANSWER ? answer.substring(0, LONGEST_ANSWER) : answer, Difficulty.MEDIUM, order);
        question.describeDraft(QuestionType.THEORY, null, null, null, null, SOURCE);
        question.keepFormatting(questionHtml, answerHtml);
        question.keepSourceWording(original);
        catalogQuestionRepository.save(question);
    }

    private Long findOrAddTopic(Long trackId, String name) {
        List<CatalogTopicEntity> topics = catalogTopicRepository.findByTrackIdOrderBySortOrderAscNameAsc(trackId);
        return topics.stream().filter(each -> each.getName().equalsIgnoreCase(name)).findFirst()
                .map(CatalogTopicEntity::getId)
                .orElseGet(() -> {
                    int order = topics.stream().mapToInt(CatalogTopicEntity::getSortOrder).max().orElse(-1) + 1;
                    CatalogTopicEntity topic = new CatalogTopicEntity(trackId, name, order);
                    topic.setVisible(false);
                    return catalogTopicRepository.save(topic).getId();
                });
    }

    private Long findOrAddSubtopic(Long topicId, String wanted) {
        String name = wanted == null || wanted.isBlank() ? NO_SUBTOPIC : wanted.strip();
        List<CatalogSubtopicEntity> subtopics = catalogSubtopicRepository
                .findByCatalogTopicIdOrderBySortOrderAscIdAsc(topicId);
        return subtopics.stream().filter(each -> each.getName().equalsIgnoreCase(name)).findFirst()
                .map(CatalogSubtopicEntity::getId)
                .orElseGet(() -> {
                    int order = subtopics.stream().mapToInt(CatalogSubtopicEntity::getSortOrder).max().orElse(-1) + 1;
                    CatalogSubtopicEntity subtopic = new CatalogSubtopicEntity(topicId, null, name, order);
                    subtopic.awaitApproval();
                    return catalogSubtopicRepository.save(subtopic).getId();
                });
    }

    /** Puts each picture carried in the HTML into the media store and cleans the rest. */
    private String store(String html) {
        if (html == null || html.isBlank()) {
            return null;
        }
        Document document = Jsoup.parseBodyFragment(html);
        document.outputSettings().prettyPrint(false);
        for (Element image : document.select("img[src^=data:]")) {
            String source = image.attr("src");
            Optional<Long> id = decode(source.substring(source.indexOf(',') + 1))
                    .flatMap(bytes -> mediaService.storeImportedImage(currentUser.getUserId(), bytes, image.attr("alt")));
            if (id.isPresent()) {
                image.attr("src", MediaService.MEDIA_URL_PREFIX + id.get());
            } else {
                image.remove();
            }
        }
        return htmlSanitizer.sanitizeHtml(document.body().html());
    }

    private static Optional<byte[]> decode(String base64) {
        try {
            return Optional.of(Base64.getDecoder().decode(base64));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }
}
