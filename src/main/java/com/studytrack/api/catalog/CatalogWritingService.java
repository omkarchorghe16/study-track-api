package com.studytrack.api.catalog;

import com.studytrack.api.catalog.CatalogWritingDtos.RoleState;
import com.studytrack.api.catalog.CatalogWritingDtos.SubtopicState;
import com.studytrack.api.catalog.CatalogWritingDtos.TopicState;
import com.studytrack.api.config.JobMetrics;
import com.studytrack.api.user.CurrentUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Writes what a role is missing: its topics, then questions for each lowest-level subtopic that has none. Each start is
 * a job of its own, so several run side by side. What is saved stays saved; a job that stops is started again for the
 * rest. Jobs are kept in memory, so a restart ends them. Admin only.
 */
@Service
public class CatalogWritingService {
    private static final Logger log = LoggerFactory.getLogger(CatalogWritingService.class);
    private static final int MAX_FAILURES_IN_A_ROW = 2;

    private final CatalogTrackRepository catalogTrackRepository;
    private final CatalogTopicRepository catalogTopicRepository;
    private final CatalogSubtopicRepository catalogSubtopicRepository;
    private final CatalogQuestionRepository catalogQuestionRepository;
    private final CatalogDraftService catalogDraftService;
    private final CatalogRoleTopicWriter topicWriter;
    private final CurrentUser currentUser;
    private final TaskExecutor executor;
    private final JobMetrics jobMetrics;

    private final Map<Target, Job> jobs = new ConcurrentHashMap<>();
    private final Set<Long> writing = ConcurrentHashMap.newKeySet();
    private final Map<Long, String> messages = new ConcurrentHashMap<>();

    public CatalogWritingService(CatalogTrackRepository catalogTrackRepository,
                                 CatalogTopicRepository catalogTopicRepository,
                                 CatalogSubtopicRepository catalogSubtopicRepository,
                                 CatalogQuestionRepository catalogQuestionRepository,
                                 CatalogDraftService catalogDraftService, CatalogRoleTopicWriter topicWriter,
                                 CurrentUser currentUser, JobMetrics jobMetrics,
                                 @Qualifier(CatalogRoleConfiguration.WRITING_EXECUTOR) TaskExecutor executor) {
        this.catalogTrackRepository = catalogTrackRepository;
        this.catalogTopicRepository = catalogTopicRepository;
        this.catalogSubtopicRepository = catalogSubtopicRepository;
        this.catalogQuestionRepository = catalogQuestionRepository;
        this.catalogDraftService = catalogDraftService;
        this.topicWriter = topicWriter;
        this.currentUser = currentUser;
        this.executor = executor;
        this.jobMetrics = jobMetrics;
    }

    /** A null topic is the whole role. */
    private record Target(Long trackId, Long topicId) {
    }

    private static final class Job {
        private volatile boolean stopping;
    }

    public List<RoleState> listStates() {
        currentUser.requireAdmin();
        Map<Long, List<CatalogSubtopicEntity>> subtopics = catalogSubtopicRepository.findAll().stream()
                .collect(Collectors.groupingBy(CatalogSubtopicEntity::getCatalogTopicId));
        Map<Long, Long> questions = catalogQuestionRepository.countBySubtopic().stream()
                .collect(Collectors.toMap(count -> count.getSubtopicId(), count -> count.getQuestions()));
        return catalogTrackRepository.findAllByOrderBySortOrderAscNameAsc().stream()
                .map(track -> new RoleState(track.getId(), track.getName(), jobs.containsKey(new Target(track.getId(), null)),
                        messages.getOrDefault(track.getId(), track.getTopicsMessage()),
                        catalogTopicRepository.findByTrackIdOrderBySortOrderAscNameAsc(track.getId()).stream()
                                .map(topic -> new TopicState(topic.getId(),
                                        jobs.containsKey(new Target(track.getId(), topic.getId())),
                                        leaves(subtopics.getOrDefault(topic.getId(), List.of())).stream()
                                                .map(leaf -> new SubtopicState(leaf.getId(), leaf.getName(),
                                                        questions.getOrDefault(leaf.getId(), 0L),
                                                        writing.contains(leaf.getId())))
                                                .toList()))
                                .toList()))
                .toList();
    }

    public void start(Long trackId, Long topicId, boolean topicsOnly) {
        currentUser.requireAdmin();
        if (!catalogTrackRepository.existsById(trackId)) {
            throw new NoSuchElementException("Track " + trackId + " not found");
        }
        if (topicId != null && catalogTopicRepository.findById(topicId)
                .filter(topic -> topic.getTrackId().equals(trackId)).isEmpty()) {
            throw new NoSuchElementException("Catalog topic " + topicId + " not found in this role");
        }
        Target target = new Target(trackId, topicId);
        Job job = new Job();
        // The role's own job covers every topic, so a topic is not started beside it.
        if (jobs.containsKey(new Target(trackId, null)) || jobs.putIfAbsent(target, job) != null) {
            return;
        }
        messages.remove(trackId);
        executor.execute(() -> run(target, job, topicsOnly));
    }

    /** With a topic that has a job of its own only that one stops, else every job of the role. */
    public void stop(Long trackId, Long topicId) {
        currentUser.requireAdmin();
        boolean onlyTopic = topicId != null && jobs.containsKey(new Target(trackId, topicId));
        jobs.forEach((target, job) -> {
            if (target.trackId().equals(trackId) && (!onlyTopic || topicId.equals(target.topicId()))) {
                job.stopping = true;
            }
        });
    }

    private void run(Target target, Job job, boolean topicsOnly) {
        long startedAt = System.nanoTime();
        JobMetrics.Result result = JobMetrics.Result.FAILED;
        try {
            boolean completed = write(target, job, topicsOnly);
            if (job.stopping) {
                result = JobMetrics.Result.STOPPED;
            } else if (completed) {
                result = JobMetrics.Result.COMPLETED;
            }
        } catch (RuntimeException exception) {
            log.error("Writing for a role failed: trackId={}", target.trackId(), exception);
            messages.put(target.trackId(), "Stopped by an unexpected error");
        } finally {
            jobs.remove(target);
            jobMetrics.recordJob(JobMetrics.Job.ROLE_WRITING, result, startedAt);
        }
    }

    /** False when it gave up; the reason is in {@code messages}. */
    private boolean write(Target target, Job job, boolean topicsOnly) {
        // Topics only, for a role that is not waiting for its first ones: add what it is missing.
        if (!job.stopping && topicsOnly && target.topicId() == null
                && catalogTrackRepository.findById(target.trackId()).orElseThrow().getTopicsStatus() == null) {
            Optional<String> problem = topicWriter.addMissing(target.trackId());
            problem.ifPresent(why -> messages.put(target.trackId(), why));
            return problem.isEmpty();
        }
        if (!job.stopping && target.topicId() == null && !writeTopics(target.trackId())) {
            return false;
        }
        return topicsOnly || writeQuestions(target, job);
    }

    /** False when the role still has no topics to write questions for. */
    private boolean writeTopics(Long trackId) {
        if (catalogTrackRepository.findById(trackId).orElseThrow().getTopicsStatus() == null) {
            return true;
        }
        topicWriter.write(trackId);
        return catalogTrackRepository.findById(trackId).map(track -> track.getTopicsStatus() == null).orElse(false);
    }

    /** False when it gave up after failures. */
    private boolean writeQuestions(Target target, Job job) {
        List<Long> topicIds = target.topicId() != null ? List.of(target.topicId())
                : catalogTopicRepository.findByTrackIdOrderBySortOrderAscNameAsc(target.trackId()).stream()
                .map(CatalogTopicEntity::getId).toList();
        int failuresInARow = 0;
        for (Long topicId : topicIds) {
            for (CatalogSubtopicEntity leaf : leaves(catalogSubtopicRepository
                    .findByCatalogTopicIdOrderBySortOrderAscIdAsc(topicId))) {
                if (job.stopping) {
                    return true;
                }
                // Claimed, so that a role job and a topic job never ask about the same subtopic.
                if (!writing.add(leaf.getId())) {
                    continue;
                }
                try {
                    if (catalogQuestionRepository.findByCatalogSubtopicIdOrderBySortOrderAscIdAsc(leaf.getId())
                            .isEmpty()) {
                        catalogDraftService.generate(leaf.getId(), null);
                        failuresInARow = 0;
                    }
                } catch (ResponseStatusException exception) {
                    messages.put(target.trackId(), leaf.getName() + ": " + exception.getReason());
                    failuresInARow++;
                    // Switched off or out of calls: nothing else would work either.
                    if (exception.getStatusCode() == HttpStatus.CONFLICT
                            || exception.getStatusCode() == HttpStatus.TOO_MANY_REQUESTS
                            || failuresInARow >= MAX_FAILURES_IN_A_ROW) {
                        return false;
                    }
                } finally {
                    writing.remove(leaf.getId());
                }
            }
        }
        return true;
    }

    private static List<CatalogSubtopicEntity> leaves(List<CatalogSubtopicEntity> subtopics) {
        Set<Long> parents = new HashSet<>();
        subtopics.forEach(each -> parents.add(each.getParentId()));
        List<CatalogSubtopicEntity> leaves = new ArrayList<>(subtopics);
        leaves.removeIf(each -> parents.contains(each.getId()));
        leaves.sort((a, b) -> a.getSortOrder() != b.getSortOrder()
                ? Integer.compare(a.getSortOrder(), b.getSortOrder()) : a.getId().compareTo(b.getId()));
        return leaves;
    }
}
