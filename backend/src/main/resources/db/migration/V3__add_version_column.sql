-- Optimistic locking: every successful update increments the version. An update that
-- carries an older version than the one stored is rejected instead of silently
-- overwriting someone else's changes.
ALTER TABLE employee ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
