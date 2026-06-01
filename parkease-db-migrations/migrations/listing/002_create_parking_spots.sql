-- +goose Up
CREATE TABLE IF NOT EXISTS listing.parking_spots (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id UUID NOT NULL,
    sub_area_id UUID NOT NULL REFERENCES listing.sub_areas(id),
    title VARCHAR(200) NOT NULL,
    description TEXT,
    address TEXT NOT NULL,
    coordinates GEOGRAPHY(POINT, 4326) NOT NULL,
    vehicle_types TEXT[] NOT NULL,
    amenities TEXT[],
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    base_price_per_hour NUMERIC(8,2) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_listing_spots_coordinates ON listing.parking_spots USING GIST(coordinates);
CREATE INDEX IF NOT EXISTS idx_listing_spots_status ON listing.parking_spots(status);
CREATE INDEX IF NOT EXISTS idx_listing_spots_sub_area ON listing.parking_spots(sub_area_id);

-- +goose Down
DROP TABLE IF EXISTS listing.parking_spots;
