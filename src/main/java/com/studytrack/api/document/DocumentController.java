package com.studytrack.api.document;

import com.studytrack.api.document.DocumentDtos.DocumentFile;
import com.studytrack.api.document.DocumentDtos.DocumentResponse;
import com.studytrack.api.document.DocumentDtos.DocumentView;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/v1/documents")
@Tag(name = "Documents", description = "The user's own files, kept to read again")
public class DocumentController {
    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping
    @Operation(summary = "My documents with the topics each is about")
    public List<DocumentResponse> listDocuments() {
        return documentService.listDocuments();
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Keep a file and find its topics from its name and headings",
            description = "A .docx, .pdf, .md or .txt file up to 20 MB. No AI is used.")
    @ApiResponse(responseCode = "409", description = "The same file is already kept")
    @ApiResponse(responseCode = "415", description = "Not one of the four file types")
    public DocumentResponse uploadDocument(@RequestPart("file") MultipartFile file) {
        return documentService.upload(file);
    }

    @PostMapping("/rearrange")
    @Operation(summary = "File each of my documents under the role and topic it fits best", description = "No AI is used.")
    public List<DocumentResponse> rearrange() {
        return documentService.rearrange();
    }

    @GetMapping("/{id}")
    @Operation(summary = "What the reading page shows: the name and type, and the text of Markdown and plain text")
    public DocumentView viewDocument(@PathVariable Long id) {
        return documentService.viewDocument(id);
    }

    @GetMapping("/{id}/file")
    @Operation(summary = "The original file", description = "A PDF opens in the browser; download=true saves it.")
    public ResponseEntity<byte[]> readFile(@PathVariable Long id,
                                           @RequestParam(defaultValue = "false") boolean download) {
        DocumentFile file = documentService.readFile(id);
        boolean inline = !download && file.contentType().equals(MediaType.APPLICATION_PDF_VALUE);
        ContentDisposition disposition = (inline ? ContentDisposition.inline() : ContentDisposition.attachment())
                .filename(file.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, file.contentType())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(file.content());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a document")
    public void deleteDocument(@PathVariable Long id) {
        documentService.deleteDocument(id);
    }
}
