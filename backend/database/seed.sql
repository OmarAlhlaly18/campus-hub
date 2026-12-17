-- ============================================================
-- Campus Hub - Seed Data
-- Sample data for development and testing
-- ============================================================

PRAGMA foreign_keys = ON;

-- ============================================================
-- Roles
-- ============================================================
INSERT INTO roles (name) VALUES ('student');
INSERT INTO roles (name) VALUES ('instructor');
INSERT INTO roles (name) VALUES ('admin');

-- ============================================================
-- Faculties
-- ============================================================
INSERT INTO faculties (id, name, code, description, created_at) VALUES
    (1, 'Faculty of Computer Science', 'CS', 'Covers software engineering, data science, artificial intelligence, and information systems.', '2026-01-15 08:00:00'),
    (2, 'Faculty of Engineering', 'ENG', 'Covers electrical, mechanical, civil, and chemical engineering disciplines.', '2026-01-15 08:00:00');

-- ============================================================
-- Departments
-- ============================================================
INSERT INTO departments (id, name, code, faculty_id, created_at) VALUES
    (1, 'Software Engineering', 'SE', 1, '2026-01-20 09:00:00'),
    (2, 'Artificial Intelligence', 'AI', 1, '2026-01-20 09:00:00'),
    (3, 'Electrical Engineering', 'EE', 2, '2026-01-20 09:00:00');

-- ============================================================
-- Users
-- Password hash is bcrypt of "password123"
-- $2a$10$iKwPDw0ZgTs9UFjS3wd8POuc8vLv9cZhgkifEh44CzMLbXBo.fnqK
-- ============================================================

-- Admin (role_id = 3)
INSERT INTO users (id, email, password_hash, full_name, role_id, student_id, phone, avatar_url, created_at, updated_at) VALUES
    (1, 'admin@campushub.edu', '$2a$10$iKwPDw0ZgTs9UFjS3wd8POuc8vLv9cZhgkifEh44CzMLbXBo.fnqK', 'System Administrator', 3, NULL, '+1-555-100-0001', NULL, '2026-01-15 08:00:00', '2026-01-15 08:00:00');

-- Instructors (role_id = 2)
INSERT INTO users (id, email, password_hash, full_name, role_id, student_id, phone, avatar_url, created_at, updated_at) VALUES
    (2, 'dr.smith@campushub.edu', '$2a$10$iKwPDw0ZgTs9UFjS3wd8POuc8vLv9cZhgkifEh44CzMLbXBo.fnqK', 'Dr. Alice Smith', 2, NULL, '+1-555-200-0001', '/avatars/dr_smith.jpg', '2026-02-01 09:00:00', '2026-02-01 09:00:00'),
    (3, 'dr.jones@campushub.edu', '$2a$10$iKwPDw0ZgTs9UFjS3wd8POuc8vLv9cZhgkifEh44CzMLbXBo.fnqK', 'Dr. Robert Jones', 2, NULL, '+1-555-200-0002', '/avatars/dr_jones.jpg', '2026-02-01 09:00:00', '2026-02-01 09:00:00');

-- Students (role_id = 1)
INSERT INTO users (id, email, password_hash, full_name, role_id, student_id, phone, avatar_url, created_at, updated_at) VALUES
    (4, 'john.doe@campushub.edu', '$2a$10$iKwPDw0ZgTs9UFjS3wd8POuc8vLv9cZhgkifEh44CzMLbXBo.fnqK', 'John Doe', 1, 'STU-2026-001', '+1-555-300-0001', NULL, '2026-08-20 10:00:00', '2026-08-20 10:00:00'),
    (5, 'jane.smith@campushub.edu', '$2a$10$iKwPDw0ZgTs9UFjS3wd8POuc8vLv9cZhgkifEh44CzMLbXBo.fnqK', 'Jane Smith', 1, 'STU-2026-002', '+1-555-300-0002', '/avatars/jane_smith.jpg', '2026-08-20 10:00:00', '2026-08-20 10:00:00'),
    (6, 'bob.wilson@campushub.edu', '$2a$10$iKwPDw0ZgTs9UFjS3wd8POuc8vLv9cZhgkifEh44CzMLbXBo.fnqK', 'Bob Wilson', 1, 'STU-2026-003', '+1-555-300-0003', NULL, '2026-08-21 11:00:00', '2026-08-21 11:00:00');

-- ============================================================
-- Courses (Fall 2026 semester)
-- ============================================================
INSERT INTO courses (id, code, name, description, credit_hours, faculty_id, instructor_id, semester, year, created_at, updated_at) VALUES
    (1, 'CS101', 'Introduction to Computer Science', 'Fundamental concepts of computing, algorithms, and problem-solving using Python.', 3, 1, 2, 'Fall', 2026, '2026-08-01 08:00:00', '2026-08-01 08:00:00'),
    (2, 'CS201', 'Data Structures and Algorithms', 'In-depth study of data structures including trees, graphs, hash tables, and algorithm analysis.', 4, 1, 2, 'Fall', 2026, '2026-08-01 08:00:00', '2026-08-01 08:00:00'),
    (3, 'CS301', 'Database Systems', 'Relational databases, SQL, normalization, transaction processing, and NoSQL systems.', 3, 1, 3, 'Fall', 2026, '2026-08-01 08:00:00', '2026-08-01 08:00:00'),
    (4, 'ENG201', 'Circuit Analysis', 'Analysis of electrical circuits using Kirchhoff laws, Thevenin/Norton theorems, and AC/DC circuits.', 4, 2, 3, 'Fall', 2026, '2026-08-01 08:00:00', '2026-08-01 08:00:00'),
    (5, 'CS401', 'Machine Learning', 'Supervised and unsupervised learning, neural networks, model evaluation, and real-world applications.', 3, 1, 2, 'Fall', 2026, '2026-08-01 08:00:00', '2026-08-01 08:00:00');

-- ============================================================
-- Enrollments
-- ============================================================
INSERT INTO enrollments (student_id, course_id, status, enrolled_at) VALUES
    (4, 1, 'active',    '2026-08-25 09:00:00'),  -- John -> CS101
    (4, 2, 'active',    '2026-08-25 09:05:00'),  -- John -> CS201
    (4, 3, 'active',    '2026-08-25 09:10:00'),  -- John -> CS301
    (5, 1, 'active',    '2026-08-26 10:00:00'),  -- Jane -> CS101
    (5, 3, 'active',    '2026-08-26 10:05:00'),  -- Jane -> CS301
    (5, 5, 'active',    '2026-08-26 10:10:00'),  -- Jane -> ML
    (6, 2, 'active',    '2026-08-27 11:00:00'),  -- Bob  -> CS201
    (6, 4, 'active',    '2026-08-27 11:05:00');   -- Bob  -> Circuit Analysis

-- ============================================================
-- Announcements
-- ============================================================
INSERT INTO announcements (id, title, content, author_id, course_id, faculty_id, priority, created_at, updated_at) VALUES
    (1, 'Welcome to Fall 2026 Semester', 'Welcome back, everyone! Classes begin on September 1st. Please check your timetables and make sure all enrollment issues are resolved before the add/drop deadline on September 15th.', 1, NULL, NULL, 'high', '2026-08-28 08:00:00', '2026-08-28 08:00:00'),
    (2, 'CS101 - First Assignment Posted', 'The first programming assignment has been posted. It covers basic Python syntax and control flow. Due date: September 20th, 2026. Submit via the course portal.', 2, 1, NULL, 'normal', '2026-09-05 14:00:00', '2026-09-05 14:00:00'),
    (3, 'Library Hours Extended for Midterms', 'The university library will extend its hours to 11 PM during the midterm examination period (October 15-30). Study rooms can be reserved online.', 1, NULL, NULL, 'normal', '2026-10-10 09:00:00', '2026-10-10 09:00:00'),
    (4, 'Database Systems - Midterm Review Session', 'There will be an optional midterm review session on Friday, October 16th at 3 PM in Room 405. Topics covered: ER diagrams, normalization up to 3NF, and SQL joins.', 3, 3, NULL, 'high', '2026-10-12 11:00:00', '2026-10-12 11:00:00'),
    (5, 'Campus Career Fair - November 2026', 'The annual Campus Career Fair is scheduled for November 10th in the Main Auditorium. Over 50 companies will be present. Bring your resumes and dress professionally!', 1, NULL, NULL, 'urgent', '2026-10-25 08:30:00', '2026-10-25 08:30:00');

-- ============================================================
-- Announcement Read Status
-- ============================================================
INSERT INTO announcement_read_status (announcement_id, user_id, read_at) VALUES
    (1, 4, '2026-08-28 10:15:00'),  -- John read welcome
    (1, 5, '2026-08-28 12:30:00'),  -- Jane read welcome
    (1, 6, '2026-08-29 08:00:00'),  -- Bob  read welcome
    (2, 4, '2026-09-05 16:00:00'),  -- John read CS101 assignment
    (2, 5, '2026-09-05 18:00:00'),  -- Jane read CS101 assignment
    (4, 5, '2026-10-12 14:00:00');  -- Jane read DB midterm review

-- ============================================================
-- Materials
-- ============================================================
INSERT INTO materials (course_id, title, description, file_url, file_type, file_size, uploaded_by, created_at) VALUES
    (1, 'CS101 Syllabus', 'Course syllabus with schedule, grading policy, and reading list.', '/materials/cs101/syllabus.pdf', 'pdf', 245760, 2, '2026-08-28 09:00:00'),
    (1, 'Week 1 - Intro to Python', 'Lecture slides covering Python basics, variables, and data types.', '/materials/cs101/week1_slides.pptx', 'pptx', 1572864, 2, '2026-09-01 08:00:00'),
    (2, 'DSA Textbook Supplement', 'Additional notes on Big-O notation and time complexity analysis.', '/materials/cs201/bigo_notes.pdf', 'pdf', 512000, 2, '2026-09-03 10:00:00'),
    (3, 'ER Diagram Examples', 'Sample entity-relationship diagrams for practice.', '/materials/cs301/er_examples.pdf', 'pdf', 358400, 3, '2026-09-10 11:00:00'),
    (3, 'SQL Cheat Sheet', 'Quick reference for common SQL commands and syntax.', '/materials/cs301/sql_cheatsheet.pdf', 'pdf', 204800, 3, '2026-09-10 11:30:00'),
    (4, 'Lab 1 - Resistor Circuits', 'Lab manual for the first circuit analysis laboratory session.', '/materials/eng201/lab1_manual.pdf', 'pdf', 409600, 3, '2026-09-08 09:00:00'),
    (5, 'ML Course Overview', 'Introduction to the course, prerequisites, and project expectations.', '/materials/cs401/overview.pdf', 'pdf', 184320, 2, '2026-08-30 14:00:00'),
    (5, 'Dataset - Iris Classification', 'Classic Iris flower dataset for the first ML assignment.', '/materials/cs401/iris_dataset.zip', 'zip', 10240, 2, '2026-09-15 10:00:00');

-- ============================================================
-- Timetable Slots
-- (day_of_week: 0=Sunday, 1=Monday, 2=Tuesday, 3=Wednesday, 4=Thursday, 5=Friday, 6=Saturday)
-- ============================================================
INSERT INTO timetable_slots (course_id, instructor_id, day_of_week, start_time, end_time, room, slot_type, created_at) VALUES
    -- CS101: Mon & Wed lectures, Fri lab
    (1, 2, 1, '09:00', '10:30', 'Hall A-101', 'lecture',  '2026-08-20 08:00:00'),
    (1, 2, 3, '09:00', '10:30', 'Hall A-101', 'lecture',  '2026-08-20 08:00:00'),
    (1, 2, 5, '14:00', '16:00', 'Lab B-201',  'lab',      '2026-08-20 08:00:00'),
    -- CS201: Tue & Thu lectures
    (2, 2, 2, '11:00', '12:30', 'Hall A-203', 'lecture',  '2026-08-20 08:00:00'),
    (2, 2, 4, '11:00', '12:30', 'Hall A-203', 'lecture',  '2026-08-20 08:00:00'),
    -- CS301: Mon & Wed lectures, Tue tutorial
    (3, 3, 1, '13:00', '14:30', 'Hall C-105', 'lecture',  '2026-08-20 08:00:00'),
    (3, 3, 3, '13:00', '14:30', 'Hall C-105', 'lecture',  '2026-08-20 08:00:00'),
    (3, 3, 2, '15:00', '16:00', 'Room C-110', 'tutorial', '2026-08-20 08:00:00'),
    -- ENG201: Tue & Thu lectures
    (4, 3, 2, '09:00', '10:30', 'Hall D-301', 'lecture',  '2026-08-20 08:00:00'),
    (4, 3, 4, '09:00', '10:30', 'Hall D-301', 'lecture',  '2026-08-20 08:00:00');

-- ============================================================
-- Grades
-- ============================================================
INSERT INTO grades (student_id, course_id, assessment_name, grade, max_grade, graded_by, semester, academic_year, created_at, updated_at) VALUES
    -- John Doe grades
    (4, 1, 'Assignment 1',    88.0, 100.0, 2, 'Fall', '2026-2027', '2026-09-25 10:00:00', '2026-09-25 10:00:00'),
    (4, 1, 'Midterm Exam',    76.0, 100.0, 2, 'Fall', '2026-2027', '2026-10-20 14:00:00', '2026-10-20 14:00:00'),
    (4, 2, 'Quiz 1',          18.0,  20.0, 2, 'Fall', '2026-2027', '2026-09-18 09:00:00', '2026-09-18 09:00:00'),
    (4, 3, 'ER Diagram Project', 42.0, 50.0, 3, 'Fall', '2026-2027', '2026-10-05 16:00:00', '2026-10-05 16:00:00'),
    -- Jane Smith grades
    (5, 1, 'Assignment 1',    95.0, 100.0, 2, 'Fall', '2026-2027', '2026-09-25 10:00:00', '2026-09-25 10:00:00'),
    (5, 1, 'Midterm Exam',    91.0, 100.0, 2, 'Fall', '2026-2027', '2026-10-20 14:00:00', '2026-10-20 14:00:00'),
    (5, 3, 'ER Diagram Project', 48.0, 50.0, 3, 'Fall', '2026-2027', '2026-10-05 16:00:00', '2026-10-05 16:00:00'),
    (5, 5, 'Lab 1 - Linear Regression', 27.0, 30.0, 2, 'Fall', '2026-2027', '2026-10-01 11:00:00', '2026-10-01 11:00:00'),
    -- Bob Wilson grades
    (6, 2, 'Quiz 1',          15.0,  20.0, 2, 'Fall', '2026-2027', '2026-09-18 09:00:00', '2026-09-18 09:00:00'),
    (6, 4, 'Lab Report 1',    38.0,  40.0, 3, 'Fall', '2026-2027', '2026-09-30 15:00:00', '2026-09-30 15:00:00');

-- ============================================================
-- Events
-- (Mix of past and upcoming relative to late November 2026)
-- ============================================================
INSERT INTO events (id, title, description, location, event_date, start_time, end_time, organizer_id, category, image_url, created_at, updated_at) VALUES
    -- Past events
    (1, 'Freshman Orientation Day', 'Welcome session for new students. Campus tour, department introductions, and Q&A with faculty.', 'Main Auditorium', '2026-09-01', '09:00', '15:00', 1, 'academic', '/events/orientation.jpg', '2026-08-15 10:00:00', '2026-08-15 10:00:00'),
    (2, 'Hackathon 2026', '24-hour coding competition. Build innovative solutions to real-world problems. Prizes for top 3 teams.', 'Innovation Lab, Building F', '2026-10-18', '10:00', '10:00', 2, 'workshop', '/events/hackathon.jpg', '2026-09-20 09:00:00', '2026-09-20 09:00:00'),
    -- Upcoming events
    (3, 'Annual Campus Career Fair', 'Meet recruiters from 50+ top companies. Bring your resume and prepare your elevator pitch.', 'Grand Hall, Building A', '2026-12-05', '10:00', '17:00', 1, 'career', '/events/career_fair.jpg', '2026-10-25 08:00:00', '2026-10-25 08:00:00'),
    (4, 'AI & Robotics Showcase', 'Student and faculty demonstrations of AI projects, robotic systems, and research presentations.', 'Tech Center, Building G', '2026-12-12', '13:00', '18:00', 3, 'academic', NULL, '2026-11-01 11:00:00', '2026-11-01 11:00:00');

-- ============================================================
-- Event RSVPs
-- ============================================================
INSERT INTO event_rsvps (event_id, user_id, status, created_at, updated_at) VALUES
    (1, 4, 'going',     '2026-08-20 09:00:00', '2026-08-20 09:00:00'),  -- John -> Orientation
    (1, 5, 'going',     '2026-08-21 10:00:00', '2026-08-21 10:00:00'),  -- Jane -> Orientation
    (2, 4, 'going',     '2026-09-25 14:00:00', '2026-09-25 14:00:00'),  -- John -> Hackathon
    (3, 5, 'going',     '2026-11-01 08:00:00', '2026-11-01 08:00:00'),  -- Jane -> Career Fair
    (3, 6, 'not_going', '2026-11-02 12:00:00', '2026-11-02 12:00:00');  -- Bob  -> Career Fair (not going)

-- ============================================================
-- Notifications
-- ============================================================
INSERT INTO notifications (user_id, title, message, type, reference_id, is_read, created_at) VALUES
    -- John's notifications
    (4, 'Welcome to Campus Hub', 'Your account has been created successfully. Explore your courses and timetable!', 'info', NULL, 1, '2026-08-20 10:00:00'),
    (4, 'Enrolled in CS101', 'You have been successfully enrolled in Introduction to Computer Science.', 'enrollment', 1, 1, '2026-08-25 09:00:00'),
    (4, 'New Grade Posted', 'Your grade for Assignment 1 in CS101 has been posted.', 'grade', 1, 0, '2026-09-25 10:00:00'),
    (4, 'Upcoming Event: Career Fair', 'The Annual Campus Career Fair is on December 5th. Don''t forget to prepare your resume!', 'event', 3, 0, '2026-11-20 08:00:00'),
    -- Jane's notifications
    (5, 'Welcome to Campus Hub', 'Your account has been created successfully. Explore your courses and timetable!', 'info', NULL, 1, '2026-08-20 10:00:00'),
    (5, 'New Announcement', 'A new announcement has been posted: CS101 - First Assignment Posted.', 'announcement', 2, 1, '2026-09-05 14:00:00'),
    (5, 'Outstanding Performance', 'Congratulations! You scored 95/100 on Assignment 1 in CS101.', 'grade', 5, 1, '2026-09-25 10:00:00'),
    -- Bob's notifications
    (6, 'Welcome to Campus Hub', 'Your account has been created successfully. Explore your courses and timetable!', 'info', NULL, 1, '2026-08-21 11:00:00'),
    (6, 'New Material Available', 'Lab 1 manual has been uploaded for Circuit Analysis (ENG201).', 'material', 6, 0, '2026-09-08 09:00:00'),
    (6, 'Lab Report Graded', 'Your Lab Report 1 for ENG201 has been graded: 38/40. Great work!', 'grade', 10, 0, '2026-09-30 15:00:00');

-- ============================================================
-- Faculty / department assignment for the demo accounts
-- ============================================================
UPDATE users SET faculty_id = 1, department_id = 1 WHERE email IN ('john.doe@campushub.edu', 'jane.smith@campushub.edu');
UPDATE users SET faculty_id = 1, department_id = 2 WHERE email = 'dr.smith@campushub.edu';
UPDATE users SET faculty_id = 2, department_id = 3 WHERE email = 'bob.wilson@campushub.edu';
UPDATE users SET faculty_id = 2, department_id = 3 WHERE email = 'dr.jones@campushub.edu';
