-- The Notes page has two halves: notes and to-do lists. What was written before stays a note.
ALTER TABLE study_track.user_notes ADD COLUMN kind VARCHAR(10) NOT NULL DEFAULT 'NOTE';
ALTER TABLE study_track.user_notes ADD CONSTRAINT ck_user_notes_kind CHECK (kind IN ('NOTE', 'TODO'));

-- For whoever reads the to-dos straight from the database.
COMMENT ON TABLE study_track.user_notes IS 'Notes page: a user''s own notes (kind NOTE) and to-do lists (kind TODO)';
COMMENT ON COLUMN study_track.user_notes.kind IS 'NOTE or TODO';
COMMENT ON COLUMN study_track.user_notes.body IS 'Plain text, one item per line; a ticked (finished) line starts with "[x] "';
COMMENT ON COLUMN study_track.user_notes.done IS 'True when every written line is ticked';
