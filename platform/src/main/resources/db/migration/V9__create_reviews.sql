CREATE TABLE reviews (
    id BIGSERIAL PRIMARY KEY,
    course_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    rating INTEGER NOT NULL,
    body TEXT NOT NULL,

    CONSTRAINT fk_review_course
        FOREIGN KEY (course_id) REFERENCES courses(id),

    CONSTRAINT fk_review_user
        FOREIGN KEY (user_id) REFERENCES users(id),

    CONSTRAINT chk_review_rating
        CHECK (rating BETWEEN 1 AND 5)
);
