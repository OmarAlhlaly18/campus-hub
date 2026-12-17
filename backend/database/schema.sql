-- ============================================================
-- Campus Hub - Complete Database Schema
-- SQLite Database Creation Script
-- ============================================================

PRAGMA foreign_keys = ON;
PRAGMA journal_mode = WAL;

-- ============================================================
-- Table: roles
-- ============================================================
CREATE TABLE IF NOT EXISTS roles (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    name        TEXT NOT NULL UNIQUE
);

-- ============================================================
-- Table: faculties
-- ============================================================
CREATE TABLE IF NOT EXISTS faculties (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    name        TEXT NOT NULL,
    code        TEXT NOT NULL UNIQUE,
    description TEXT,
    created_at  TEXT NOT NULL DEFAULT (datetime('now'))
);

-- ============================================================
-- Table: departments
-- ============================================================
CREATE TABLE IF NOT EXISTS departments (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    name        TEXT NOT NULL,
    code        TEXT NOT NULL UNIQUE,
    faculty_id  INTEGER NOT NULL,
    created_at  TEXT NOT NULL DEFAULT (datetime('now')),
    FOREIGN KEY (faculty_id) REFERENCES faculties(id) ON DELETE CASCADE
);

-- ============================================================
-- Table: users
-- ============================================================
CREATE TABLE IF NOT EXISTS users (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    email         TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    full_name     TEXT NOT NULL,
    role_id       INTEGER NOT NULL,
    student_id    TEXT UNIQUE,
    phone         TEXT,
    avatar_url    TEXT,
    faculty_id    INTEGER,
    department_id INTEGER,
    created_at    TEXT NOT NULL DEFAULT (datetime('now')),
    updated_at    TEXT NOT NULL DEFAULT (datetime('now')),
    FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE RESTRICT,
    FOREIGN KEY (faculty_id) REFERENCES faculties(id) ON DELETE SET NULL,
    FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE SET NULL
);

-- ============================================================
-- Table: courses
-- ============================================================
CREATE TABLE IF NOT EXISTS courses (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    code          TEXT NOT NULL UNIQUE,
    name          TEXT NOT NULL,
    description   TEXT,
    credit_hours  INTEGER NOT NULL DEFAULT 3,
    faculty_id    INTEGER NOT NULL,
    instructor_id INTEGER NOT NULL,
    semester      TEXT NOT NULL CHECK (semester IN ('Fall', 'Spring', 'Summer')),
    year          INTEGER NOT NULL,
    created_at    TEXT NOT NULL DEFAULT (datetime('now')),
    updated_at    TEXT NOT NULL DEFAULT (datetime('now')),
    FOREIGN KEY (faculty_id)    REFERENCES faculties(id) ON DELETE CASCADE,
    FOREIGN KEY (instructor_id) REFERENCES users(id)     ON DELETE CASCADE
);

-- ============================================================
-- Table: enrollments
-- ============================================================
CREATE TABLE IF NOT EXISTS enrollments (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    student_id  INTEGER NOT NULL,
    course_id   INTEGER NOT NULL,
    section_id  INTEGER,
    status      TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active', 'dropped', 'completed')),
    enrolled_at TEXT NOT NULL DEFAULT (datetime('now')),
    UNIQUE (student_id, course_id),
    FOREIGN KEY (student_id) REFERENCES users(id)   ON DELETE CASCADE,
    FOREIGN KEY (course_id)  REFERENCES courses(id)  ON DELETE CASCADE
);

-- ============================================================
-- Table: course_sections (E1..E6 teaching groups for a course)
-- ============================================================
CREATE TABLE IF NOT EXISTS course_sections (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    course_id     INTEGER NOT NULL,
    group_code    TEXT NOT NULL,
    day_of_week   INTEGER NOT NULL DEFAULT 0,
    start_time    TEXT NOT NULL,
    end_time      TEXT NOT NULL,
    room          TEXT,
    instructor_id INTEGER,
    seats_total   INTEGER NOT NULL DEFAULT 30,
    created_at    TEXT NOT NULL DEFAULT (datetime('now')),
    UNIQUE (course_id, group_code),
    FOREIGN KEY (course_id)     REFERENCES courses(id) ON DELETE CASCADE,
    FOREIGN KEY (instructor_id) REFERENCES users(id)   ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_course_sections_course ON course_sections(course_id);

-- ============================================================
-- Table: announcements
-- ============================================================
CREATE TABLE IF NOT EXISTS announcements (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    title       TEXT NOT NULL,
    content     TEXT NOT NULL,
    author_id   INTEGER NOT NULL,
    course_id   INTEGER,
    faculty_id  INTEGER,
    priority    TEXT NOT NULL DEFAULT 'normal' CHECK (priority IN ('low', 'normal', 'high', 'urgent')),
    created_at  TEXT NOT NULL DEFAULT (datetime('now')),
    updated_at  TEXT NOT NULL DEFAULT (datetime('now')),
    FOREIGN KEY (author_id)  REFERENCES users(id)     ON DELETE CASCADE,
    FOREIGN KEY (course_id)  REFERENCES courses(id)    ON DELETE SET NULL,
    FOREIGN KEY (faculty_id) REFERENCES faculties(id)  ON DELETE SET NULL
);

-- ============================================================
-- Table: announcement_read_status
-- ============================================================
CREATE TABLE IF NOT EXISTS announcement_read_status (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    announcement_id INTEGER NOT NULL,
    user_id         INTEGER NOT NULL,
    read_at         TEXT NOT NULL DEFAULT (datetime('now')),
    UNIQUE (announcement_id, user_id),
    FOREIGN KEY (announcement_id) REFERENCES announcements(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id)         REFERENCES users(id)         ON DELETE CASCADE
);

-- ============================================================
-- Table: materials
-- ============================================================
CREATE TABLE IF NOT EXISTS materials (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    course_id   INTEGER NOT NULL,
    title       TEXT NOT NULL,
    description TEXT,
    file_url    TEXT NOT NULL,
    file_type   TEXT NOT NULL CHECK (file_type IN ('pdf', 'doc', 'docx', 'ppt', 'pptx', 'xls', 'xlsx', 'zip', 'video', 'image', 'other')),
    file_size   INTEGER NOT NULL DEFAULT 0,
    uploaded_by INTEGER NOT NULL,
    created_at  TEXT NOT NULL DEFAULT (datetime('now')),
    FOREIGN KEY (course_id)   REFERENCES courses(id) ON DELETE CASCADE,
    FOREIGN KEY (uploaded_by) REFERENCES users(id)    ON DELETE CASCADE
);

-- ============================================================
-- Table: timetable_slots
-- ============================================================
CREATE TABLE IF NOT EXISTS timetable_slots (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    course_id     INTEGER NOT NULL,
    instructor_id INTEGER NOT NULL,
    day_of_week   INTEGER NOT NULL CHECK (day_of_week BETWEEN 0 AND 6),
    start_time    TEXT NOT NULL,
    end_time      TEXT NOT NULL,
    room          TEXT NOT NULL,
    slot_type     TEXT NOT NULL DEFAULT 'lecture' CHECK (slot_type IN ('lecture', 'lab', 'tutorial', 'seminar')),
    created_at    TEXT NOT NULL DEFAULT (datetime('now')),
    FOREIGN KEY (course_id)     REFERENCES courses(id) ON DELETE CASCADE,
    FOREIGN KEY (instructor_id) REFERENCES users(id)   ON DELETE CASCADE
);

-- ============================================================
-- Table: grades
-- ============================================================
CREATE TABLE IF NOT EXISTS grades (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    student_id      INTEGER NOT NULL,
    course_id       INTEGER NOT NULL,
    assessment_name TEXT NOT NULL,
    grade           REAL NOT NULL,
    max_grade       REAL NOT NULL,
    graded_by       INTEGER NOT NULL,
    semester        TEXT NOT NULL CHECK (semester IN ('Fall', 'Spring', 'Summer')),
    academic_year   TEXT NOT NULL,
    created_at      TEXT NOT NULL DEFAULT (datetime('now')),
    updated_at      TEXT NOT NULL DEFAULT (datetime('now')),
    FOREIGN KEY (student_id) REFERENCES users(id)   ON DELETE CASCADE,
    FOREIGN KEY (course_id)  REFERENCES courses(id)  ON DELETE CASCADE,
    FOREIGN KEY (graded_by)  REFERENCES users(id)    ON DELETE CASCADE
);

-- ============================================================
-- Table: events
-- ============================================================
CREATE TABLE IF NOT EXISTS events (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    title        TEXT NOT NULL,
    description  TEXT,
    location     TEXT NOT NULL,
    event_date   TEXT NOT NULL,
    start_time   TEXT NOT NULL,
    end_time     TEXT NOT NULL,
    organizer_id INTEGER NOT NULL,
    category     TEXT NOT NULL CHECK (category IN ('academic', 'social', 'sports', 'cultural', 'workshop', 'career', 'other')),
    image_url    TEXT,
    created_at   TEXT NOT NULL DEFAULT (datetime('now')),
    updated_at   TEXT NOT NULL DEFAULT (datetime('now')),
    FOREIGN KEY (organizer_id) REFERENCES users(id) ON DELETE CASCADE
);

-- ============================================================
-- Table: event_rsvps
-- ============================================================
CREATE TABLE IF NOT EXISTS event_rsvps (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    event_id   INTEGER NOT NULL,
    user_id    INTEGER NOT NULL,
    status     TEXT NOT NULL CHECK (status IN ('going', 'not_going')),
    created_at TEXT NOT NULL DEFAULT (datetime('now')),
    updated_at TEXT NOT NULL DEFAULT (datetime('now')),
    UNIQUE (event_id, user_id),
    FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id)  REFERENCES users(id)  ON DELETE CASCADE
);

-- ============================================================
-- Table: notifications
-- ============================================================
CREATE TABLE IF NOT EXISTS notifications (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id      INTEGER NOT NULL,
    title        TEXT NOT NULL,
    message      TEXT NOT NULL,
    type         TEXT NOT NULL CHECK (type IN ('info', 'warning', 'success', 'error', 'announcement', 'grade', 'enrollment', 'event', 'material')),
    reference_id INTEGER,
    is_read      INTEGER NOT NULL DEFAULT 0 CHECK (is_read IN (0, 1)),
    created_at   TEXT NOT NULL DEFAULT (datetime('now')),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- ============================================================
-- Table: refresh_tokens
-- ============================================================
CREATE TABLE IF NOT EXISTS refresh_tokens (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id    INTEGER NOT NULL,
    token      TEXT NOT NULL UNIQUE,
    expires_at TEXT NOT NULL,
    created_at TEXT NOT NULL DEFAULT (datetime('now')),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- ============================================================
-- Indexes
-- ============================================================

-- departments
CREATE INDEX IF NOT EXISTS idx_departments_faculty_id ON departments(faculty_id);

-- users
CREATE INDEX IF NOT EXISTS idx_users_role_id    ON users(role_id);
CREATE INDEX IF NOT EXISTS idx_users_email      ON users(email);
CREATE INDEX IF NOT EXISTS idx_users_student_id ON users(student_id);

-- courses
CREATE INDEX IF NOT EXISTS idx_courses_faculty_id    ON courses(faculty_id);
CREATE INDEX IF NOT EXISTS idx_courses_instructor_id ON courses(instructor_id);
CREATE INDEX IF NOT EXISTS idx_courses_semester_year ON courses(semester, year);
CREATE INDEX IF NOT EXISTS idx_courses_code          ON courses(code);

-- enrollments
CREATE INDEX IF NOT EXISTS idx_enrollments_student_id ON enrollments(student_id);
CREATE INDEX IF NOT EXISTS idx_enrollments_course_id  ON enrollments(course_id);
CREATE INDEX IF NOT EXISTS idx_enrollments_status     ON enrollments(status);

-- announcements
CREATE INDEX IF NOT EXISTS idx_announcements_author_id  ON announcements(author_id);
CREATE INDEX IF NOT EXISTS idx_announcements_course_id  ON announcements(course_id);
CREATE INDEX IF NOT EXISTS idx_announcements_faculty_id ON announcements(faculty_id);
CREATE INDEX IF NOT EXISTS idx_announcements_priority   ON announcements(priority);
CREATE INDEX IF NOT EXISTS idx_announcements_created_at ON announcements(created_at);

-- announcement_read_status
CREATE INDEX IF NOT EXISTS idx_announcement_read_announcement_id ON announcement_read_status(announcement_id);
CREATE INDEX IF NOT EXISTS idx_announcement_read_user_id         ON announcement_read_status(user_id);

-- materials
CREATE INDEX IF NOT EXISTS idx_materials_course_id   ON materials(course_id);
CREATE INDEX IF NOT EXISTS idx_materials_uploaded_by ON materials(uploaded_by);

-- timetable_slots
CREATE INDEX IF NOT EXISTS idx_timetable_course_id     ON timetable_slots(course_id);
CREATE INDEX IF NOT EXISTS idx_timetable_instructor_id ON timetable_slots(instructor_id);
CREATE INDEX IF NOT EXISTS idx_timetable_day_of_week   ON timetable_slots(day_of_week);

-- grades
CREATE INDEX IF NOT EXISTS idx_grades_student_id ON grades(student_id);
CREATE INDEX IF NOT EXISTS idx_grades_course_id  ON grades(course_id);
CREATE INDEX IF NOT EXISTS idx_grades_graded_by  ON grades(graded_by);
CREATE INDEX IF NOT EXISTS idx_grades_semester   ON grades(semester, academic_year);

-- events
CREATE INDEX IF NOT EXISTS idx_events_organizer_id ON events(organizer_id);
CREATE INDEX IF NOT EXISTS idx_events_event_date   ON events(event_date);
CREATE INDEX IF NOT EXISTS idx_events_category     ON events(category);

-- event_rsvps
CREATE INDEX IF NOT EXISTS idx_event_rsvps_event_id ON event_rsvps(event_id);
CREATE INDEX IF NOT EXISTS idx_event_rsvps_user_id  ON event_rsvps(user_id);

-- notifications
CREATE INDEX IF NOT EXISTS idx_notifications_user_id    ON notifications(user_id);
CREATE INDEX IF NOT EXISTS idx_notifications_is_read    ON notifications(is_read);
CREATE INDEX IF NOT EXISTS idx_notifications_type       ON notifications(type);
CREATE INDEX IF NOT EXISTS idx_notifications_created_at ON notifications(created_at);

-- ============================================================
-- Table: chat_messages (AI Student Assistant history)
-- ============================================================
CREATE TABLE IF NOT EXISTS chat_messages (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id    INTEGER NOT NULL,
    sender     TEXT NOT NULL CHECK (sender IN ('user', 'assistant')),
    message    TEXT NOT NULL,
    created_at TEXT NOT NULL DEFAULT (datetime('now')),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- refresh_tokens
CREATE INDEX IF NOT EXISTS idx_refresh_tokens_user_id    ON refresh_tokens(user_id);
CREATE INDEX IF NOT EXISTS idx_refresh_tokens_token      ON refresh_tokens(token);
CREATE INDEX IF NOT EXISTS idx_refresh_tokens_expires_at ON refresh_tokens(expires_at);

-- chat_messages
CREATE INDEX IF NOT EXISTS idx_chat_messages_user_id     ON chat_messages(user_id);
CREATE INDEX IF NOT EXISTS idx_chat_messages_created_at  ON chat_messages(created_at);

CREATE TABLE IF NOT EXISTS exams (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    course_id  INTEGER NOT NULL,
    title      TEXT NOT NULL,
    exam_date  TEXT NOT NULL,
    start_time TEXT NOT NULL,
    end_time   TEXT,
    room       TEXT,
    exam_type  TEXT NOT NULL DEFAULT 'final',
    created_at TEXT NOT NULL DEFAULT (datetime('now')),
    FOREIGN KEY (course_id) REFERENCES courses(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_exams_course ON exams(course_id);