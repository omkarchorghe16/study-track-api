-- The one role and topic a document is filed under, set when the user presses Rearrange.
ALTER TABLE study_track.documents ADD COLUMN arranged BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE study_track.documents ADD COLUMN group_role VARCHAR(120);
ALTER TABLE study_track.documents ADD COLUMN group_topic VARCHAR(120);

COMMENT ON COLUMN study_track.documents.arranged IS 'Whether Rearrange has looked at it';
COMMENT ON COLUMN study_track.documents.group_role IS 'Role it is filed under; null when none fits';
COMMENT ON COLUMN study_track.documents.group_topic IS 'Topic it is filed under; null when none fits';
