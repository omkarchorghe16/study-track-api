-- The catalog roles each user is preparing for. Their topics are listed first.
CREATE TABLE study_track.user_preferred_roles (
    user_id BIGINT NOT NULL REFERENCES study_track.users (id),
    track_id BIGINT NOT NULL REFERENCES study_track.catalog_tracks (id) ON DELETE CASCADE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, track_id)
);
COMMENT ON TABLE study_track.user_preferred_roles IS 'Catalog roles a user picked on the dashboard';
