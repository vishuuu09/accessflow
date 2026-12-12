-- Ensure audit logs have a creation timestamp.
-- IF NOT EXISTS supports databases where the column already exists.
ALTER TABLE audit_logs
ADD COLUMN IF NOT EXISTS created_at TIMESTAMP WITH TIME ZONE
DEFAULT CURRENT_TIMESTAMP NOT NULL;
