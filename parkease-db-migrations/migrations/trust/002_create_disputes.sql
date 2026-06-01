-- +goose Up
CREATE TABLE IF NOT EXISTS trust.disputes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_id UUID NOT NULL,
    author_id UUID NOT NULL,
    reason TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    resolution_notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_trust_disputes_booking ON trust.disputes(booking_id);
CREATE INDEX IF NOT EXISTS idx_trust_disputes_status ON trust.disputes(status);

-- +goose Down
DROP TABLE IF EXISTS trust.disputes;
