
CREATE TABLE IF NOT EXISTS enrollments (
    id BIGSERIAL PRIMARY KEY,
    course_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    idempotency_key VARCHAR(255) NOT NULL UNIQUE,
    event_id UUID NOT NULL DEFAULT gen_random_uuid(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE enrollments
    ADD COLUMN IF NOT EXISTS event_id UUID;

UPDATE enrollments
SET event_id = gen_random_uuid()
WHERE event_id IS NULL;

ALTER TABLE enrollments
    ALTER COLUMN event_id SET DEFAULT gen_random_uuid();

ALTER TABLE enrollments
    ALTER COLUMN event_id SET NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS ux_enrollments_event_id
    ON enrollments(event_id);

CREATE TABLE IF NOT EXISTS outbox (
    id BIGSERIAL PRIMARY KEY,
    event_id UUID NOT NULL UNIQUE,
    aggregate_type VARCHAR(100) NOT NULL,
    aggregate_id BIGINT NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    payload TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    attempts INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMPTZ,
    last_error TEXT
);

ALTER TABLE outbox
    ADD COLUMN IF NOT EXISTS locked_by VARCHAR(100);

ALTER TABLE outbox
    ADD COLUMN IF NOT EXISTS locked_until TIMESTAMPTZ;

ALTER TABLE outbox
    ADD COLUMN IF NOT EXISTS claim_token UUID;

CREATE INDEX IF NOT EXISTS idx_outbox_status_created_at
    ON outbox(status, created_at);

CREATE INDEX IF NOT EXISTS idx_outbox_locked_until
    ON outbox(locked_until);
