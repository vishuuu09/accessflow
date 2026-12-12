-- V7: Optimize database indexes for frequently used query patterns

-- Remove redundant indexes already covered by UNIQUE constraints.
DROP INDEX IF EXISTS idx_users_email;
DROP INDEX IF EXISTS idx_nfc_cards_uid;
DROP INDEX IF EXISTS idx_nfc_cards_user_id;

-- Composite indexes for access log filtering and date-range queries.
CREATE INDEX idx_access_logs_card_timestamp
    ON access_logs(card_uid, timestamp);

CREATE INDEX idx_access_logs_user_timestamp
    ON access_logs(user_id, timestamp);

CREATE INDEX idx_access_logs_gate_timestamp
    ON access_logs(gate_id, timestamp);

CREATE INDEX idx_access_logs_status_timestamp
    ON access_logs(status, timestamp);

-- Composite indexes for audit log filtering.
CREATE INDEX idx_audit_logs_actor_timestamp
    ON audit_logs(actor_user_id, timestamp);

CREATE INDEX idx_audit_logs_entity_type_id
    ON audit_logs(entity_type, entity_id);
