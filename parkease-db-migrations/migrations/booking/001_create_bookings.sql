-- +goose Up
CREATE SCHEMA IF NOT EXISTS booking;
CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE IF NOT EXISTS booking.bookings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    spot_id UUID NOT NULL,
    driver_id UUID NOT NULL,
    vehicle_id UUID NOT NULL,
    status VARCHAR(20) NOT NULL,
    booking_range TSTZRANGE NOT NULL,
    locked_price NUMERIC(10,2) NOT NULL,
    platform_fee NUMERIC(10,2),
    idempotency_key UUID UNIQUE NOT NULL,
    actual_checkin_at TIMESTAMPTZ,
    actual_checkout_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS booking.idempotency_keys (
    key UUID PRIMARY KEY,
    response_body JSONB NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_bookings_spot_id ON booking.bookings(spot_id);
CREATE INDEX IF NOT EXISTS idx_bookings_driver_id ON booking.bookings(driver_id);
CREATE INDEX IF NOT EXISTS idx_bookings_status ON booking.bookings(status);

-- +goose Down
DROP TABLE IF EXISTS booking.idempotency_keys;
DROP TABLE IF EXISTS booking.bookings;
