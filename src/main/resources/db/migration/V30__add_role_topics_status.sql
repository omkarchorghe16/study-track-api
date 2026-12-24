-- Where the writing of a new role's topics stands. The role is saved first and its topics are written afterwards.
ALTER TABLE study_track.catalog_tracks ADD COLUMN topics_status VARCHAR(10);
ALTER TABLE study_track.catalog_tracks ADD COLUMN topics_message VARCHAR(500);
ALTER TABLE study_track.catalog_tracks ADD CONSTRAINT ck_catalog_tracks_topics_status
    CHECK (topics_status IN ('PENDING', 'FAILED'));
COMMENT ON COLUMN study_track.catalog_tracks.topics_status IS
    'PENDING while the AI writes the topics, FAILED when it could not; NULL when there is nothing to write';
COMMENT ON COLUMN study_track.catalog_tracks.topics_message IS 'Why writing the topics failed, safe to show';
