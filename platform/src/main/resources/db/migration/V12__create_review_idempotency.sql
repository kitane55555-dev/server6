CREATE TABLE review_idempotency (
    id BIGSERIAL PRIMARY KEY,
    idempotency_key VARCHAR(255) NOT NULL,
    review_id BIGINT NOT NULL,

    CONSTRAINT uk_review_idempotency_key
        UNIQUE (idempotency_key),

    CONSTRAINT fk_review_idempotency_review
        FOREIGN KEY (review_id) REFERENCES reviews(id)
);