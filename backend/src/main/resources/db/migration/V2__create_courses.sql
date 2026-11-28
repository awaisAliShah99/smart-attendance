CREATE TABLE courses (
    id UUID PRIMARY KEY,
    code VARCHAR(32) NOT NULL UNIQUE,
    name VARCHAR(160) NOT NULL,
    teacher_id UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT ck_courses_code_not_blank CHECK (btrim(code) <> ''),
    CONSTRAINT ck_courses_name_not_blank CHECK (btrim(name) <> '')
);

CREATE INDEX idx_courses_teacher_id ON courses(teacher_id);
