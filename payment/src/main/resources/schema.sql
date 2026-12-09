CREATE TABLE IF NOT EXISTS payment_commands (
    id BIGSERIAL PRIMARY KEY,
    command_id UUID NOT NULL UNIQUE,
    saga_id UUID NOT NULL,
    enrollment_id BIGINT NOT NULL,
    amount NUMERIC(19,2) NOT NULL,
    mode VARCHAR(30) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_payment_commands_saga_id
    ON payment_commands(saga_id);

CREATE TABLE IF NOT EXISTS payment_refunds (
    id BIGSERIAL PRIMARY KEY,
    refund_command_id UUID NOT NULL UNIQUE,
    original_command_id UUID NOT NULL,
    saga_id UUID NOT NULL,
    enrollment_id BIGINT NOT NULL,
    amount NUMERIC(19,2) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_payment_refunds_saga_id
    ON payment_refunds(saga_id);