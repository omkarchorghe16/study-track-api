package com.studytrack.api.catalog;

import com.studytrack.api.catalog.QuestionBankDtos.BankImportResponse;
import com.studytrack.api.catalog.QuestionBankDtos.BankQuestion;
import com.studytrack.api.catalog.QuestionBankDtos.ExtractResponse;
import com.studytrack.api.catalog.QuestionBankDtos.PreviewRow;
import com.studytrack.api.catalog.QuestionBankDtos.ImportPromptResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/catalog")
@Tag(name = "Question bank", description = "Import questions written outside the app (admin only)")
public class QuestionBankController {
    private final QuestionBankService questionBankService;

    private final QuestionExtractService questionExtractService;

    public QuestionBankController(QuestionBankService questionBankService,
                                  QuestionExtractService questionExtractService) {
        this.questionExtractService = questionExtractService;
        this.questionBankService = questionBankService;
    }

    @PostMapping("/questions/import")
    @Operation(summary = "Import and publish questions", description = "A JSON array of up to 500 questions. With "
            + "awaitApproval they stay hidden until approved, and a topic or subtopic the role lacks is added, hidden too.")
    public BankImportResponse importQuestions(@RequestBody List<BankQuestion> questions,
                                              @RequestParam(defaultValue = "false") boolean awaitApproval) {
        return awaitApproval ? questionBankService.importQuestionsForApproval(questions)
                : questionBankService.importQuestions(questions);
    }

    @PostMapping("/questions/preview")
    @Operation(summary = "Say which questions an import would add", description = "Saves nothing.")
    public List<PreviewRow> preview(@RequestBody List<BankQuestion> questions) {
        return questionBankService.preview(questions);
    }

    @PostMapping(value = "/topics/{catalogTopicId}/questions/extract", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Read questions from a document with AI",
            description = ".pdf, .docx, .md, .txt or .csv. One part per call; saves nothing.")
    public ExtractResponse extract(@PathVariable Long catalogTopicId, @RequestPart("file") MultipartFile file,
                                   @RequestParam(defaultValue = "0") int part) {
        return questionExtractService.extract(catalogTopicId, file, part);
    }

    @GetMapping("/topics/{catalogTopicId}/import-prompt")
    @Operation(summary = "Prompt asking an AI chat for a topic's missing questions")
    public ImportPromptResponse writePrompt(@PathVariable Long catalogTopicId) {
        return questionBankService.writePrompt(catalogTopicId);
    }
}
