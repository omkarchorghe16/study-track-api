-- Questions imported from a document keep its formatting, tables and pictures beside the plain text.
ALTER TABLE study_track.catalog_questions ADD COLUMN question_html TEXT;
ALTER TABLE study_track.catalog_questions ADD COLUMN answer_html TEXT;

COMMENT ON COLUMN study_track.catalog_questions.question_html IS 'The question as formatted HTML; NULL when only plain text is known';
COMMENT ON COLUMN study_track.catalog_questions.answer_html IS 'The answer as formatted HTML; NULL when only plain text is known';
