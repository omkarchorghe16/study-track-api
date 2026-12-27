-- Why the provider's last request of the day failed; empty again after its next answer or on a new day.
ALTER TABLE study_track.ai_provider_usage ADD COLUMN last_failure VARCHAR(20);
ALTER TABLE study_track.ai_provider_usage ADD COLUMN last_failed_at TIMESTAMP WITH TIME ZONE;
