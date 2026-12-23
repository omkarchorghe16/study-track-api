-- An admin can hide a catalog track or subject from users without deleting it.
ALTER TABLE study_track.catalog_tracks ADD COLUMN visible BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE study_track.catalog_subjects ADD COLUMN visible BOOLEAN NOT NULL DEFAULT TRUE;
COMMENT ON COLUMN study_track.catalog_tracks.visible IS 'False hides the track and its subjects from the catalog';
COMMENT ON COLUMN study_track.catalog_subjects.visible IS 'False hides the subject from the catalog';
