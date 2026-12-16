# Campus Hub – Smart University Services

**Course:** CS303 – Mobile Application Programming (2026–2027)
**Project:** Project 1 – Campus Hub
**Actors:** Student, Instructor, Admin

Campus Hub is a full-stack university services mobile application built with **Kotlin + Jetpack Compose (MVVM)** on Android and **Node.js + Express + SQLite** on the backend.

---

## Features

- **Authentication & Role-Based Access Control (RBAC):** JWT authentication, bcrypt password hashing, and server-enforced permissions for `student`, `instructor`, and `admin`. Login is rate limited (20 attempts per 15 minutes per IP).
- **Admin-only account creation:** there is no public sign-up. An admin creates every student, instructor, and admin account from **Admin → Users**. For a student, the admin types only the student ID and the email is generated automatically as `<student-id>@campus.edu.eg`.
- **Personalized Home Dashboard:** Role-aware quick actions, upcoming classes, recent announcements, upcoming events, and admin overview.
- **Announcements & In-App Notifications:** Search, filter by course, priority badges, read-status tracking, and automatic in-app notifications on new announcements or grades.
- **Weekly Timetable with Offline Support:** Room Database caches the weekly schedule locally and displays an offline banner when the backend is unreachable.
- **Courses & Materials:** Browse enrolled/assigned courses, view course details, open/download materials, and upload/link new materials (instructors/admins). Students only ever see materials for courses they are enrolled in.
- **Course Registration (students):** Students browse the courses on offer, pick a section, and register themselves, with an enforced **18 credit-hour cap**. Each course has several sections (E1–E6), each with its own teaching assistant, day, time, room, and a **30-student capacity** that the server enforces.
- **Exams:** Students see the exam schedule for their enrolled courses; instructors see the exams of the courses they teach; admins see everything. Exam records carry a type (midterm/final), date, start and end time, and hall.
- **Grades:** Students view their own grades and overall average. Instructors enter grades for enrolled students in their assigned courses, and can edit a grade they own. Deleting a grade is restricted to admins.
- **Events & RSVP:** Discover upcoming/past university events and RSVP (`Going` / `Not Going`) with duplicate prevention. The RSVP list is visible only to the event organizer and admins.
- **Campus AI Assistant (Chatbot):** A chat screen inside the app (reachable from the Home dashboard) backed by `POST /api/chatbot/ask`, which answers questions about the student's timetable, courses, grades, exam schedule, announcements, and events. It uses Gemini when `GEMINI_API_KEY` is set in `.env` and otherwise falls back to a local rule-based assistant that reads the same data from the database. Chat history is stored per user and can be cleared from the screen.
- **Admin Dashboard:** View system statistics and manage users, courses, and enrollments.

---

## Technology Stack

| Layer | Technologies |
| --- | --- |
| **Android Frontend** | Kotlin, Jetpack Compose, Material 3, Navigation Compose, MVVM (`ViewModel` + `StateFlow`), Coroutines, Retrofit, OkHttp, Kotlinx Serialization, Room Database, DataStore Preferences, Coil |
| **Backend** | Node.js, Express, `better-sqlite3`, `bcryptjs`, `jsonwebtoken`, `multer`, `express-validator`, `express-rate-limit`, `helmet`, `cors`, `morgan` |
| **Database** | SQLite (relational tables with foreign keys, indexes, and constraints) |

---

## Security Notes

- Passwords are hashed with bcrypt; no plaintext is stored.
- `JWT_SECRET` is read only from `.env` and the server refuses to start without it.
- Uploaded files are **not** served as static assets. They are only reachable through `GET /api/materials/download/:id`, which checks the caller's role and enrollment. A browser opening the link can pass the JWT as `?token=`.
- Uploads are accepted only when **both** the MIME type and the file extension are on the allow list.
- `backend/uploads/` is git-ignored so uploaded files never reach the repository.
- The server address is **not** hard-coded: `BASE_URL` lives in `android/CampusHub/gradle.properties`.

---

## Project Structure

```text
campus-hub/
├── android/CampusHub/          # Android Studio / Gradle project
│   └── app/src/main/java/com/campushub/
│       ├── data/               # Remote (Retrofit, DTOs), Local (Room, DataStore), Repositories
│       └── ui/                 # Theme, Navigation, Reusable Components, Screens & ViewModels
├── backend/                    # Node.js + Express REST API
│   ├── database/               # schema.sql & seed.sql
│   ├── scripts/                # seed-portal.js (real student data importer)
│   ├── src/
│   │   ├── config/             # database.js
│   │   ├── middleware/         # auth.js, roleAuth.js, upload.js, validator.js
│   │   └── routes/             # auth, users, announcements, courses, materials, timetable, exams, grades, events, enrollments, notifications, chatbot, admin
│   ├── .env.example
│   └── package.json
└── docs/                       # API, Database, User Manual, and Test Report documentation
```

---

## Setup & Running

### 1. Backend & Database Setup

```bash
cd backend
cp .env.example .env
# Edit .env and set a strong JWT_SECRET
npm install
npm start
```

On first startup, `src/config/database.js` automatically applies `database/schema.sql` and seeds `database/seed.sql` into `database/campus_hub.db`.

The backend listens on `http://localhost:3000` (health check: `GET /api/health`).

> The server must be reachable from the phone. If Windows Firewall is on, allow the port once:
> `netsh advfirewall firewall add rule name="CampusHub 3000" dir=in action=allow protocol=TCP localport=3000`

### 2. Android Setup

1. Open `android/CampusHub` in **Android Studio** (Ladybug or newer recommended, JDK 17).
2. Set the backend address in `android/CampusHub/gradle.properties`:
   ```properties
   BASE_URL=http://10.0.2.2:3000/api/
   ```
   - Android Emulator: `http://10.0.2.2:3000/api/`
   - Physical Device: `http://<YOUR_LAPTOP_IP>:3000/api/` (the phone must be on the same Wi-Fi)
3. Sync Gradle and run on an emulator or physical device (Android 8.0+ / API 26+).

### 3. Importing a real student's data (optional)

`backend/scripts/seed-portal.js` fills the database with a real academic record exported from the university portal: courses with their instructors, the weekly timetable, and the exam schedule. It also creates one instructor account per doctor.

```bash
cd backend
node scripts/seed-portal.js <student-email>
```

It is safe to re-run: courses are matched by code and a course's timetable slots and exams are replaced each time.

---

## Seeded Test Accounts

The demo seed (`database/seed.sql`) creates these accounts, all with the password `password123`:

| Role | Email | Notes |
| --- | --- | --- |
| **Admin** | `admin@campushub.edu` | Full administrative access |
| **Instructor** | `dr.smith@campushub.edu` | Demo courses |
| **Instructor** | `dr.jones@campushub.edu` | Demo courses |
| **Student** | `john.doe@campushub.edu` | Student ID: `STU-2026-001` |
| **Student** | `jane.smith@campushub.edu` | Student ID: `STU-2026-002` |
| **Student** | `bob.wilson@campushub.edu` | Student ID: `STU-2026-003` |

New accounts are created by the admin from **Admin → Users**. Public registration is disabled (`POST /api/auth/register` returns 403).

---

## Documentation

- [API Documentation](docs/API_DOCUMENTATION.md)
- [Database Documentation & ERD](docs/DATABASE_DOCUMENTATION.md)
- [User Manual](docs/USER_MANUAL.md)
- [Test Report](docs/TEST_REPORT.md)
