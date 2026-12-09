
-- Синхронизируем записи, которые могли быть изменены старой версией
UPDATE courses
SET summary = description
WHERE description IS NOT NULL
  AND summary IS DISTINCT FROM description;

-- Функция синхронизации старого и нового полей
CREATE OR REPLACE FUNCTION sync_course_description_summary()
RETURNS TRIGGER AS $$
BEGIN
    IF TG_OP = 'INSERT' THEN
        IF NEW.summary IS NULL OR NEW.summary = '' THEN
            NEW.summary := NEW.description;
        ELSIF NEW.description IS NULL OR NEW.description = '' THEN
            NEW.description := NEW.summary;
        ELSIF NEW.summary IS DISTINCT FROM NEW.description THEN
            NEW.description := NEW.summary;
        END IF;
    ELSE
        IF NEW.description IS DISTINCT FROM OLD.description
           AND NEW.summary IS NOT DISTINCT FROM OLD.summary THEN
            -- Старая версия изменила description
            NEW.summary := NEW.description;

        ELSIF NEW.summary IS DISTINCT FROM OLD.summary
           AND NEW.description IS NOT DISTINCT FROM OLD.description THEN
            -- Новая версия изменила summary
            NEW.description := NEW.summary;

        ELSIF NEW.summary IS DISTINCT FROM OLD.summary
           AND NEW.description IS DISTINCT FROM OLD.description THEN
            -- Изменены оба поля: summary считается основным
            NEW.description := NEW.summary;
        END IF;
    END IF;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_sync_course_description_summary
BEFORE INSERT OR UPDATE ON courses
FOR EACH ROW
EXECUTE FUNCTION sync_course_description_summary();