-- +goose Up
CREATE TABLE IF NOT EXISTS listing.spot_availability (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    spot_id UUID NOT NULL REFERENCES listing.parking_spots(id) ON DELETE CASCADE,
    day_of_week SMALLINT NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS listing.spot_blocked_dates (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    spot_id UUID NOT NULL REFERENCES listing.parking_spots(id) ON DELETE CASCADE,
    blocked_from TIMESTAMPTZ NOT NULL,
    blocked_to TIMESTAMPTZ NOT NULL,
    reason VARCHAR(160),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_listing_availability_spot ON listing.spot_availability(spot_id);
CREATE INDEX IF NOT EXISTS idx_listing_blocked_dates_spot ON listing.spot_blocked_dates(spot_id);

-- +goose Down
DROP TABLE IF EXISTS listing.spot_blocked_dates;
DROP TABLE IF EXISTS listing.spot_availability;
