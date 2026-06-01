-- +goose Up
CREATE TABLE IF NOT EXISTS identity.otp_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    phone_number VARCHAR(20) NOT NULL,
    otp_hash VARCHAR(255) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    attempts SMALLINT NOT NULL DEFAULT 0,
    delivery_channel VARCHAR(20) NOT NULL DEFAULT 'SMS',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_identity_otp_phone ON identity.otp_log(phone_number, created_at DESC);

-- +goose Down
DROP TABLE IF EXISTS identity.otp_log;
