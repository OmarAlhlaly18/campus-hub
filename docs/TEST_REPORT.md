# Campus Hub – Test Report

**Project:** CS303 – Mobile Application Programming (2026–2027), Project 1 – Campus Hub  
**Test type:** Automated backend API integration tests  
**Date of run:** 17 December 2026  
**Environment:** Node.js 22.24.0 · Express 4 · better-sqlite3 (SQLite 3)

---

## 1. Summary

75 automated tests were executed against the REST API. Each run starts from a throwaway database (`backend/database/test.db`) that is created and seeded on the fly, so the results do not depend on any local data.

**Result: 75 / 75 passed, 0 failed.**

| Module | Tests | Passed | Failed |
| --- | --- | --- | --- |
| Auth, users & RBAC | 17 | 17 | 0 |
| Courses & Timetable | 5 | 5 | 0 |
| Announcements | 7 | 7 | 0 |
| Materials | 4 | 4 | 0 |
| Grades | 7 | 7 | 0 |
| Events & RSVP | 7 | 7 | 0 |
| Exams | 4 | 4 | 0 |
| Course registration & sections | 5 | 5 | 0 |
| Admin | 5 | 5 | 0 |
| Notifications | 2 | 2 | 0 |
| Campus AI chatbot | 6 | 6 | 0 |
| Security & misc | 2 | 2 | 0 |
| Faculty scoping | 4 | 4 | 0 |
| **Total** | **75** | **75** | **0** |

---

## 2. What was tested

The suite exercises the API the same way the Android client does: it logs in over HTTP, sends the JWT in the `Authorization` header, and checks both the HTTP status code and the response body. It covers all three roles (student, instructor, admin), every route group in the backend, and the access-control rules that must reject the wrong role.

- **Authentication:** login success and failure, a wrong password, an unknown email, `401` with no token and with a tampered token, and the `403` that closes public registration.
- **Role-based access control:** every write endpoint is called with a role that must be refused (a student creating announcements, events, exams, grades, users, admin stats) and the `403` is verified.
- **CRUD for every entity:** announcements, materials, grades, events, exams, courses, users, enrollments, notifications — create, read, update, delete, plus validation errors (`400`) and duplicates (`409`).
- **Course registration rules:** the 18 credit-hour cap is returned by the API, self-registration succeeds, a second registration for the same course is rejected with `409`, and a student only ever sees their own enrollments.
- **Exam schedule:** students read their exams, filtering by course works, and only staff can create exams.
- **Faculty scoping:** a student in the Engineering faculty receives only Engineering courses, and a Computer-Science-only announcement never reaches them; the faculty/department list endpoint is covered.
- **Campus AI chatbot:** the assistant answers exam, grades and timetable questions from the student's own data, stores the conversation, and clears it on request.
- **Security:** uploaded files are not exposed as static assets, and downloading a material without a token is refused.

---

## 3. Detailed results

| # | Test case | Expected | Actual | Result |
| --- | --- | --- | --- | --- |
| 1 | GET /health returns ok | 200 | 200 | Pass |
| 2 | Public registration is disabled | 403 | 403 | Pass |
| 3 | Login with wrong password is rejected | 401 | 401 | Pass |
| 4 | Login with unknown email is rejected | 401 | 401 | Pass |
| 5 | Admin login succeeds | 200 | 200 | Pass |
| 6 | GET /users/me without a token is 401 | 401 | 401 | Pass |
| 7 | GET /users/me with a bad token is 401 | 401 | 401 | Pass |
| 8 | GET /users/me returns the admin profile | 200 | 200 | Pass |
| 9 | Admin creates a student account | 201 | 201 | Pass |
| 10 | Creating a duplicate email is rejected | 409 | 409 | Pass |
| 11 | Creating a user without required fields is 400 | 400 | 400 | Pass |
| 12 | New student can log in | 200 | 200 | Pass |
| 13 | A student cannot create users | 403 | 403 | Pass |
| 14 | Student updates their own profile | 200 | 200 | Pass |
| 15 | Changing password with a wrong current password fails | 400 | 400 | Pass |
| 16 | Changing password with the correct current password works | 200 | 200 | Pass |
| 17 | Login with the new password works | 200 | 200 | Pass |
| 18 | GET /courses lists courses | 200 | 200 | Pass |
| 19 | GET /courses/mine returns the student courses | 200 | 200 | Pass |
| 20 | GET a missing course returns 404 | 404 | 404 | Pass |
| 21 | GET /courses/:id returns course details | 200 | 200 | Pass |
| 22 | GET /timetable returns slots | 200 | 200 | Pass |
| 23 | Admin creates an announcement | 201 | 201 | Pass |
| 24 | GET /announcements lists announcements | 200 | 200 | Pass |
| 25 | GET one announcement | 200 | 200 | Pass |
| 26 | A student cannot create an announcement | 403 | 403 | Pass |
| 27 | Admin updates the announcement | 200 | 200 | Pass |
| 28 | Marking an announcement as read works | 200 | 200 | Pass |
| 29 | Admin deletes the announcement | 200 | 200 | Pass |
| 30 | Admin adds a material link | 201 | 201 | Pass |
| 31 | GET /materials for a course | 200 | 200 | Pass |
| 32 | Downloading a material without a token is 401 | 401 | 401 | Pass |
| 33 | Admin deletes the material | 200 | 200 | Pass |
| 34 | Admin enrols the student in the course | 200/201 | 201 | Pass |
| 35 | Admin records a grade | 201 | 201 | Pass |
| 36 | A grade above max_grade is rejected | 400 | 400 | Pass |
| 37 | Student reads their own grades | 200 | 200 | Pass |
| 38 | Admin updates the grade | 200 | 200 | Pass |
| 39 | A student cannot delete a grade | 403 | 403 | Pass |
| 40 | Admin deletes the grade | 200 | 200 | Pass |
| 41 | Admin creates an event | 201 | 201 | Pass |
| 42 | A student cannot create an event | 403 | 403 | Pass |
| 43 | Student RSVPs to the event | 200/201 | 200 | Pass |
| 44 | A second RSVP updates the same record (no duplicate) | 200 | 200 | Pass |
| 45 | A student cannot read the RSVP list | 403 | 403 | Pass |
| 46 | The organizer can read the RSVP list | 200 | 200 | Pass |
| 47 | Admin deletes the event | 200 | 200 | Pass |
| 48 | Student reads the exam schedule | 200 | 200 | Pass |
| 49 | A student cannot create an exam | 403 | 403 | Pass |
| 50 | Admin creates an exam | 201 | 201 | Pass |
| 51 | Exams can be filtered by course | 200 | 200 | Pass |
| 52 | GET /enrollments/available returns the 18-hour cap | 200 | 200 | Pass |
| 53 | Student self-registers for a course | 200/201 | 201 | Pass |
| 54 | Registering twice for the same course is rejected | 409 | 409 | Pass |
| 55 | A student lists only their own enrollments | 200 | 200 | Pass |
| 56 | Admin lists all enrollments | 200 | 200 | Pass |
| 57 | GET /admin/stats returns counters | 200 | 200 | Pass |
| 58 | A student cannot read admin stats | 403 | 403 | Pass |
| 59 | Admin creates a course | 201 | 201 | Pass |
| 60 | Admin updates the course | 200 | 200 | Pass |
| 61 | Admin deletes the course | 200 | 200 | Pass |
| 62 | GET /notifications returns the list | 200 | 200 | Pass |
| 63 | Mark all notifications as read | 200 | 200 | Pass |
| 64 | Chatbot answers an exam question | 201 | 201 | Pass |
| 65 | Chatbot answers a grades question | 201 | 201 | Pass |
| 66 | Chatbot answers a timetable question | 201 | 201 | Pass |
| 67 | Chat history is stored | 200 | 200 | Pass |
| 68 | Chat history can be cleared | 200 | 200 | Pass |
| 69 | Cleared history is empty | 200 | 200 | Pass |
| 70 | Uploaded files are not exposed as static assets | 404 | 404 | Pass |
| 71 | An unknown API route returns 404 | 404 | 404 | Pass |
| 72 | GET /faculties lists faculties with departments | 200 | 200 | Pass |
| 73 | Admin creates a student in the Engineering faculty | 201 | 201 | Pass |
| 74 | An Engineering student only sees Engineering courses | 200 | 200 | Pass |
| 75 | An Engineering student cannot see a CS-only announcement | 200 | 200 | Pass |

---

## 4. Defects found and fixed during testing

Testing on a **fresh** database, which is what a marker or a teammate gets after `git clone`, exposed issues that never appeared on the development machine because the tables there had been added by hand:

### 4.1 `course_sections` table missing from `schema.sql`

`GET /api/enrollments/available` returned **500 Internal Server Error** on a fresh database:

```
Error loading available courses: SqliteError: no such table: course_sections
```

The course-registration screen was therefore broken for anyone who cloned the repository. **Fixed:** the `course_sections` table, its index, and the `enrollments.section_id` column are now created by `database/schema.sql`.

### 4.2 Seeded demo passwords did not match the documented password

The bcrypt hashes in `database/seed.sql` did not verify against `password123`, the password the README documents for every demo account, so all six seeded accounts (`admin@campushub.edu`, `dr.smith@campushub.edu`, `john.doe@campushub.edu`, …) failed to log in. **Fixed:** `seed.sql` now carries a verified bcrypt hash of `password123`.

### 4.3 RSVP on an already-RSVP'd event

`POST /api/events/:id/rsvp` is an **upsert**: a second RSVP from the same user updates the existing row instead of creating a duplicate. That is the correct behaviour (one row per user per event), and the test now asserts that only one RSVP record exists after two calls.

---

## 5. How to run the suite

```bash
cd backend
npm install      # first time only
npm test
```

The suite starts the API on port **3199** with its own database (`database/test.db`), prints a PASS/FAIL line per test, and exits non-zero if anything fails. It never touches `campus_hub.db`.

---

## 6. Not covered by this report

- **Android UI:** this report covers the REST API only. The Android client was verified manually on a physical device (login, home, timetable, courses, course registration, exams, materials upload, grades, events, profile, Campus AI chat).
- **File upload (`POST /api/materials/upload`):** needs a multipart request with a real file; the link-based material endpoints are covered instead.
- **Gemini responses:** the chatbot was tested through its local rule-based fallback. The Gemini branch is only used when a valid `GEMINI_API_KEY` is configured.
- **Rate limiting:** the login limiter (20 requests / 15 minutes) is deliberately not triggered, because it would block the rest of the suite.
