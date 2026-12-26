package com.studytrack.api.document;

import com.studytrack.api.catalog.CatalogTopicIndexService;
import com.studytrack.api.catalog.PreferredRoleService;
import com.studytrack.api.catalog.CatalogTopicIndexService.IndexedTopic;
import com.studytrack.api.document.DocumentDtos.DocumentFile;
import com.studytrack.api.document.DocumentDtos.DocumentResponse;
import com.studytrack.api.document.DocumentDtos.DocumentTopic;
import com.studytrack.api.document.DocumentDtos.DocumentView;
import com.studytrack.api.document.DocumentTopicMatcher.KnownTopic;
import com.studytrack.api.importer.DocumentParser;
import com.studytrack.api.importer.DocumentParser.DocumentBlock;
import com.studytrack.api.importer.ImportFileType;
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
import java.util.Arrays;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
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

    private final DocumentRepository documentRepository;
    private final DocumentContentRepository contentRepository;
    private final DocumentParser documentParser;
    private final CatalogTopicIndexService catalogTopicIndexService;
    private final TopicService topicService;
    private final CurrentUser currentUser;
    private final PreferredRoleService preferredRoleService;
    private final OldWordConverter oldWordConverter;

    public DocumentService(DocumentRepository documentRepository, DocumentContentRepository contentRepository,
                           DocumentParser documentParser,
                           CatalogTopicIndexService catalogTopicIndexService, TopicService topicService,
                           CurrentUser currentUser,
                           PreferredRoleService preferredRoleService, OldWordConverter oldWordConverter) {
        this.oldWordConverter = oldWordConverter;
        this.preferredRoleService = preferredRoleService;
        this.documentRepository = documentRepository;
        this.contentRepository = contentRepository;
        this.documentParser = documentParser;
        this.catalogTopicIndexService = catalogTopicIndexService;
        this.topicService = topicService;
        this.currentUser = currentUser;
    }

    @Transactional
    public DocumentResponse upload(MultipartFile file) {
        byte[] original = readBytes(file);
        String originalName = cleanName(file.getOriginalFilename());
        long userId = currentUser.getUserId();
        // Of the file as uploaded: converting the same .doc twice gives different bytes.
        String hash = hash(original);
        if (documentRepository.existsByUserIdAndContentHash(userId, hash)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This file is already in your documents");
        }
        boolean oldWord = originalName.toLowerCase(Locale.ROOT).endsWith(".doc");
        // A .doc is kept as .docx. Some files named .doc are .docx already, and only need the name.
        String name = oldWord ? originalName + "x" : originalName;
        byte[] content = oldWord && isOldWordContent(original) ? oldWordConverter.toDocx(original) : original;
        ImportFileType type = ImportFileType.detectFileType(name, content)
                .filter(detected -> detected != ImportFileType.CSV)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                        "Only .doc, .docx, .pdf, .md and .txt files can be kept"));
        List<IndexedTopic> catalog = catalogTopicIndexService.listTopics();
        List<String> topics = DocumentTopicMatcher.findTopics(name, readHeadings(type, content), knownTopics(catalog));
        byte[] zipped = zip(content);
        boolean compressed = zipped.length < content.length * 9L / 10;
        byte[] stored = compressed ? zipped : content;
        DocumentEntity saved = documentRepository.save(new DocumentEntity(userId, name, type.name(), content.length,
                stored.length, hash, compressed, topics));
        contentRepository.save(new DocumentContentEntity(saved.getId(), stored));
        return toResponse(saved, rolesByTopic(catalog), preferredRoleService.listPreferredRoleNames());
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> listDocuments() {
        Map<String, List<String>> roles = rolesByTopic(catalogTopicIndexService.listTopics());
        Set<String> myRoles = preferredRoleService.listPreferredRoleNames();
        return documentRepository.findByUserIdOrderByUploadedAtDescIdDesc(currentUser.getUserId()).stream()
                .map(document -> toResponse(document, roles, myRoles))
                .toList();
    }

    /** Reads every document of the user and files each under the role and topic it fits best. */
    @Transactional
    public List<DocumentResponse> rearrange() {
        DocumentGrouper grouper = new DocumentGrouper(catalogTopicIndexService.listRoleTopics(),
                preferredRoleService.listPreferredRoleNames());
        documentRepository.findByUserIdOrderByUploadedAtDescIdDesc(currentUser.getUserId()).forEach(document -> {
            Optional<DocumentGrouper.Group> group = grouper.group(document.getFileName(), readText(document));
            document.arrange(group.map(DocumentGrouper.Group::role).orElse(null),
                    group.map(DocumentGrouper.Group::topic).orElse(null));
        });
        return listDocuments();
    }

    @Transactional(readOnly = true)
    public DocumentView viewDocument(Long id) {
        DocumentEntity document = findOwned(id);
        ImportFileType type = ImportFileType.valueOf(document.getFileType());
        String text = type == ImportFileType.MD || type == ImportFileType.TXT
                ? new String(readContent(document), StandardCharsets.UTF_8) : null;
        return new DocumentView(id, document.getFileName(), document.getFileType(), text);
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

    /** Word 97-2003's container, or RTF, which some programs save under .doc. */
    private static boolean isOldWordContent(byte[] content) {
        return startsWith(content, new byte[]{(byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0})
                || startsWith(content, "{\\rtf".getBytes(StandardCharsets.US_ASCII));
    }

    private static boolean startsWith(byte[] content, byte[] start) {
        return content.length >= start.length && Arrays.equals(content, 0, start.length, start, 0, start.length);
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

    /** All the words of the file; none when it cannot be read, which leaves its name to go by. */
    private String readText(DocumentEntity document) {
        ImportFileType type = ImportFileType.valueOf(document.getFileType());
        try {
            return documentParser.parseDocument(type, readContent(document), (bytes, altText) -> Optional.empty())
                    .blocks().stream()
                    .map(block -> type == ImportFileType.DOCX ? Jsoup.parseBodyFragment(block.content()).text()
                            : block.content())
                    .collect(Collectors.joining("\n"));
        } catch (DocumentParser.DocumentParseException exception) {
            return "";
        }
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

    private static Map<String, List<String>> rolesByTopic(List<IndexedTopic> catalog) {
        return catalog.stream().collect(Collectors.toMap(topic -> topic.name().toLowerCase(Locale.ROOT),
                topic -> List.copyOf(topic.roles())));
    }

    private static DocumentResponse toResponse(DocumentEntity document, Map<String, List<String>> roles,
                                               Set<String> myRoles) {
        List<DocumentTopic> topics = document.getTopics().stream()
                .map(name -> new DocumentTopic(name, roles.getOrDefault(name.toLowerCase(Locale.ROOT), List.of())))
                .toList();
        return new DocumentResponse(document.getId(), document.getFileName(), document.getFileType(),
                document.getSizeBytes(), document.getStoredBytes(), document.getUploadedAt(), topics, document.isArranged(),
                document.getGroupRole(), document.getGroupTopic(),
                document.getGroupRole() != null && myRoles.contains(document.getGroupRole()));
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
