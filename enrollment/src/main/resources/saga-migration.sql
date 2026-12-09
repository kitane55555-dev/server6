ALTER TABLE outbox
    ADD COLUMN IF NOT EXISTS routing_key VARCHAR(255);

UPDATE outbox
SET routing_key = 'enrollment.created'
WHERE routing_key IS NULL;

ALTER TABLE outbox
    ALTER COLUMN routing_key SET DEFAULT 'enrollment.created';

CREATE TABLE IF NOT EXISTS paid_enrollment_sagas (
    id UUID PRIMARY KEY,
    enrollment_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    amount NUMERIC(12,2) NOT NULL,
    state VARCHAR(30) NOT NULL,
    idempotency_key VARCHAR(255) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS paid_enrollment_transitions (
    id BIGSERIAL PRIMARY KEY,
    saga_id UUID NOT NULL,
    from_state VARCHAR(30),
    to_state VARCHAR(30) NOT NULL,
    reason VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_paid_sagas_enrollment
    ON paid_enrollment_sagas(enrollment_id);

CREATE INDEX IF NOT EXISTS idx_paid_transitions_saga
    ON paid_enrollment_transitions(saga_id);

CREATE TABLE IF NOT EXISTS paid_enrollment_messages (
    id BIGSERIAL PRIMARY KEY,
    message_id UUID NOT NULL UNIQUE,
    saga_id UUID NOT NULL,
    message_type VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_paid_enrollment_messages_saga_id
    ON paid_enrollment_messages(saga_id);

