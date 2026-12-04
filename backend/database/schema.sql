-- ============================================================
-- Campus Hub - Complete Database Schema
-- SQLite Database Creation Script
-- ============================================================

PRAGMA foreign_keys = ON;
PRAGMA journal_mode = WAL;

-- ============================================================
-- Drop existing tables (in reverse dependency order)
-- ============================================================
DROP TABLE IF EXISTS refresh_tokens;
DROP TABLE IF EXISTS notifications;
DROP TABLE IF EXISTS event_rsvps;
DROP TABLE IF EXISTS events;
DROP TABLE IF EXISTS grades;
DROP TABLE IF EXISTS timetable_slots;
DROP TABLE IF EXISTS materials;
DROP TABLE IF EXISTS announcement_read_status;
DROP TABLE IF EXISTS announcements;
DROP TABLE IF EXISTS enrollments;
DROP TABLE IF EXISTS courses;
DROP TABLE IF EXISTS users;
DROP TABLE IF EXISTS departments;
DROP TABLE IF EXISTS faculties;
DROP TABLE IF EXISTS roles;

-- ============================================================
-- Table: roles
-- ============================================================
CREATE TABLE roles (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    name        TEXT NOT NULL UNIQUE
);

-- ============================================================
-- Table: faculties
-- ============================================================
CREATE TABLE faculties (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    name        TEXT NOT NULL,
    code        TEXT NOT NULL UNIQUE,
    description TEXT,
    created_at  TEXT NOT NULL DEFAULT (datetime('now'))
);

-- ============================================================
-- Table: departments
-- ============================================================
CREATE TABLE departments (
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
CREATE TABLE users (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    email         TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    full_name     TEXT NOT NULL,
    role_id       INTEGER NOT NULL,
    student_id    TEXT UNIQUE,
    phone         TEXT,
    avatar_url    TEXT,
    created_at    TEXT NOT NULL DEFAULT (datetime('now')),
    updated_at    TEXT NOT NULL DEFAULT (datetime('now')),
    FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE RESTRICT
);

-- ============================================================
-- Table: courses
-- ============================================================
CREATE TABLE courses (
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
CREATE TABLE enrollments (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    student_id  INTEGER NOT NULL,
    course_id   INTEGER NOT NULL,
    status      TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active', 'dropped', 'completed')),
    enrolled_at TEXT NOT NULL DEFAULT (datetime('now')),
    UNIQUE (student_id, course_id),
    FOREIGN KEY (student_id) REFERENCES users(id)   ON DELETE CASCADE,
    FOREIGN KEY (course_id)  REFERENCES courses(id)  ON DELETE CASCADE
);

-- ============================================================
-- Table: announcements
-- ============================================================
CREATE TABLE announcements (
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
CREATE TABLE announcement_read_status (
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
CREATE TABLE materials (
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
CREATE TABLE timetable_slots (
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
CREATE TABLE grades (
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
CREATE TABLE events (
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
CREATE TABLE event_rsvps (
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
CREATE TABLE notifications (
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
CREATE TABLE refresh_tokens (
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
CREATE INDEX idx_departments_faculty_id ON departments(faculty_id);

-- users
CREATE INDEX idx_users_role_id    ON users(role_id);
CREATE INDEX idx_users_email      ON users(email);
CREATE INDEX idx_users_student_id ON users(student_id);

-- courses
CREATE INDEX idx_courses_faculty_id    ON courses(faculty_id);
CREATE INDEX idx_courses_instructor_id ON courses(instructor_id);
CREATE INDEX idx_courses_semester_year ON courses(semester, year);
CREATE INDEX idx_courses_code          ON courses(code);

-- enrollments
CREATE INDEX idx_enrollments_student_id ON enrollments(student_id);
CREATE INDEX idx_enrollments_course_id  ON enrollments(course_id);
CREATE INDEX idx_enrollments_status     ON enrollments(status);

-- announcements
CREATE INDEX idx_announcements_author_id  ON announcements(author_id);
CREATE INDEX idx_announcements_course_id  ON announcements(course_id);
CREATE INDEX idx_announcements_faculty_id ON announcements(faculty_id);
CREATE INDEX idx_announcements_priority   ON announcements(priority);
CREATE INDEX idx_announcements_created_at ON announcements(created_at);

-- announcement_read_status
CREATE INDEX idx_announcement_read_announcement_id ON announcement_read_status(announcement_id);
CREATE INDEX idx_announcement_read_user_id         ON announcement_read_status(user_id);

-- materials
CREATE INDEX idx_materials_course_id   ON materials(course_id);
CREATE INDEX idx_materials_uploaded_by ON materials(uploaded_by);

-- timetable_slots
CREATE INDEX idx_timetable_course_id     ON timetable_slots(course_id);
CREATE INDEX idx_timetable_instructor_id ON timetable_slots(instructor_id);
CREATE INDEX idx_timetable_day_of_week   ON timetable_slots(day_of_week);

-- grades
CREATE INDEX idx_grades_student_id ON grades(student_id);
CREATE INDEX idx_grades_course_id  ON grades(course_id);
CREATE INDEX idx_grades_graded_by  ON grades(graded_by);
CREATE INDEX idx_grades_semester   ON grades(semester, academic_year);

-- events
CREATE INDEX idx_events_organizer_id ON events(organizer_id);
CREATE INDEX idx_events_event_date   ON events(event_date);
CREATE INDEX idx_events_category     ON events(category);

-- event_rsvps
CREATE INDEX idx_event_rsvps_event_id ON event_rsvps(event_id);
CREATE INDEX idx_event_rsvps_user_id  ON event_rsvps(user_id);

-- notifications
CREATE INDEX idx_notifications_user_id    ON notifications(user_id);
CREATE INDEX idx_notifications_is_read    ON notifications(is_read);
CREATE INDEX idx_notifications_type       ON notifications(type);
CREATE INDEX idx_notifications_created_at ON notifications(created_at);

-- refresh_tokens
CREATE INDEX idx_refresh_tokens_user_id    ON refresh_tokens(user_id);
CREATE INDEX idx_refresh_tokens_token      ON refresh_tokens(token);
CREATE INDEX idx_refresh_tokens_expires_at ON refresh_tokens(expires_at);
