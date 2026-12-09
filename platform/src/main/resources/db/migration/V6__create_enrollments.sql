CREATE TABLE enrollments (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',

    CONSTRAINT fk_enrollments_user
        FOREIGN KEY (user_id) REFERENCES users(id),

    CONSTRAINT fk_enrollments_course
        FOREIGN KEY (course_id) REFERENCES courses(id),

    CONSTRAINT uk_enrollments_user_course
        UNIQUE (user_id, course_id),

    CONSTRAINT chk_enrollments_status
        CHECK (status IN ('ACTIVE', 'CANCELLED'))
);