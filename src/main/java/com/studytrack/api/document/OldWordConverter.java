package com.studytrack.api.document;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.FileSystemUtils;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/** Turns a Word 97-2003 (.doc) file into .docx with LibreOffice, which the API's image carries. */
@Component
public class OldWordConverter {
    private static final Logger log = LoggerFactory.getLogger(OldWordConverter.class);
    private static final int SECONDS_ALLOWED = 90;

    private final String command;

    public OldWordConverter(@Value("${app.documents.office-command:soffice}") String command) {
        this.command = command;
    }

    public byte[] toDocx(byte[] doc) {
        try {
            Path folder = Files.createTempDirectory("doc-convert");
            try {
                return convert(folder, doc);
            } finally {
                delete(folder);
            }
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not convert the .doc file", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw unreadable();
        }
    }

    private byte[] convert(Path folder, byte[] doc) throws IOException, InterruptedException {
        // A fixed name: nothing of the uploaded file's name reaches the command.
        Path input = Files.write(folder.resolve("input.doc"), doc);
        ProcessBuilder builder = new ProcessBuilder(command,
                // Its own profile, so that two conversions at once do not block each other.
                "-env:UserInstallation=" + folder.resolve("profile").toUri(),
                "--headless", "--convert-to", "docx", "--outdir", folder.toString(), input.toString())
                .redirectErrorStream(true)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD);
        Process process;
        try {
            process = builder.start();
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "This server cannot convert .doc files; save the file as .docx and upload that", exception);
        }
        if (!process.waitFor(SECONDS_ALLOWED, TimeUnit.SECONDS)) {
            process.descendants().forEach(ProcessHandle::destroyForcibly);
            process.destroyForcibly();
            throw unreadable();
        }
        Path output = folder.resolve("input.docx");
        if (process.exitValue() != 0 || !Files.exists(output)) {
            throw unreadable();
        }
        return Files.readAllBytes(output);
    }

    private static ResponseStatusException unreadable() {
        return new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "Could not convert this .doc file. Is it damaged or password protected?");
    }

    /** A folder that stays behind is no reason to lose the converted document. */
    private static void delete(Path folder) {
        try {
            FileSystemUtils.deleteRecursively(folder);
        } catch (IOException exception) {
            log.warn("Temporary folder of a .doc conversion was not deleted: exceptionType={}",
                    exception.getClass().getSimpleName());
        }
    }
}
