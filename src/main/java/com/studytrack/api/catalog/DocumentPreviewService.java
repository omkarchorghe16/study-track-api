package com.studytrack.api.catalog;

import com.studytrack.api.ai.AiFeature;
import com.studytrack.api.ai.AiGuard;
import com.studytrack.api.catalog.DocumentPreviewDtos.DocumentPreviewResponse;
import com.studytrack.api.catalog.DocumentPreviewDtos.PreviewItem;
import com.studytrack.api.content.HtmlSanitizer;
import com.studytrack.api.importer.DocumentParser;
import com.studytrack.api.importer.ImportFileType;
import com.studytrack.api.llm.LlmClient;
import com.studytrack.api.llm.LlmException;
import com.studytrack.api.llm.LlmSettingsService;
import com.studytrack.api.llm.LlmSettingsService.ImportLlmSettings;
import com.studytrack.api.media.ImageType;
import com.studytrack.api.user.CurrentUser;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Entities;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Shows an admin what a Word or PDF document holds: its questions and answers with their formatting, each
 * question in a clearer wording by the AI, and the topic and subtopic it suggests. One AI call per part. Saves nothing, so Word pictures travel inside the answer;
 * a PDF gives its text only.
 * Admin only.
 */
@Service
public class DocumentPreviewService {
    /** Characters of numbered blocks in one call; small enough for the free providers' limits. */
    static final int PART_CHARACTERS = 8000;
    private static final int BLOCK_CHARACTERS = 500;
    private static final int MAX_PARTS = 30;
    private static final Pattern PICTURE = Pattern.compile("\\[\\[IMG:(\\d{1,9})]]");

    private final CatalogTrackRepository catalogTrackRepository;
    private final CatalogTopicRepository catalogTopicRepository;
    private final CatalogSubtopicRepository catalogSubtopicRepository;
    private final DocumentParser documentParser;
    private final HtmlSanitizer htmlSanitizer;
    private final LlmSettingsService llmSettingsService;
    private final CurrentUser currentUser;
    private final ObjectMapper objectMapper;
    private final AiGuard aiGuard;
    private final PreferredRoleService preferredRoleService;

    public DocumentPreviewService(CatalogTrackRepository catalogTrackRepository,
                                  CatalogTopicRepository catalogTopicRepository,
                                  CatalogSubtopicRepository catalogSubtopicRepository, DocumentParser documentParser,
                                  HtmlSanitizer htmlSanitizer, LlmSettingsService llmSettingsService,
                                  CurrentUser currentUser, ObjectMapper objectMapper, AiGuard aiGuard,
                                  PreferredRoleService preferredRoleService) {
        this.preferredRoleService = preferredRoleService;
        this.catalogTrackRepository = catalogTrackRepository;
        this.catalogTopicRepository = catalogTopicRepository;
        this.catalogSubtopicRepository = catalogSubtopicRepository;
        this.documentParser = documentParser;
        this.htmlSanitizer = htmlSanitizer;
        this.llmSettingsService = llmSettingsService;
        this.currentUser = currentUser;
        this.objectMapper = objectMapper;
        this.aiGuard = aiGuard;
    }

    private record Found(List<FoundItem> items) {
    }

    private record FoundItem(List<Integer> question, List<Integer> answer, List<Integer> code, String clear,
                             String topic, String subtopic) {
    }

    /** {@code html} is one top-level piece of the document; pictures are {@code [[IMG:n]]} placeholders. */
    private record Block(String html, boolean heading) {
        String text() {
            return Jsoup.parseBodyFragment(html).text();
        }
    }

    public DocumentPreviewResponse preview(MultipartFile file, int part) {
        currentUser.requireAdmin();
        List<String> pictures = new ArrayList<>();
        byte[] content = readBytes(file);
        ImportFileType type = ImportFileType.detectFileType(file.getOriginalFilename(), content)
                .filter(detected -> detected == ImportFileType.DOCX || detected == ImportFileType.PDF)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                        "Only Word (.docx) and PDF files can be read"));
        boolean pdf = type == ImportFileType.PDF;
        List<Block> blocks = readBlocks(type, content, pictures);
        List<int[]> parts = splitParts(blocks);
        if (part < 0 || part >= parts.size()) {
            throw new IllegalArgumentException("The document has " + parts.size() + " parts");
        }
        ImportLlmSettings settings = llmSettingsService.findImportSettings(currentUser.getUserId());
        if (!settings.enabled()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "AI is switched off in Settings");
        }
        aiGuard.use(AiFeature.DOCUMENT_IMPORT, null);
        List<CatalogTopicEntity> topics = catalogTopicRepository.findAll();
        String topicNames = topics.stream().map(CatalogTopicEntity::getName).distinct().sorted()
                .collect(Collectors.joining("; "));
        int from = parts.get(part)[0];
        int to = parts.get(part)[1];
        StringBuilder numbered = new StringBuilder();
        for (int index = from; index < to; index++) {
            numbered.append(describe(index, blocks.get(index))).append('\n');
        }
        Found found = askAi(settings, topicNames, numbered.toString());
        List<PreviewItem> items = new ArrayList<>();
        Set<Integer> used = new HashSet<>();
        for (FoundItem item : found.items() == null ? List.<FoundItem>of() : found.items()) {
            Set<Integer> code = new HashSet<>(orEmpty(item.code()));
            List<Integer> asked = claim(item.question(), from, to, used);
            String question = buildHtml(asked, code, blocks, pictures, pdf);
            String answer = buildHtml(claim(item.answer(), from, to, used), code, blocks, pictures, pdf);
            question = question == null ? null : QuestionNumbers.strip(question);
            if (question != null && !question.isBlank()) {
                // The AI saw a long block cut short, so its wording could miss a part of the question.
                boolean seenWhole = asked.stream()
                        .allMatch(number -> blocks.get(number).text().length() <= BLOCK_CHARACTERS);
                String clearer = seenWhole ? QuestionWording.reword(question, item.clear()) : null;
                items.add(describeItem(item, clearer == null ? question : clearer, clearer == null ? null : question,
                        answer, topics));
            }
        }
        List<Integer> left = new ArrayList<>();
        for (int index = from; index < to; index++) {
            if (!used.contains(index) && !blocks.get(index).heading()) {
                left.add(index);
            }
        }
        String unplaced = buildHtml(left, Set.of(), blocks, pictures, pdf);
        if (unplaced != null) {
            items.add(new PreviewItem(null, null, false, false, List.of(), null, null, unplaced, null));
        }
        return new DocumentPreviewResponse(parts.size(), items);
    }

    private Found askAi(ImportLlmSettings settings, String topicNames, String numberedBlocks) {
        try {
            LlmClient client = llmSettingsService.createClient(settings.connection());
            return objectMapper.readValue(client.extract(
                    DocumentPreviewPrompt.buildRequest(topicNames, numberedBlocks)).text(), Found.class);
        } catch (LlmException exception) {
            throw new ResponseStatusException(exception.getReason() == LlmException.Reason.CONFIGURATION
                    ? HttpStatus.CONFLICT : HttpStatus.FAILED_DEPENDENCY, exception.getMessage(), exception);
        } catch (JacksonException exception) {
            throw new ResponseStatusException(HttpStatus.FAILED_DEPENDENCY, "The AI answer could not be read", exception);
        }
    }

    private PreviewItem describeItem(FoundItem item, String question, String original, String answer,
                                     List<CatalogTopicEntity> topics) {
        String topic = item.topic() == null || item.topic().isBlank() ? "Unknown topic" : item.topic().strip();
        String subtopic = item.subtopic() == null || item.subtopic().isBlank() ? null : item.subtopic().strip();
        List<CatalogTopicEntity> matches = topics.stream().filter(each -> each.getName().equalsIgnoreCase(topic)).toList();
        List<String> roles = catalogTrackRepository
                .findAllById(matches.stream().map(CatalogTopicEntity::getTrackId).distinct().toList())
                .stream().map(CatalogTrackEntity::getName).sorted().toList();
        boolean newSubtopic = subtopic != null && matches.stream().noneMatch(match -> catalogSubtopicRepository
                .findByCatalogTopicIdOrderBySortOrderAscIdAsc(match.getId()).stream()
                .anyMatch(each -> each.getName().equalsIgnoreCase(subtopic)));
        return new PreviewItem(matches.isEmpty() ? topic : matches.getFirst().getName(), subtopic, matches.isEmpty(),
                newSubtopic, roles, question, original, answer, suggestRole(roles));
    }

    /** The first of the admin's own roles that has the topic; else any that has it; else the admin's first role. */
    private String suggestRole(List<String> roles) {
        Set<String> mine = preferredRoleService.listPreferredRoleNames();
        return roles.stream().filter(mine::contains).findFirst()
                .or(() -> roles.stream().findFirst())
                .or(() -> mine.stream().sorted().findFirst())
                .orElse(null);
    }

    private static List<Integer> orEmpty(List<Integer> numbers) {
        return numbers == null ? List.of() : numbers;
    }

    /** The numbers that are in this part and not used yet; they count as used from now on. */
    private static List<Integer> claim(List<Integer> numbers, int from, int to, Set<Integer> used) {
        return orEmpty(numbers).stream()
                .filter(number -> number != null && number >= from && number < to && used.add(number))
                .toList();
    }

    /** Joins the blocks, turning a run of code blocks into one code box, then cleans and adds the pictures. */
    private String buildHtml(List<Integer> numbers, Set<Integer> code, List<Block> blocks, List<String> pictures,
                             boolean pdf) {
        StringBuilder html = new StringBuilder();
        List<String> codeLines = new ArrayList<>();
        for (int number : numbers) {
            String block = blocks.get(number).html();
            if (code.contains(number) && !PICTURE.matcher(block).find()) {
                codeLines.add(toCode(block));
                continue;
            }
            appendCode(html, codeLines);
            html.append(block);
        }
        appendCode(html, codeLines);
        // List items were split into blocks of their own: join them again, or each would be numbered 1.
        String lists = html.toString().replace("</ol><ol>", "").replace("</ul><ul>", "");
        // A PDF has no paragraphs, only printed lines; lines that follow each other are one paragraph.
        String joined = pdf ? lists.replace("</p><p>", "<br>") : lists;
        String clean = htmlSanitizer.sanitizeHtml(joined);
        if (clean == null) {
            return null;
        }
        Matcher picture = PICTURE.matcher(clean);
        StringBuilder result = new StringBuilder();
        while (picture.find()) {
            int index = Integer.parseInt(picture.group(1));
            picture.appendReplacement(result, Matcher.quoteReplacement(index < pictures.size() ? pictures.get(index) : ""));
        }
        return picture.appendTail(result).toString();
    }

    private static void appendCode(StringBuilder html, List<String> codeLines) {
        if (!codeLines.isEmpty()) {
            html.append("<pre><code>").append(Entities.escape(String.join("\n", codeLines))).append("</code></pre>");
            codeLines.clear();
        }
    }

    /** The block's text with its line breaks and indentation; a table cell's paragraphs are lines. */
    private static String toCode(String html) {
        Element body = Jsoup.parseBodyFragment(html).body();
        List<Element> paragraphs = body.select("p, li");
        return (paragraphs.isEmpty() ? List.of(body) : paragraphs).stream()
                .map(Element::wholeText).collect(Collectors.joining("\n"));
    }

    private static String describe(int index, Block block) {
        String text = block.text();
        String kind = block.heading() ? "(heading) " : block.html().startsWith("<table") ? "(table) " : "";
        return "[" + index + "] " + kind
                + (text.length() > BLOCK_CHARACTERS ? text.substring(0, BLOCK_CHARACTERS) + "…" : text);
    }

    /** Ranges of blocks, each about one call's size, cut before a heading or a question where possible. */
    private static List<int[]> splitParts(List<Block> blocks) {
        List<int[]> parts = new ArrayList<>();
        int from = 0;
        while (from < blocks.size()) {
            int to = from;
            int size = 0;
            while (to < blocks.size() && (to == from || size + describe(to, blocks.get(to)).length() < PART_CHARACTERS)) {
                size += describe(to, blocks.get(to)).length();
                to++;
            }
            if (to < blocks.size()) {
                for (int cut = to; cut > from + (to - from) / 2; cut--) {
                    if (blocks.get(cut).heading() || blocks.get(cut).text().strip().endsWith("?")) {
                        to = cut;
                        break;
                    }
                }
            }
            parts.add(new int[]{from, to});
            from = to;
        }
        if (parts.size() > MAX_PARTS) {
            throw new IllegalArgumentException("The document is too long; split it into smaller files");
        }
        return parts;
    }

    private static byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read the uploaded file", exception);
        }
    }

    private List<Block> readBlocks(ImportFileType type, byte[] content, List<String> pictures) {
        List<DocumentParser.DocumentBlock> parsed;
        try {
            parsed = documentParser.parseDocument(type, content, (bytes, altText) ->
                    ImageType.detectImageType(bytes).map(image -> {
                        pictures.add("<img src=\"data:" + image.contentType() + ";base64,"
                                + Base64.getEncoder().encodeToString(bytes) + "\" alt=\"\">");
                        return (long) pictures.size() - 1;
                    })).blocks();
        } catch (DocumentParser.DocumentParseException exception) {
            throw new IllegalArgumentException(exception.getMessage(), exception);
        }
        List<Block> blocks = new ArrayList<>();
        for (DocumentParser.DocumentBlock block : parsed) {
            if (type == ImportFileType.PDF) {
                // The parser gives a page at a time, headed "[Page n]"; a question needs its own lines.
                block.content().lines().skip(1).filter(line -> !line.isBlank())
                        .forEach(line -> blocks.add(new Block("<p>" + Entities.escape(line.strip()) + "</p>", false)));
                continue;
            }
            Element body = Jsoup.parseBodyFragment(block.content()).body();
            Element first = body.childrenSize() == 1 ? body.child(0) : null;
            // A numbered list often holds one question per item, so each item is a block of its own.
            if (first != null && (first.tagName().equals("ol") || first.tagName().equals("ul"))) {
                for (Element item : first.children()) {
                    blocks.add(new Block("<" + first.tagName() + ">" + item.outerHtml() + "</" + first.tagName() + ">",
                            false));
                }
            } else {
                blocks.add(new Block(block.content(), block.headingLevel() > 0));
            }
        }
        if (blocks.isEmpty()) {
            throw new IllegalArgumentException("The document has no text");
        }
        return blocks;
    }
}
