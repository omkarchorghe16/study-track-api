-- Questions no longer wait for an admin: only new roles and topics do. Publish the drafts that were waiting.
UPDATE study_track.catalog_questions SET status = 'PUBLISHED' WHERE status = 'DRAFT';
