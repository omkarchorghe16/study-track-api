-- The date a user wants to have studied all their questions by; one per user.
CREATE TABLE study_track.study_goals (
    user_id     BIGINT    PRIMARY KEY REFERENCES study_track.users (id),
    target_date DATE      NOT NULL,
    updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
COMMENT ON TABLE study_track.study_goals IS 'A user''s study goal, used for the daily plan.';
COMMENT ON COLUMN study_track.study_goals.user_id IS 'Student (users.id); one goal each.';
COMMENT ON COLUMN study_track.study_goals.target_date IS 'Day by which all questions should be done.';
COMMENT ON COLUMN study_track.study_goals.updated_at IS 'When the goal was last set.';
