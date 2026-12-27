-- Free limits are per model, and Gemini is now asked with several models: one row per model instead of per provider.
ALTER TABLE study_track.ai_provider_usage ADD COLUMN model VARCHAR(100);

-- The only model each provider was asked with so far, unless the server was set up otherwise.
UPDATE study_track.ai_provider_usage SET model = CASE provider
    WHEN 'GEMINI' THEN 'gemini-3.6-flash'
    WHEN 'GROQ' THEN 'openai/gpt-oss-120b'
    WHEN 'ANTHROPIC' THEN 'claude-opus-5-5'
    WHEN 'OPENAI' THEN 'gpt-4o-mini'
    ELSE 'llama3.1' END;

ALTER TABLE study_track.ai_provider_usage ALTER COLUMN model SET NOT NULL;
ALTER TABLE study_track.ai_provider_usage DROP CONSTRAINT ai_provider_usage_pkey;
ALTER TABLE study_track.ai_provider_usage ADD CONSTRAINT ai_provider_usage_pkey PRIMARY KEY (provider, model);

COMMENT ON COLUMN study_track.ai_provider_usage.model IS 'The model as it is named to the provider';
