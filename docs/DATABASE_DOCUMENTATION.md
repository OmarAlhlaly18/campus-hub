# Campus Hub – Database Documentation

## Entity-Relationship Diagram (ERD)

```mermaid
erDiagram
    ROLES ||--o{ USERS : "assigns"
    FACULTIES ||--o{ DEPARTMENTS : "contains"
    FACULTIES ||--o{ COURSES : "offers"
    FACULTIES ||--o{ ANNOUNCEMENTS : "scopes"
    USERS ||--o{ COURSES : "instructs"
    USERS ||--o{ ENROLLMENTS : "enrolls"
    COURSES ||--o{ ENROLLMENTS : "has"
    USERS ||--o{ ANNOUNCEMENTS : "authors"
    COURSES ||--o{ ANNOUNCEMENTS : "relates to"
    ANNOUNCEMENTS ||--o{ ANNOUNCEMENT_READ_STATUS : "tracks"
    USERS ||--o{ ANNOUNCEMENT_READ_STATUS : "reads"
    COURSES ||--o{ MATERIALS : "contains"
    USERS ||--o{ MATERIALS : "uploads"
    COURSES ||--o{ TIMETABLE_SLOTS : "scheduled in"
    USERS ||--o{ TIMETABLE_SLOTS : "teaches"
    USERS ||--o{ GRADES : "receives"
    COURSES ||--o{ GRADES : "evaluates"
    USERS ||--o{ EVENTS : "organizes"
    EVENTS ||--o{ EVENT_RSVPS : "receives"
    USERS ||--o{ EVENT_RSVPS : "submits"
    USERS ||--o{ NOTIFICATIONS : "receives"
    USERS ||--o{ REFRESH_TOKENS : "holds"
```

---

## Tables Summary (15 Tables)

1. **`roles`**: Stores `student`, `instructor`, and `admin` roles (`id`, `name`).
2. **`faculties`**: Academic faculties (`id`, `name`, `code`, `description`, `created_at`).
3. **`departments`**: Departments linked to `faculties` (`faculty_id` FK).
4. **`users`**: All user accounts with `email` (UNIQUE), `password_hash`, `full_name`, `role_id` FK, `student_id` (UNIQUE), `phone`, `avatar_url`, timestamps.
5. **`courses`**: University courses (`code` UNIQUE, `name`, `credit_hours`, `faculty_id` FK, `instructor_id` FK, `semester`, `year`).
6. **`enrollments`**: Many-to-many link between students and courses with `UNIQUE(student_id, course_id)` and `status` (`active`, `dropped`, `completed`).
7. **`announcements`**: University/faculty/course announcements with `priority` (`low`, `normal`, `high`, `urgent`).
8. **`announcement_read_status`**: Tracks per-user read status with `UNIQUE(announcement_id, user_id)`.
9. **`materials`**: Course files/links (`file_url`, `file_type`, `file_size`, `uploaded_by` FK).
10. **`timetable_slots`**: Weekly class schedule (`day_of_week` 0–6, `start_time`, `end_time`, `room`, `slot_type`).
11. **`grades`**: Student assessment grades (`grade`, `max_grade`, `graded_by` FK, `semester`, `academic_year`).
12. **`events`**: University events (`event_date`, `start_time`, `end_time`, `location`, `category`, `organizer_id` FK).
13. **`event_rsvps`**: User event responses (`going`, `not_going`) with `UNIQUE(event_id, user_id)` preventing duplicates.
14. **`notifications`**: In-app notifications for announcements and grades (`is_read` 0/1).
15. **`refresh_tokens`**: Optional refresh token storage with expiration.

SQL scripts:
- Schema: [schema.sql](../backend/database/schema.sql)
- Seed data: [seed.sql](../backend/database/seed.sql)
