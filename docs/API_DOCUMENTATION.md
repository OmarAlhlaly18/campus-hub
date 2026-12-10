# Campus Hub – REST API Documentation

Base URL: `http://localhost:3000/api`  
Response envelope:
```json
{ "success": true, "data": { ... }, "message": "..." }
```
Protected endpoints require header: `Authorization: Bearer <JWT_TOKEN>`

---

## 1. Authentication & Users

| Method | Endpoint | Auth | Role | Description |
| --- | --- | --- | --- | --- |
| `POST` | `/auth/register` | No | Public | Register a new `student` or `instructor` (`admin` rejected with 403). Body: `{ full_name, email, password, role?, student_id? }` |
| `POST` | `/auth/login` | No | Public | Authenticate and receive `{ token, user }`. Body: `{ email, password }` |
| `GET` | `/users/me` | Yes | Any | Get current authenticated user profile |
| `PUT` | `/users/me` | Yes | Any | Update own `full_name`, `phone`, `student_id` |
| `GET` | `/users` | Yes | `admin` | List all users (optional `?role=`) |

## 2. Announcements

| Method | Endpoint | Auth | Role | Description |
| --- | --- | --- | --- | --- |
| `GET` | `/announcements` | Optional | Any | List announcements. Query: `courseId`, `facultyId`, `search`, `page`, `limit` |
| `GET` | `/announcements/:id` | Optional | Any | Get announcement details |
| `POST` | `/announcements` | Yes | `instructor`, `admin` | Create announcement. Body: `{ title, content, course_id?, faculty_id?, priority? }` |
| `PUT` | `/announcements/:id` | Yes | `instructor` (own), `admin` | Update announcement |
| `DELETE` | `/announcements/:id` | Yes | `instructor` (own), `admin` | Delete announcement |
| `POST` | `/announcements/:id/read` | Yes | Any | Mark announcement as read |

## 3. Timetable

| Method | Endpoint | Auth | Role | Description |
| --- | --- | --- | --- | --- |
| `GET` | `/timetable` | Yes | Any | Get weekly timetable slots for the current user |
| `POST` | `/timetable` | Yes | `instructor`, `admin` | Create timetable slot (validates room/instructor time conflicts) |
| `PUT` | `/timetable/:id` | Yes | `instructor` (own), `admin` | Update timetable slot |
| `DELETE` | `/timetable/:id` | Yes | `instructor` (own), `admin` | Delete timetable slot |

## 4. Courses & Materials

| Method | Endpoint | Auth | Role | Description |
| --- | --- | --- | --- | --- |
| `GET` | `/courses` | Optional | Any | List/search courses (`?search=&facultyId=&semester=&year=`) |
| `GET` | `/courses/mine` | Yes | Any | Get enrolled courses (student) or assigned courses (instructor) |
| `GET` | `/courses/:id` | Optional | Any | Get course details |
| `POST` | `/courses` | Yes | `admin` | Create course |
| `PUT` | `/courses/:id` | Yes | `instructor` (assigned), `admin` | Update course |
| `DELETE` | `/courses/:id` | Yes | `admin` | Delete course |
| `GET` | `/courses/:id/enrollments` | Yes | `instructor` (assigned), `admin` | List students enrolled in course |
| `GET` | `/courses/:id/materials` | Yes | Enrolled/Staff | List materials for course |
| `GET` | `/courses/:id/grades` | Yes | Enrolled/Staff | List grades for course (students see only their own) |
| `POST` | `/materials/upload` | Yes | `instructor`, `admin` | Multipart file upload (`file`, `course_id`, `title`, `description?`) |
| `POST` | `/materials` | Yes | `instructor`, `admin` | Add external material link |
| `DELETE` | `/materials/:id` | Yes | `instructor` (own), `admin` | Delete material |
| `GET` | `/materials/download/:id` | Yes | Enrolled/Staff | Download material file |

## 5. Grades

| Method | Endpoint | Auth | Role | Description |
| --- | --- | --- | --- | --- |
| `GET` | `/grades` | Yes | Any | Get grades (filtered by role: student sees own, instructor sees their courses) |
| `POST` | `/grades` | Yes | `instructor`, `admin` | Enter grade (`student_id`, `course_id`, `assessment_name`, `grade`, `max_grade`) |
| `PUT` | `/grades/:id` | Yes | `instructor` (assigned), `admin` | Update grade |
| `DELETE` | `/grades/:id` | Yes | `admin` | Delete grade |
| `GET` | `/grades/students/:studentId` | Yes | Self/Instructor/Admin | Get grades for a student |

## 6. Events & RSVPs

| Method | Endpoint | Auth | Role | Description |
| --- | --- | --- | --- | --- |
| `GET` | `/events` | Optional | Any | List events (`?upcoming=true|false&category=&search=`) |
| `GET` | `/events/:id` | Optional | Any | Get event details with `going_count` and `user_rsvp_status` |
| `POST` | `/events` | Yes | `instructor`, `admin` | Create event |
| `PUT` | `/events/:id` | Yes | `organizer`, `admin` | Update event |
| `DELETE` | `/events/:id` | Yes | `organizer`, `admin` | Delete event |
| `POST` | `/events/:id/rsvp` | Yes | Any | Upsert RSVP (`{ status: "going" | "not_going" }`) |
| `GET` | `/events/:id/rsvps` | Yes | Any | List RSVPs for event |

## 7. Enrollments, Notifications & Admin

| Method | Endpoint | Auth | Role | Description |
| --- | --- | --- | --- | --- |
| `GET` | `/enrollments` | Yes | Any | List enrollments scoped by role |
| `POST` | `/enrollments` | Yes | `admin` | Enroll student in course |
| `DELETE` | `/enrollments/:id` | Yes | `admin` | Remove enrollment |
| `GET` | `/notifications` | Yes | Any | Get user notifications (`?unread=true`) |
| `PUT` | `/notifications/:id/read` | Yes | Any | Mark notification read |
| `PUT` | `/notifications/read-all` | Yes | Any | Mark all notifications read |
| `GET` | `/admin/stats` | Yes | `admin` | Get system counts |
| `GET/POST/PUT/DELETE` | `/admin/users` | Yes | `admin` | Full user CRUD |
| `GET/POST/PUT/DELETE` | `/admin/courses` | Yes | `admin` | Full course CRUD |

## 8. AI Student Assistant Chatbot

| Method | Endpoint | Auth | Role | Description |
| --- | --- | --- | --- | --- |
| `GET` | `/chatbot/history` | Yes | Any | Retrieve persisted chat history for the authenticated user |
| `POST` | `/chatbot/ask` | Yes | Any | Send a message (`{ message }`) and receive a context-aware AI response |
| `DELETE` | `/chatbot/history` | Yes | Any | Clear chat history for the authenticated user |
