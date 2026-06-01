-- +goose Up
CREATE TABLE IF NOT EXISTS booking.outbox_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    topic VARCHAR(100) NOT NULL,
    event_key VARCHAR(255),
    payload JSONB NOT NULL,
    sent BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_outbox_unsent ON booking.outbox_events(sent) WHERE sent = FALSE;

-- +goose Down
DROP TABLE IF EXISTS booking.outbox_events;
