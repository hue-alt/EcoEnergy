CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE chargers (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code VARCHAR(32) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    location VARCHAR(160) NOT NULL,
    power_kw INT NOT NULL CHECK (power_kw > 0),
    connector_type VARCHAR(40) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE bookings (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    charger_id BIGINT NOT NULL REFERENCES chargers(id),
    driver_name VARCHAR(100) NOT NULL,
    start_time TIMESTAMPTZ NOT NULL,
    end_time TIMESTAMPTZ NOT NULL,
    duration_hours INT NOT NULL CHECK (duration_hours BETWEEN 1 AND 6),
    status VARCHAR(20) NOT NULL CHECK (status IN ('ACTIVE', 'CANCELLED')),
    estimated_clean_perc NUMERIC(5,2),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (end_time > start_time),
    CONSTRAINT no_overlapping_active_bookings EXCLUDE USING GIST (
        charger_id WITH =,
        tstzrange(start_time, end_time, '[)') WITH &&
    ) WHERE (status = 'ACTIVE')
);
