package com.studytrack.api.catalog;

import com.studytrack.api.ai.AiFeature;
import com.studytrack.api.ai.AiGuard;
import com.studytrack.api.catalog.QuestionBankDtos.BankQuestion;
import com.studytrack.api.catalog.QuestionBankDtos.ExtractResponse;
import com.studytrack.api.importer.DocumentChunker;
import com.studytrack.api.importer.DocumentChunker.DocumentChunk;
import com.studytrack.api.importer.DocumentParser;
import com.studytrack.api.importer.ImportFileType;
import com.studytrack.api.llm.LlmClient;
import com.studytrack.api.llm.LlmDtos.LlmExtractionRequest;
import com.studytrack.api.llm.LlmException;
import com.studytrack.api.llm.LlmSettingsService;
import com.studytrack.api.llm.LlmSettingsService.ImportLlmSettings;
import com.studytrack.api.user.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

/** Reads questions out of an admin's document with AI, one part per call. Saves nothing. Admin only. */
@Service
public class QuestionExtractService {
    /** Small enough that the answer for one part fits the providers' output limits. */
    static final int TOKENS_PER_PART = 2000;
    private static final int MAX_PARTS = 20;

    private final CatalogTrackRepository catalogTrackRepository;
    private final CatalogTopicRepository catalogTopicRepository;
    private final CatalogSubtopicRepository catalogSubtopicRepository;
    private final DocumentParser documentParser;
    private final DocumentChunker documentChunker;
    private final LlmSettingsService llmSettingsService;
    private final CurrentUser currentUser;
    private final ObjectMapper objectMapper;
    private final AiGuard aiGuard;

    public QuestionExtractService(CatalogTrackRepository catalogTrackRepository,
                                  CatalogTopicRepository catalogTopicRepository,
                                  CatalogSubtopicRepository catalogSubtopicRepository, DocumentParser documentParser,
                                  DocumentChunker documentChunker, LlmSettingsService llmSettingsService,
                                  CurrentUser currentUser, ObjectMapper objectMapper, AiGuard aiGuard) {
        this.catalogTrackRepository = catalogTrackRepository;
        this.catalogTopicRepository = catalogTopicRepository;
        this.catalogSubtopicRepository = catalogSubtopicRepository;
        this.documentParser = documentParser;
        this.documentChunker = documentChunker;
        this.llmSettingsService = llmSettingsService;
        this.currentUser = currentUser;
        this.objectMapper = objectMapper;
        this.aiGuard = aiGuard;
    }

    private record Found(List<BankQuestion> questions) {
    }

    public ExtractResponse extract(Long catalogTopicId, MultipartFile file, int part) {
        currentUser.requireAdmin();
        CatalogTopicEntity topic = catalogTopicRepository.findById(catalogTopicId)
                .orElseThrow(() -> new NoSuchElementException("Catalog topic " + catalogTopicId + " not found"));
        String track = catalogTrackRepository.findById(topic.getTrackId()).orElseThrow().getName();
        List<DocumentChunk> parts = split(file);
        if (part < 0 || part >= parts.size()) {
            throw new IllegalArgumentException("The document has " + parts.size() + " parts");
        }
        ImportLlmSettings settings = llmSettingsService.findImportSettings(currentUser.getUserId());
        if (!settings.enabled()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "AI is switched off in Settings");
        }
        aiGuard.use(AiFeature.DRAFTS, null);
        List<CatalogSubtopicEntity> subtopics = catalogSubtopicRepository
                .findByCatalogTopicIdOrderBySortOrderAscIdAsc(catalogTopicId);
        Found found;
        try {
            LlmClient client = llmSettingsService.createClient(settings.connection());
            LlmExtractionRequest request = QuestionExtractPrompt.buildRequest(topic.getName(),
                    QuestionExtractPrompt.leafPaths(subtopics), parts.get(part).content());
            found = objectMapper.readValue(client.extract(request).text(), Found.class);
        } catch (LlmException exception) {
            throw new ResponseStatusException(exception.getReason() == LlmException.Reason.CONFIGURATION
                    ? HttpStatus.CONFLICT : HttpStatus.FAILED_DEPENDENCY, exception.getMessage(), exception);
        } catch (JacksonException exception) {
            throw new ResponseStatusException(HttpStatus.FAILED_DEPENDENCY, "The AI answer could not be read", exception);
        }
        List<BankQuestion> questions = found.questions() == null ? List.of() : found.questions().stream()
                .map(each -> new BankQuestion(track, topic.getName(), each.subtopic(), each.type(), each.difficulty(),
                        each.question(), each.options(), each.correctOption(), each.answer(), each.explanation(),
                        each.code()))
                .toList();
        return new ExtractResponse(questions, parts.size());
    }

    private List<DocumentChunk> split(MultipartFile file) {
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read the uploaded file", exception);
        }
        ImportFileType type = ImportFileType.detectFileType(file.getOriginalFilename(), content)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                        "Only .docx, .pdf, .md, .txt and .csv files can be read"));
        List<DocumentChunk> parts;
        try {
            // A CSV with any columns is read by the AI like other text. Pictures are left out.
            parts = documentChunker.splitIntoChunks(documentParser.parseDocument(
                    type == ImportFileType.CSV ? ImportFileType.TXT : type, content,
                    (image, altText) -> Optional.empty()).blocks(), TOKENS_PER_PART);
        } catch (DocumentParser.DocumentParseException exception) {
            throw new IllegalArgumentException(exception.getMessage(), exception);
        }
        if (parts.isEmpty()) {
            throw new IllegalArgumentException("The document has no text");
        }
        if (parts.size() > MAX_PARTS) {
            throw new IllegalArgumentException("The document is too long; split it into smaller files");
        }
        return parts;
    }
}
