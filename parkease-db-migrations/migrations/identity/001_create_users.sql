-- +goose Up
CREATE SCHEMA IF NOT EXISTS identity;

CREATE TABLE IF NOT EXISTS identity.users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    phone_number VARCHAR(20) UNIQUE NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(255),
    roles TEXT[] NOT NULL DEFAULT ARRAY['DRIVER'],
    kyc_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    wallet_balance NUMERIC(10,2) NOT NULL DEFAULT 0,
    avg_rating NUMERIC(3,2) NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_identity_users_phone ON identity.users(phone_number);
CREATE INDEX IF NOT EXISTS idx_identity_users_roles ON identity.users USING GIN(roles);

-- +goose Down
DROP TABLE IF EXISTS identity.users;
