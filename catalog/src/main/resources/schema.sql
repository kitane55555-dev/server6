CREATE TABLE IF NOT EXISTS course_variants (
    id BIGSERIAL PRIMARY KEY,
    course_id BIGINT NOT NULL,
    variant_name VARCHAR(255) NOT NULL,
    description TEXT,
    CONSTRAINT fk_course_variants_course
        FOREIGN KEY (course_id)
        REFERENCES courses(id)
        ON DELETE CASCADE
);

INSERT INTO course_variants (course_id, variant_name, description)
SELECT 2, 'Отзывы', 'Вариант лабораторной работы: отзывы и оценка курса'
WHERE NOT EXISTS (
    SELECT 1
    FROM course_variants
    WHERE course_id = 2
      AND variant_name = 'Отзывы'
);