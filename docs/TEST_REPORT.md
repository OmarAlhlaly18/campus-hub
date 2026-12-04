# Campus Hub – Test Plan & Verification Report

## Test Cases Matrix

| ID | Module | Test Case | Expected Result |
| --- | --- | --- | --- |
| TC-01 | Authentication | Register new student with valid email & password >= 6 chars | Account created, JWT returned, navigated to Home |
| TC-02 | Authentication | Register with `role: "admin"` on public `/auth/register` | Rejected with HTTP `403 Forbidden` |
| TC-03 | Authentication | Login with seeded credentials (`john.doe@campushub.edu` / `password123`) | HTTP `200`, JWT saved in DataStore, Home Dashboard loads |
| TC-04 | RBAC | Student calls `POST /api/grades` or `GET /api/admin/stats` | Rejected with HTTP `403 Forbidden` |
| TC-05 | Announcements | Instructor creates announcement for assigned course | HTTP `201`, announcement appears in feed, enrolled students receive notification |
| TC-06 | Announcements | Student opens announcement details | Details displayed, `POST /announcements/:id/read` marks it as read |
| TC-07 | Timetable | Student opens Timetable while online | Slots fetched from `/api/timetable` and cached in Room `timetable_slots` |
| TC-08 | Offline Cache | Student opens Timetable with backend offline / airplane mode | Cached slots displayed from Room with yellow "Offline mode" banner |
| TC-09 | Courses | Student searches "CS101" in My Courses / Search | Matching course(s) returned |
| TC-10 | Materials | Instructor adds material to assigned course; Student opens it | Material listed and opens/downloads cleanly |
| TC-11 | Grades | Instructor enters grade `88 / 100` for enrolled student | HTTP `201`, student sees grade in My Grades |
| TC-12 | Grades | Instructor attempts to grade course they do not teach | Rejected with HTTP `403 Forbidden` |
| TC-13 | Events & RSVP | Student taps "Going" twice on the same event | Upsert updates existing RSVP row without duplicate error |
| TC-14 | Admin | Admin views `/admin/stats`, creates a user, creates a course, enrolls student | All operations succeed and persist in SQLite |
