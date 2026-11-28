-- Enables an absolute session ceiling on top of the existing sliding
-- expiresAt — see RefreshToken.java and TokenIssuanceServiceImpl. Existing
-- rows are backfilled from created_at so nothing breaks for tokens already
-- issued before this migration ran.
ALTER TABLE refresh_tokens ADD COLUMN session_started_at DATETIME;
UPDATE refresh_tokens SET session_started_at = created_at WHERE session_started_at IS NULL;
ALTER TABLE refresh_tokens MODIFY COLUMN session_started_at DATETIME NOT NULL;
