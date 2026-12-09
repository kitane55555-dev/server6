CREATE TABLE IF NOT EXISTS catalog_seat_reservations (
    id BIGSERIAL PRIMARY KEY,
    reservation_id UUID NOT NULL UNIQUE,
    command_id UUID NOT NULL UNIQUE,
    saga_id UUID NOT NULL,
    enrollment_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_catalog_reservations_saga_id
    ON catalog_seat_reservations(saga_id);

CREATE INDEX IF NOT EXISTS idx_catalog_reservations_course_id
    ON catalog_seat_reservations(course_id);

CREATE TABLE IF NOT EXISTS catalog_processed_commands (
    id BIGSERIAL PRIMARY KEY,
    command_id UUID NOT NULL UNIQUE,
    command_type VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
