-- The AI words a document's question more clearly before it is saved; the document's own wording is kept to spot repeats.
ALTER TABLE study_track.catalog_questions ADD COLUMN source_question TEXT;

COMMENT ON COLUMN study_track.catalog_questions.source_question IS 'The wording in the document it was read from; NULL when the question has that wording itself or was not read from a document';
