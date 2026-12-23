package com.studytrack.api.report;

import com.studytrack.api.report.ReportDtos.ReportRequest;
import com.studytrack.api.report.ReportDtos.ReportResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Reports", description = "Answers reported as wrong")
public class ReportController {
    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @PostMapping("/items/{itemId}/reports")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Report a wrong answer")
    public void report(@PathVariable Long itemId, @Valid @RequestBody ReportRequest request) {
        reportService.report(itemId, request.note());
    }

    @GetMapping("/admin/reports")
    @Operation(summary = "Open reports (admin only)")
    public List<ReportResponse> listOpen() {
        return reportService.listOpen();
    }

    @PostMapping("/admin/reports/{id}/resolve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Close a report (admin only)")
    public void resolve(@PathVariable Long id) {
        reportService.resolve(id);
    }
}
