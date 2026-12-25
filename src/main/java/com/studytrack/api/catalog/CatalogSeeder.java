package com.studytrack.api.catalog;

import com.studytrack.api.catalog.CatalogDtos.CatalogImportResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Fills an empty catalog from the CSV files in {@code src/main/resources/catalog} (imported in file name order).
 * A catalog that already has tracks only gets the role files ({@code *-role-*.csv}) whose track it lacks, so new
 * roles reach existing databases, hidden until an admin approves them. Tracks cannot be deleted, only hidden, so an admin's changes are never undone.
 */
@Component
public class CatalogSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(CatalogSeeder.class);
    private static final String SEED_FILES_PATTERN = "classpath:catalog/*.csv";

    private final CatalogProperties catalogProperties;
    private final CatalogTrackRepository catalogTrackRepository;
    private final CatalogImportService catalogImportService;

    private final CatalogCsvReader catalogCsvReader;

    public CatalogSeeder(CatalogProperties catalogProperties, CatalogTrackRepository catalogTrackRepository,
                         CatalogImportService catalogImportService, CatalogCsvReader catalogCsvReader) {
        this.catalogCsvReader = catalogCsvReader;
        this.catalogProperties = catalogProperties;
        this.catalogTrackRepository = catalogTrackRepository;
        this.catalogImportService = catalogImportService;
    }

    @Override
    public void run(ApplicationArguments arguments) throws IOException {
        if (!catalogProperties.seedOnStartup()) {
            return;
        }
        boolean empty = catalogTrackRepository.count() == 0;
        Set<String> tracks = catalogTrackRepository.findAllByOrderBySortOrderAscNameAsc().stream()
                .map(track -> track.getName().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
        List<Resource> seedFiles = Arrays.stream(new PathMatchingResourcePatternResolver().getResources(SEED_FILES_PATTERN))
                .sorted(Comparator.comparing(Resource::getFilename))
                .toList();
        for (Resource seedFile : seedFiles) {
            byte[] content = seedFile.getContentAsByteArray();
            if (!empty && !isNewRole(seedFile, content, tracks)) {
                continue;
            }
            CatalogImportResponse result = empty ? catalogImportService.importShippedCsv(content)
                    : catalogImportService.importNewShippedRole(content);
            log.info("Seeded catalog from {}: {} tracks, {} topics, {} subtopics, {} rows rejected",
                    seedFile.getFilename(), result.tracksAdded(), result.topicsAdded(), result.subtopicsAdded(),
                    result.rejectedRowCount());
        }
    }

    private boolean isNewRole(Resource seedFile, byte[] content, Set<String> tracks) {
        return String.valueOf(seedFile.getFilename()).contains("-role-") && catalogCsvReader.readRows(content).stream()
                .findFirst()
                .map(row -> !tracks.contains(row.track().toLowerCase(Locale.ROOT)))
                .orElse(false);
    }
}
