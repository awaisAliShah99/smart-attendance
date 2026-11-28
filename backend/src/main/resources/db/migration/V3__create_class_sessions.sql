CREATE TABLE class_sessions (
    id UUID PRIMARY KEY,
    course_id UUID NOT NULL REFERENCES courses(id) ON DELETE RESTRICT,
    title VARCHAR(160) NOT NULL,
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ NOT NULL,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    radius_meters INTEGER NOT NULL,
    CONSTRAINT ck_class_sessions_title_not_blank CHECK (btrim(title) <> ''),
    CONSTRAINT ck_class_sessions_time_range CHECK (starts_at < ends_at),
    CONSTRAINT ck_class_sessions_latitude CHECK (latitude BETWEEN -90 AND 90),
    CONSTRAINT ck_class_sessions_longitude CHECK (longitude BETWEEN -180 AND 180),
    CONSTRAINT ck_class_sessions_radius CHECK (radius_meters BETWEEN 1 AND 1000)
);

CREATE INDEX idx_class_sessions_course_id ON class_sessions(course_id);
