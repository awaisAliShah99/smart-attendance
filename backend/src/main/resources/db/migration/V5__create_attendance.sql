CREATE TABLE attendance (
    id UUID PRIMARY KEY,
    session_id UUID NOT NULL REFERENCES class_sessions(id) ON DELETE RESTRICT,
    student_id UUID NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    marked_at TIMESTAMPTZ NOT NULL,
    distance_meters DOUBLE PRECISION NOT NULL,
    CONSTRAINT uq_attendance_session_student UNIQUE (session_id, student_id),
    CONSTRAINT ck_attendance_distance_non_negative CHECK (distance_meters >= 0)
);
CREATE INDEX idx_attendance_student_id ON attendance(student_id);
