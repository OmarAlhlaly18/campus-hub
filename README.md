# Campus Hub – Smart University Services

**Course:** CS303 – Mobile Application Programming (2026–2027)  
**Project:** Project 1 – Campus Hub  
**Actors:** Student, Instructor, Admin

Campus Hub is a full-stack university services mobile application built with **Kotlin + Jetpack Compose (MVVM)** on Android and **Node.js + Express + SQLite** on the backend.

---

## Features

- **Authentication & Role-Based Access Control (RBAC):** JWT authentication, bcrypt password hashing, and server-enforced permissions for `student`, `instructor`, and `admin`.
- **Personalized Home Dashboard:** Role-aware quick actions, upcoming classes, recent announcements, upcoming events, and admin overview.
- **Announcements & In-App Notifications:** Search, filter by course, priority badges, read-status tracking, and automatic in-app notifications on new announcements or grades.
- **Weekly Timetable with Offline Support:** Room Database caches the weekly schedule locally and displays an offline banner when the backend is unreachable.
- **Courses & Materials:** Browse enrolled/assigned courses, view course details, open/download materials, and upload/link new materials (instructors/admins).
- **Grades:** Students view their own grades and overall average; instructors enter grades for enrolled students in their assigned courses.
- **Events & RSVP:** Discover upcoming/past university events and RSVP (`Going` / `Not Going`) with duplicate prevention.
- **Campus AI Assistant (Chatbot):** Integrated AI chatbot (`Campus AI`) accessible from the Home Dashboard that answers student questions about their timetable, courses, grades, announcements, and events in English or Arabic (supports `GEMINI_API_KEY` with automatic local context-aware fallback).
- **Admin Dashboard:** View system statistics and manage users, courses, and enrollments.

---

## Technology Stack

| Layer | Technologies |
| --- | --- |
| **Android Frontend** | Kotlin, Jetpack Compose, Material 3, Navigation Compose, MVVM (`ViewModel` + `StateFlow`), Coroutines, Retrofit, OkHttp, Kotlinx Serialization, Room Database, DataStore Preferences, Coil |
| **Backend** | Node.js, Express, `better-sqlite3`, `bcryptjs`, `jsonwebtoken`, `multer`, `express-validator`, `helmet`, `cors`, `morgan` |
| **Database** | SQLite (15 normalized relational tables with foreign keys, indexes, and constraints) |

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
│   ├── src/
│   │   ├── config/             # database.js
│   │   ├── middleware/         # auth.js, roleAuth.js, upload.js, validator.js
│   │   └── routes/             # auth, users, announcements, courses, materials, timetable, grades, events, enrollments, notifications, admin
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

### 2. Android Setup

1. Open `android/CampusHub` in **Android Studio** (Ladybug or newer recommended, JDK 17).
2. Ensure `BASE_URL` in `app/build.gradle.kts` points to your backend:
   - Android Emulator: `http://10.0.2.2:3000/api/` (default)
   - Physical Device: `http://<YOUR_LOCAL_IP>:3000/api/`
3. Sync Gradle and run on an emulator or physical device (Android 8.0+ / API 26+).

---

## Seeded Test Accounts

All seeded accounts use the password: `password123`

| Role | Email | Notes |
| --- | --- | --- |
| **Admin** | `admin@campushub.edu` | Full administrative access |
| **Instructor** | `dr.smith@campushub.edu` | Teaches CS101, CS201, CS401 |
| **Instructor** | `dr.jones@campushub.edu` | Teaches CS301, ENG201 |
| **Student** | `john.doe@campushub.edu` | Student ID: `STU-2026-001` |
| **Student** | `jane.smith@campushub.edu` | Student ID: `STU-2026-002` |
| **Student** | `bob.wilson@campushub.edu` | Student ID: `STU-2026-003` |

---

## Documentation

- [API Documentation](docs/API_DOCUMENTATION.md)
- [Database Documentation & ERD](docs/DATABASE_DOCUMENTATION.md)
- [User Manual](docs/USER_MANUAL.md)
- [Test Report](docs/TEST_REPORT.md)
