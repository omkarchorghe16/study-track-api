-- Which AI providers may be called at all. A provider without a row is on. Anthropic is paid, so it starts off.
CREATE TABLE study_track.llm_provider_switches (
    provider VARCHAR(20) PRIMARY KEY,
    enabled BOOLEAN NOT NULL
);
COMMENT ON TABLE study_track.llm_provider_switches IS 'AI providers switched on or off by an admin, for the whole app';
INSERT INTO study_track.llm_provider_switches (provider, enabled) VALUES ('ANTHROPIC', FALSE);
