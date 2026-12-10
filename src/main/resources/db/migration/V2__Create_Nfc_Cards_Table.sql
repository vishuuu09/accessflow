CREATE TABLE nfc_cards (
    id BIGSERIAL PRIMARY KEY,
    card_uid VARCHAR(64) NOT NULL UNIQUE,
    user_id BIGINT UNIQUE REFERENCES users(id) ON DELETE SET NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_nfc_cards_uid ON nfc_cards(card_uid);
CREATE INDEX idx_nfc_cards_user_id ON nfc_cards(user_id);
