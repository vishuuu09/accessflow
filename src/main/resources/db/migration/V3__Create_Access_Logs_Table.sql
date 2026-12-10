-- V3: Create access_logs table for campus entry/exit tracking
CREATE TABLE access_logs (
    id BIGSERIAL PRIMARY KEY,
    card_uid VARCHAR(64) NOT NULL,
    gate_id VARCHAR(32) NOT NULL,
    access_type VARCHAR(10) NOT NULL CHECK (access_type IN ('ENTRY', 'EXIT')),
    status VARCHAR(20) NOT NULL CHECK (status IN ('GRANTED', 'DENIED')),
    reason VARCHAR(255),
    user_id BIGINT REFERENCES users(id),
    timestamp TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE INDEX idx_access_logs_card_uid ON access_logs(card_uid);
CREATE INDEX idx_access_logs_user_id ON access_logs(user_id);
CREATE INDEX idx_access_logs_timestamp ON access_logs(timestamp);
CREATE INDEX idx_access_logs_gate_id ON access_logs(gate_id);
CREATE INDEX idx_access_logs_status ON access_logs(status);