-- +goose Up
ALTER TABLE booking.bookings
    ADD CONSTRAINT booking_no_overlaps
    EXCLUDE USING GIST (
        spot_id WITH =,
        booking_range WITH &&
    ) WHERE (status NOT IN ('CANCELLED', 'TIMED_OUT'));

-- +goose Down
ALTER TABLE booking.bookings
    DROP CONSTRAINT IF EXISTS booking_no_overlaps;
