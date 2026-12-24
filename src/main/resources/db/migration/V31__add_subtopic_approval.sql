-- Subtopics the AI adds wait, hidden, until an admin approves them.
ALTER TABLE study_track.catalog_subtopics ADD COLUMN pending BOOLEAN NOT NULL DEFAULT FALSE;
