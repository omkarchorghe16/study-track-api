-- Today's use of each AI provider: one row per provider, started again from zero by the first request of a new day.
CREATE TABLE study_track.ai_provider_usage (
    provider VARCHAR(20) PRIMARY KEY,
    usage_date DATE NOT NULL,
    requests INT NOT NULL DEFAULT 0,
    failed_requests INT NOT NULL DEFAULT 0,
    tokens BIGINT NOT NULL DEFAULT 0,
    daily_limit INT,
    remaining INT,
    told_at TIMESTAMP WITH TIME ZONE,
    refilled_at TIMESTAMP WITH TIME ZONE
);

COMMENT ON COLUMN study_track.ai_provider_usage.usage_date IS 'The day the counts are for, in the provider''s own zone for Gemini';
COMMENT ON COLUMN study_track.ai_provider_usage.daily_limit IS 'Requests per day as the provider told at told_at; NULL when it has not';
COMMENT ON COLUMN study_track.ai_provider_usage.refilled_at IS 'When the provider has given all requests back';
