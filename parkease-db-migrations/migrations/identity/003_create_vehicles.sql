-- +goose Up
CREATE TABLE IF NOT EXISTS identity.vehicles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES identity.users(id) ON DELETE CASCADE,
    registration_number VARCHAR(20) NOT NULL,
    vehicle_type VARCHAR(30) NOT NULL,
    nickname VARCHAR(80),
    color VARCHAR(40),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, registration_number)
);

CREATE INDEX IF NOT EXISTS idx_identity_vehicles_user ON identity.vehicles(user_id);

-- +goose Down
DROP TABLE IF EXISTS identity.vehicles;
