package com.studytrack.api.lesson;

import com.studytrack.api.catalog.CatalogContentService;
import com.studytrack.api.catalog.CatalogContentService.SubtopicNames;
import com.studytrack.api.lesson.LessonDtos.CatalogLessonResponse;
import com.studytrack.api.lesson.LessonDtos.SaveLessonRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

/** Lessons of catalog topics that were written outside the app. Admin only; never calls the AI. */
@Service
public class CatalogLessonService {
    private final SharedLessonRepository sharedLessonRepository;
    private final CatalogContentService catalogContentService;

    public CatalogLessonService(SharedLessonRepository sharedLessonRepository,
                                CatalogContentService catalogContentService) {
        this.sharedLessonRepository = sharedLessonRepository;
        this.catalogContentService = catalogContentService;
    }

    /** The topic itself, then each of its subtopics, with whether its lesson is saved. */
    @Transactional(readOnly = true)
    public List<CatalogLessonResponse> listLessons(Long catalogTopicId) {
        List<CatalogLessonResponse> lessons = new ArrayList<>();
        // Asked first: it refuses a user who is not an admin.
        List<SubtopicNames> subtopics = catalogContentService.listSubtopicNames(catalogTopicId);
        lessons.add(toResponse(catalogTopicId, null, List.of()));
        subtopics.forEach(each -> lessons.add(toResponse(catalogTopicId, each.subtopicId(), each.names())));
        return lessons;
    }

    /** Saves the lesson for everyone, in place of the one that is there. */
    @Transactional
    public CatalogLessonResponse replaceLesson(Long catalogTopicId, Long subtopicId, SaveLessonRequest request) {
        List<SubtopicNames> subtopics = catalogContentService.listSubtopicNames(catalogTopicId);
        List<String> names = subtopicId == null ? List.of() : subtopics.stream()
                .filter(each -> each.subtopicId().equals(subtopicId)).findFirst().map(SubtopicNames::names)
                .orElseThrow(() -> new NoSuchElementException("Subtopic " + subtopicId + " not found in this topic"));
        String content;
        try {
            content = LessonGenerator.toStored(request.content());
        } catch (LessonGenerator.InvalidLessonException exception) {
            throw new IllegalArgumentException("The lesson cannot be used: " + exception.getMessage(), exception);
        }
        String key = LessonKeys.of(catalogTopicId, null, names);
        SharedLessonEntity lesson = sharedLessonRepository.findByLessonKey(key).orElseGet(() -> new SharedLessonEntity(key));
        lesson.write(content, request.provider(), request.model().strip());
        sharedLessonRepository.save(lesson);
        return toResponse(catalogTopicId, subtopicId, names);
    }

    private CatalogLessonResponse toResponse(Long catalogTopicId, Long subtopicId, List<String> names) {
        String path = subtopicId == null ? null : String.join(" › ", names);
        return sharedLessonRepository.findByLessonKey(LessonKeys.of(catalogTopicId, null, names))
                .map(lesson -> new CatalogLessonResponse(subtopicId, path, true, lesson.getLlmModel(), lesson.getUpdatedAt()))
                .orElseGet(() -> new CatalogLessonResponse(subtopicId, path, false, null, null));
    }
}
