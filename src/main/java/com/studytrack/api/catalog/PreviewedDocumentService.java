package com.studytrack.api.catalog;

import com.studytrack.api.catalog.DocumentPreviewDtos.Duplicate;
import com.studytrack.api.catalog.DocumentPreviewDtos.DuplicateReport;
import com.studytrack.api.catalog.DocumentPreviewDtos.FileCheck;
import com.studytrack.api.catalog.DocumentPreviewDtos.PreviewedFile;
import com.studytrack.api.user.CurrentUser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Remembers which question files were read, to point out the same file or the same questions. Admin only. */
@Service
public class PreviewedDocumentService {
    private static final int LONGEST_QUESTION = 4000;

    private final JdbcTemplate jdbcTemplate;
    private final CurrentUser currentUser;

    public PreviewedDocumentService(JdbcTemplate jdbcTemplate, CurrentUser currentUser) {
        this.jdbcTemplate = jdbcTemplate;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public FileCheck check(MultipartFile file) {
        currentUser.requireAdmin();
        String hash = hash(file);
        return jdbcTemplate.query("""
                        SELECT file_name, previewed_at FROM study_track.previewed_documents
                        WHERE user_id = ? AND content_hash = ?""",
                (row, number) -> new FileCheck(hash, row.getString(1), row.getTimestamp(2).toLocalDateTime()),
                currentUser.getUserId(), hash).stream().findFirst().orElseGet(() -> new FileCheck(hash, null, null));
    }

    /** Says which questions are known already; with {@code keep}, then stores the file's entry. */
    @Transactional
    public DuplicateReport record(PreviewedFile file, boolean keep) {
        currentUser.requireAdmin();
        long userId = currentUser.getUserId();
        List<String> questions = toTexts(file.questions());
        List<String> clearer = file.clearer() == null ? questions : toTexts(file.clearer());
        if (clearer.size() != questions.size()) {
            throw new IllegalArgumentException("Send one clearer wording for each question");
        }
        List<Duplicate> duplicates = findDuplicates(userId, file.hash(), questions, clearer);
        if (!keep) {
            return new DuplicateReport(duplicates);
        }
        jdbcTemplate.update("DELETE FROM study_track.previewed_documents WHERE user_id = ? AND content_hash = ?",
                userId, file.hash());
        jdbcTemplate.update("""
                        INSERT INTO study_track.previewed_documents (user_id, file_name, content_hash, previewed_at)
                        VALUES (?, ?, ?, ?)""",
                userId, file.fileName(), file.hash(), new Timestamp(System.currentTimeMillis()));
        Long id = jdbcTemplate.queryForObject(
                "SELECT id FROM study_track.previewed_documents WHERE user_id = ? AND content_hash = ?",
                Long.class, userId, file.hash());
        jdbcTemplate.batchUpdate("INSERT INTO study_track.previewed_questions (document_id, question) VALUES (?, ?)",
                questions.stream().filter(each -> !each.isBlank()).map(each -> new Object[]{id, each}).toList());
        return new DuplicateReport(duplicates);
    }

    private static List<String> toTexts(List<String> html) {
        return html.stream()
                .map(HtmlText::of)
                .map(each -> each.length() > LONGEST_QUESTION ? each.substring(0, LONGEST_QUESTION) : each)
                .toList();
    }

    /** Looks for both wordings: the catalog holds the clearer one of questions saved from a document. */
    private List<Duplicate> findDuplicates(long userId, String hash, List<String> questions, List<String> clearer) {
        QuestionDuplicates catalog = new QuestionDuplicates(
                jdbcTemplate.queryForList("SELECT question FROM study_track.catalog_questions", String.class));
        // The same file read again is told apart by its hash, so it is left out here.
        Map<String, List<String>> byFile = new LinkedHashMap<>();
        jdbcTemplate.query("""
                        SELECT d.file_name, q.question FROM study_track.previewed_questions q
                        JOIN study_track.previewed_documents d ON d.id = q.document_id
                        WHERE d.user_id = ? AND d.content_hash <> ? ORDER BY d.previewed_at, q.id""",
                row -> {
                    byFile.computeIfAbsent(row.getString(1), name -> new ArrayList<>()).add(row.getString(2));
                }, userId, hash);
        Map<String, QuestionDuplicates> files = new LinkedHashMap<>();
        byFile.forEach((name, own) -> files.put(name, new QuestionDuplicates(own)));
        QuestionDuplicates thisFile = new QuestionDuplicates(List.of());
        List<Duplicate> found = new ArrayList<>();
        for (int index = 0; index < questions.size(); index++) {
            String question = questions.get(index);
            if (question.isBlank()) {
                continue;
            }
            String clear = clearer.get(index);
            boolean repeated = thisFile.repeats(question) || thisFile.repeats(clear);
            thisFile.addIfNew(question);
            thisFile.addIfNew(clear);
            if (repeated) {
                found.add(new Duplicate(index, "earlier in this file", true));
            } else if (catalog.repeats(question) || catalog.repeats(clear)) {
                found.add(new Duplicate(index, "the catalog", true));
            } else {
                int at = index;
                files.entrySet().stream().filter(each -> each.getValue().repeats(question)).findFirst()
                        .ifPresent(each -> found.add(new Duplicate(at, each.getKey(), false)));
            }
        }
        return found;
    }

    private static String hash(MultipartFile file) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(file.getBytes()));
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read the uploaded file", exception);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
