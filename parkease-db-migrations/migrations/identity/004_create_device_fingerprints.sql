-- +goose Up
CREATE TABLE IF NOT EXISTS identity.device_fingerprints (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES identity.users(id) ON DELETE CASCADE,
    device_hash VARCHAR(255) NOT NULL,
    device_label VARCHAR(120),
    last_seen_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, device_hash)
);

CREATE INDEX IF NOT EXISTS idx_identity_device_fingerprints_user ON identity.device_fingerprints(user_id);

-- +goose Down
DROP TABLE IF EXISTS identity.device_fingerprints;
