CREATE TABLE lessons (
    id BIGSERIAL PRIMARY KEY,
    course_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    content TEXT NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT fk_lesson_course
        FOREIGN KEY (course_id) REFERENCES courses(id)
);
