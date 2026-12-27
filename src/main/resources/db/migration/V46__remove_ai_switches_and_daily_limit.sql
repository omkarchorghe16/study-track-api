-- The AI switches and the shared daily limit are gone from the app. app_settings held nothing else.
DROP TABLE study_track.ai_usage;
DROP TABLE study_track.app_settings;
ALTER TABLE study_track.topics DROP COLUMN ai_enabled;
