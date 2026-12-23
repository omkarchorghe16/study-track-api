-- Multiple choice options and a longer explanation, kept apart from the short answer.
ALTER TABLE study_track.questions ADD COLUMN choice_options TEXT;
ALTER TABLE study_track.questions ADD COLUMN correct_option SMALLINT;
ALTER TABLE study_track.questions ADD COLUMN explanation_html TEXT;
COMMENT ON COLUMN study_track.questions.choice_options IS 'Multiple choice options, one per line; null otherwise.';
COMMENT ON COLUMN study_track.questions.correct_option IS 'Position of the right option, from 0.';
COMMENT ON COLUMN study_track.questions.explanation_html IS 'Shown when the learner asks to be told more.';
