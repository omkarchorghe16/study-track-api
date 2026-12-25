package com.studytrack.api.catalog;

import jakarta.validation.constraints.NotNull;

import java.util.List;

/** What is saved of each role's topics and questions, and what is being written. */
public final class CatalogWritingDtos {

    private CatalogWritingDtos() {
    }

    /**
     * Without a topic the whole role is written, its topics first when it has none; {@code topicsOnly} stops after the
     * topics.
     */
    public record StartRequest(@NotNull Long trackId, Long topicId, Boolean topicsOnly) {
    }

    /** {@code questions} counts all, waiting ones included; {@code writing} says the AI is being asked about it now. */
    public record SubtopicState(Long id, String name, long questions, boolean writing) {
    }

    public record TopicState(Long topicId, boolean running, List<SubtopicState> subtopics) {
    }

    /** {@code running} is the whole role's job; {@code message} says why the last job stopped early. */
    public record RoleState(Long trackId, String name, boolean running, String message, List<TopicState> topics) {
    }
}
