package com.studytrack.api.note;

import com.studytrack.api.note.NoteDtos.NoteRequest;
import com.studytrack.api.note.NoteDtos.NoteResponse;
import com.studytrack.api.user.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

/** A user's own short notes and to-dos. Plain text, kept as typed. */
@Service
public class NoteService {
    private final NoteRepository noteRepository;
    private final CurrentUser currentUser;

    public NoteService(NoteRepository noteRepository, CurrentUser currentUser) {
        this.noteRepository = noteRepository;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> listNotes() {
        return noteRepository.findByUserIdOrderByCreatedAtDescIdDesc(currentUser.getUserId()).stream()
                .map(NoteService::toResponse)
                .toList();
    }

    @Transactional
    public NoteResponse createNote(NoteRequest request) {
        NoteEntity note = new NoteEntity(currentUser.getUserId());
        note.change(request.title(), request.body(), request.done());
        return toResponse(noteRepository.save(note));
    }

    @Transactional
    public NoteResponse updateNote(Long id, NoteRequest request) {
        NoteEntity note = findOwned(id);
        note.change(request.title(), request.body(), request.done());
        return toResponse(note);
    }

    @Transactional
    public void deleteNote(Long id) {
        noteRepository.delete(findOwned(id));
    }

    private NoteEntity findOwned(Long id) {
        return noteRepository.findByIdAndUserId(id, currentUser.getUserId())
                .orElseThrow(() -> new NoSuchElementException("Note " + id + " not found"));
    }

    private static NoteResponse toResponse(NoteEntity note) {
        return new NoteResponse(note.getId(), note.getTitle(), note.getBody(), note.isDone(), note.getCreatedAt(),
                note.getUpdatedAt());
    }
}
