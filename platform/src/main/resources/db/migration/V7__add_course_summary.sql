ALTER TABLE courses
ADD COLUMN summary TEXT;

UPDATE courses
SET summary = description;