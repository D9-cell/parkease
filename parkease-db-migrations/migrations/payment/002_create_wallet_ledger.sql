-- +goose Up
CREATE TABLE IF NOT EXISTS payment.wallet_ledger (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL,
    booking_id UUID,
    entry_type VARCHAR(40) NOT NULL,
    amount NUMERIC(10,2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'INR',
    status VARCHAR(20) NOT NULL DEFAULT 'POSTED',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_wallet_ledger_user ON payment.wallet_ledger(user_id, created_at DESC);

-- +goose Down
DROP TABLE IF EXISTS payment.wallet_ledger;
