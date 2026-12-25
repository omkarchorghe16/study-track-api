package com.studytrack.api.document;

import com.studytrack.api.catalog.CatalogTopicIndexService;
import com.studytrack.api.catalog.CatalogTopicIndexService.IndexedTopic;
import com.studytrack.api.content.HtmlSanitizer;
import com.studytrack.api.document.DocumentDtos.DocumentFile;
import com.studytrack.api.document.DocumentDtos.DocumentResponse;
import com.studytrack.api.document.DocumentDtos.DocumentTopic;
import com.studytrack.api.document.DocumentDtos.DocumentView;
import com.studytrack.api.document.DocumentTopicMatcher.KnownTopic;
import com.studytrack.api.importer.DocumentParser;
import com.studytrack.api.importer.DocumentParser.DocumentBlock;
import com.studytrack.api.importer.ImportFileType;
import com.studytrack.api.media.ImageType;
import com.studytrack.api.topic.TopicDtos.TopicResponse;
import com.studytrack.api.topic.TopicService;
import com.studytrack.api.user.CurrentUser;
import org.jsoup.Jsoup;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Keeps a user's files in the database and says which topics each is about. A file is stored once per user, gzipped
 * only when that saves at least a tenth: Word and PDF files are compressed already.
 */
@Service
public class DocumentService {
    private static final int MAX_NAME_LENGTH = 255;
    private static final int LONGEST_HEADING_LINE = 80;
    private static final int MAX_HEADING_LINES = 300;
    private static final Pattern PICTURE = Pattern.compile("\\[\\[IMG:(\\d{1,9})]]");

    private final DocumentRepository documentRepository;
    private final DocumentContentRepository contentRepository;
    private final DocumentParser documentParser;
    private final HtmlSanitizer htmlSanitizer;
    private final CatalogTopicIndexService catalogTopicIndexService;
    private final TopicService topicService;
    private final CurrentUser currentUser;

    public DocumentService(DocumentRepository documentRepository, DocumentContentRepository contentRepository,
                           DocumentParser documentParser, HtmlSanitizer htmlSanitizer,
                           CatalogTopicIndexService catalogTopicIndexService, TopicService topicService,
                           CurrentUser currentUser) {
        this.documentRepository = documentRepository;
        this.contentRepository = contentRepository;
        this.documentParser = documentParser;
        this.htmlSanitizer = htmlSanitizer;
        this.catalogTopicIndexService = catalogTopicIndexService;
        this.topicService = topicService;
        this.currentUser = currentUser;
    }

    @Transactional
    public DocumentResponse upload(MultipartFile file) {
        byte[] content = readBytes(file);
        String name = cleanName(file.getOriginalFilename());
        ImportFileType type = ImportFileType.detectFileType(name, content)
                .filter(detected -> detected != ImportFileType.CSV)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                        "Only .docx, .pdf, .md and .txt files can be kept"));
        long userId = currentUser.getUserId();
        String hash = hash(content);
        if (documentRepository.existsByUserIdAndContentHash(userId, hash)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This file is already in your documents");
        }
        List<IndexedTopic> catalog = catalogTopicIndexService.listTopics();
        List<String> topics = DocumentTopicMatcher.findTopics(name, readHeadings(type, content), knownTopics(catalog));
        byte[] zipped = zip(content);
        boolean compressed = zipped.length < content.length * 9L / 10;
        byte[] stored = compressed ? zipped : content;
        DocumentEntity saved = documentRepository.save(new DocumentEntity(userId, name, type.name(), content.length,
                stored.length, hash, compressed, topics));
        contentRepository.save(new DocumentContentEntity(saved.getId(), stored));
        return toResponse(saved, rolesByTopic(catalog));
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> listDocuments() {
        Map<String, List<String>> roles = rolesByTopic(catalogTopicIndexService.listTopics());
        return documentRepository.findByUserIdOrderByUploadedAtDescIdDesc(currentUser.getUserId()).stream()
                .map(document -> toResponse(document, roles))
                .toList();
    }

    @Transactional(readOnly = true)
    public DocumentView viewDocument(Long id) {
        DocumentEntity document = findOwned(id);
        ImportFileType type = ImportFileType.valueOf(document.getFileType());
        byte[] content = readContent(document);
        String html = type == ImportFileType.DOCX ? toHtml(content) : null;
        String text = type == ImportFileType.MD || type == ImportFileType.TXT
                ? new String(content, StandardCharsets.UTF_8) : null;
        return new DocumentView(id, document.getFileName(), document.getFileType(), html, text);
    }

    @Transactional(readOnly = true)
    public DocumentFile readFile(Long id) {
        DocumentEntity document = findOwned(id);
        String contentType = switch (ImportFileType.valueOf(document.getFileType())) {
            case DOCX -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case PDF -> "application/pdf";
            default -> "text/plain;charset=UTF-8";
        };
        return new DocumentFile(document.getFileName(), contentType, readContent(document));
    }

    @Transactional
    public void deleteDocument(Long id) {
        DocumentEntity document = findOwned(id);
        contentRepository.deleteById(id);
        documentRepository.delete(document);
    }

    private DocumentEntity findOwned(Long id) {
        return documentRepository.findByIdAndUserId(id, currentUser.getUserId())
                .orElseThrow(() -> new NoSuchElementException("Document " + id + " not found"));
    }

    private byte[] readContent(DocumentEntity document) {
        byte[] stored = contentRepository.findById(document.getId()).orElseThrow().getContent();
        if (!document.isCompressed()) {
            return stored;
        }
        try (GZIPInputStream input = new GZIPInputStream(new ByteArrayInputStream(stored))) {
            return input.readAllBytes();
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not unpack document " + document.getId(), exception);
        }
    }

    /** The catalog's topics and, with no subtopics, any other topic the user has. */
    private List<KnownTopic> knownTopics(List<IndexedTopic> catalog) {
        Map<String, KnownTopic> known = new LinkedHashMap<>();
        catalog.forEach(topic -> known.put(topic.name().toLowerCase(Locale.ROOT),
                new KnownTopic(topic.name(), topic.subtopics())));
        for (TopicResponse topic : topicService.listTopics()) {
            known.putIfAbsent(topic.name().toLowerCase(Locale.ROOT), new KnownTopic(topic.name(), Set.of()));
        }
        return List.copyOf(known.values());
    }

    /** Heading styles when the file has them; otherwise its short lines. A file that cannot be read has none. */
    private List<String> readHeadings(ImportFileType type, byte[] content) {
        List<DocumentBlock> blocks;
        try {
            blocks = documentParser.parseDocument(type, content, (bytes, altText) -> Optional.empty()).blocks();
        } catch (DocumentParser.DocumentParseException exception) {
            throw new IllegalArgumentException(exception.getMessage(), exception);
        }
        List<String> headings = blocks.stream().filter(block -> block.headingLevel() > 0)
                .map(DocumentBlock::headingText).limit(MAX_HEADING_LINES).toList();
        if (!headings.isEmpty()) {
            return headings;
        }
        return blocks.stream()
                .map(block -> type == ImportFileType.DOCX ? Jsoup.parseBodyFragment(block.content()).text() : block.content())
                .flatMap(text -> Arrays.stream(text.split("\n")))
                .map(String::strip)
                .filter(line -> !line.isEmpty() && line.length() <= LONGEST_HEADING_LINE)
                .limit(MAX_HEADING_LINES)
                .toList();
    }

    /** The Word file as safe HTML; its pictures travel inside as data URIs. */
    private String toHtml(byte[] content) {
        List<String> pictures = new ArrayList<>();
        String joined = documentParser.parseDocument(ImportFileType.DOCX, content, (bytes, altText) ->
                        ImageType.detectImageType(bytes).map(type -> {
                            pictures.add("<img src=\"data:" + type.contentType() + ";base64,"
                                    + Base64.getEncoder().encodeToString(bytes) + "\" alt=\"\">");
                            return (long) pictures.size() - 1;
                        })).blocks().stream()
                .map(DocumentBlock::content)
                .collect(Collectors.joining());
        String clean = htmlSanitizer.sanitizeHtml(joined);
        if (clean == null) {
            return null;
        }
        Matcher picture = PICTURE.matcher(clean);
        StringBuilder html = new StringBuilder();
        while (picture.find()) {
            int index = Integer.parseInt(picture.group(1));
            picture.appendReplacement(html, Matcher.quoteReplacement(index < pictures.size() ? pictures.get(index) : ""));
        }
        return picture.appendTail(html).toString();
    }

    private static Map<String, List<String>> rolesByTopic(List<IndexedTopic> catalog) {
        return catalog.stream().collect(Collectors.toMap(topic -> topic.name().toLowerCase(Locale.ROOT),
                topic -> List.copyOf(topic.roles())));
    }

    private static DocumentResponse toResponse(DocumentEntity document, Map<String, List<String>> roles) {
        List<DocumentTopic> topics = document.getTopics().stream()
                .map(name -> new DocumentTopic(name, roles.getOrDefault(name.toLowerCase(Locale.ROOT), List.of())))
                .toList();
        return new DocumentResponse(document.getId(), document.getFileName(), document.getFileType(),
                document.getSizeBytes(), document.getStoredBytes(), document.getUploadedAt(), topics);
    }

    private static String cleanName(String original) {
        String name = original == null ? "document" : original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("\\p{Cntrl}", "").strip();
        return name.length() <= MAX_NAME_LENGTH ? name : name.substring(name.length() - MAX_NAME_LENGTH);
    }

    private static byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read the uploaded file", exception);
        }
    }

    private static byte[] zip(byte[] content) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (GZIPOutputStream output = new GZIPOutputStream(bytes)) {
            output.write(content);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not compress the file", exception);
        }
        return bytes.toByteArray();
    }

    private static String hash(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
