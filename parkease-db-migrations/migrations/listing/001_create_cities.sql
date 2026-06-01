-- +goose Up
CREATE SCHEMA IF NOT EXISTS listing;
CREATE EXTENSION IF NOT EXISTS postgis;

CREATE TABLE IF NOT EXISTS listing.cities (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(120) NOT NULL,
    state_name VARCHAR(120) NOT NULL,
    country_code CHAR(2) NOT NULL DEFAULT 'IN',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS listing.sub_areas (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    city_id UUID NOT NULL REFERENCES listing.cities(id) ON DELETE CASCADE,
    name VARCHAR(120) NOT NULL,
    latitude NUMERIC(9,6),
    longitude NUMERIC(9,6),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (city_id, name)
);

CREATE INDEX IF NOT EXISTS idx_listing_sub_areas_city ON listing.sub_areas(city_id);

-- +goose Down
DROP TABLE IF EXISTS listing.sub_areas;
DROP TABLE IF EXISTS listing.cities;
