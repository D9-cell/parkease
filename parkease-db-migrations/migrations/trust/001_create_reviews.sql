-- +goose Up
CREATE SCHEMA IF NOT EXISTS trust;

CREATE TABLE IF NOT EXISTS trust.reviews (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_id UUID NOT NULL,
    author_id UUID NOT NULL,
    subject_id UUID NOT NULL,
    rating SMALLINT NOT NULL,
    comment TEXT,
    visibility_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (booking_id, author_id)
);

CREATE TABLE IF NOT EXISTS trust.fraud_flags (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL,
    reason VARCHAR(200) NOT NULL,
    severity VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_trust_reviews_booking ON trust.reviews(booking_id);
CREATE INDEX IF NOT EXISTS idx_trust_fraud_flags_user ON trust.fraud_flags(user_id, created_at DESC);

-- +goose Down
DROP TABLE IF EXISTS trust.fraud_flags;
DROP TABLE IF EXISTS trust.reviews;
