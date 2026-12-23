-- Question types, richer answers and a draft stage for the shared catalog; Google Gemini as an LLM provider.
ALTER TABLE study_track.catalog_questions ALTER COLUMN question TYPE VARCHAR(4000);
ALTER TABLE study_track.catalog_questions ADD COLUMN question_type VARCHAR(20) NOT NULL DEFAULT 'THEORY';
ALTER TABLE study_track.catalog_questions ADD COLUMN status VARCHAR(10) NOT NULL DEFAULT 'PUBLISHED';
ALTER TABLE study_track.catalog_questions ADD COLUMN explanation TEXT;
ALTER TABLE study_track.catalog_questions ADD COLUMN code_example TEXT;
ALTER TABLE study_track.catalog_questions ADD COLUMN options TEXT;
ALTER TABLE study_track.catalog_questions ADD COLUMN correct_option INT;
ALTER TABLE study_track.catalog_questions ADD COLUMN ai_model VARCHAR(100);
ALTER TABLE study_track.catalog_questions ADD CONSTRAINT ck_catalog_questions_type
    CHECK (question_type IN ('THEORY', 'MULTIPLE_CHOICE', 'CODE_OUTPUT', 'CODING', 'SCENARIO'));
ALTER TABLE study_track.catalog_questions ADD CONSTRAINT ck_catalog_questions_status CHECK (status IN ('DRAFT', 'PUBLISHED'));
COMMENT ON COLUMN study_track.catalog_questions.question_type IS 'THEORY, MULTIPLE_CHOICE, CODE_OUTPUT, CODING or SCENARIO.';
COMMENT ON COLUMN study_track.catalog_questions.status IS 'DRAFT until an admin approves it; only PUBLISHED questions reach learners.';
COMMENT ON COLUMN study_track.catalog_questions.explanation IS 'Longer explanation shown after the short answer, plain text.';
COMMENT ON COLUMN study_track.catalog_questions.code_example IS 'Example code, without fences.';
COMMENT ON COLUMN study_track.catalog_questions.options IS 'Multiple choice options, one per line.';
COMMENT ON COLUMN study_track.catalog_questions.correct_option IS 'Position of the right option, from 0.';
COMMENT ON COLUMN study_track.catalog_questions.ai_model IS 'Model that drafted the question; null when a person wrote it.';

ALTER TABLE study_track.import_jobs DROP CONSTRAINT ck_import_jobs_provider;
ALTER TABLE study_track.import_jobs ADD CONSTRAINT ck_import_jobs_provider
    CHECK (llm_provider IN ('ANTHROPIC', 'OPENAI', 'GROQ', 'OLLAMA', 'GEMINI'));
ALTER TABLE study_track.llm_settings DROP CONSTRAINT ck_llm_settings_provider;
ALTER TABLE study_track.llm_settings ADD CONSTRAINT ck_llm_settings_provider
    CHECK (provider IN ('ANTHROPIC', 'OPENAI', 'GROQ', 'OLLAMA', 'GEMINI'));
