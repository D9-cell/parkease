-- +goose Up
CREATE TABLE IF NOT EXISTS listing.pricing_rules (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    spot_id UUID NOT NULL REFERENCES listing.parking_spots(id) ON DELETE CASCADE,
    rule_type VARCHAR(40) NOT NULL,
    day_of_week SMALLINT,
    start_time TIME,
    end_time TIME,
    multiplier NUMERIC(6,2) NOT NULL DEFAULT 1,
    flat_override NUMERIC(8,2),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_listing_pricing_rules_spot ON listing.pricing_rules(spot_id);

-- +goose Down
DROP TABLE IF EXISTS listing.pricing_rules;
