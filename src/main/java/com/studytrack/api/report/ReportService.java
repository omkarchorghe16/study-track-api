package com.studytrack.api.report;

import com.studytrack.api.item.ItemService;
import com.studytrack.api.report.ReportDtos.ReportResponse;
import com.studytrack.api.user.CurrentUser;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;

/** "This answer is wrong": learners report, an admin reads and closes. */
@Service
public class ReportService {
    private final ReportRepository repository;
    private final ItemService itemService;
    private final CurrentUser currentUser;

    public ReportService(ReportRepository repository, ItemService itemService, CurrentUser currentUser) {
        this.repository = repository;
        this.itemService = itemService;
        this.currentUser = currentUser;
    }

    public void report(Long itemId, String note) {
        itemService.findOwnedItem(itemId);
        repository.add(currentUser.getUserId(), itemId, note.strip());
    }

    public List<ReportResponse> listOpen() {
        currentUser.requireAdmin("read the reports");
        return repository.listOpen();
    }

    public void resolve(Long id) {
        currentUser.requireAdmin("close a report");
        if (!repository.resolve(id)) {
            throw new NoSuchElementException("Report " + id + " not found");
        }
    }
}
