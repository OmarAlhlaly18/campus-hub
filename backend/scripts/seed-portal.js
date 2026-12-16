/**
 * Seeds Campus Hub with Omar's real SGU data.
 * Run from the backend folder:   node scripts/seed-portal.js
 *
 * Safe to re-run: courses are matched by code, instructors by email,
 * and a course's timetable slots and exams are replaced each time.
 */
const bcrypt = require('bcryptjs');
const { db } = require('../src/config/database');

const STUDENT_CODE = '241429';
const PASSWORD = '123456';
const SEMESTER = 'Fall';
const YEAR = 2026;
const FACULTY_CODE = 'FCI';
const FACULTY_NAME = 'كلية الحاسبات و المعلومات';

// Sunday = 0 ... Saturday = 6, the order the app uses.
const DAY = { Sunday: 0, Monday: 1, Tuesday: 2, Wednesday: 3, Thursday: 4, Friday: 5, Saturday: 6 };

const COURSES = [
  { code: "CS301", name: "Operating Systems-1", credits: 3,
    lecture: { day: "Monday", from: "11:00", to: "13:00", hall: "Hall 1(H1-01)", doctor: "د/ ياسر ندا", email: "yasser.nada@campus.edu.eg" },
    section: { day: "Saturday", from: "13:40", to: "15:40", hall: "c1-30", doctor: "م/ ابتهال كرم", email: "ebtehal.karam@campus.edu.eg" },
    exam: { title: "ميدتيرم - الفتره الرابعه", date: "2026-11-11", from: "14:30", to: "15:30", hall: "Hall 4 (H2-01)" }
  },
  { code: "CS302", name: "Artificial Intelligence", credits: 3,
    lecture: { day: "Sunday", from: "09:00", to: "11:00", hall: "Hall 2 (C1-13)", doctor: "مصطفى جاد الحق", email: "mostafa.gad@campus.edu.eg" },
    section: { day: "Wednesday", from: "11:00", to: "13:00", hall: "lab(c2-13)", doctor: "احمد عصام", email: "ahmed.essam@campus.edu.eg" },
    exam: { title: "ميدتيرم - الفتره الرابعه", date: "2026-11-08", from: "14:30", to: "15:30", hall: "Hall 3 (H1-03)" }
  },
  { code: "CS303", name: "Mobile Application Programming", credits: 3,
    lecture: { day: "Tuesday", from: "11:00", to: "13:00", hall: "Hall 3 (H1-03)", doctor: "م/ محمد عيسي", email: "mohamed.isa@campus.edu.eg" },
    section: { day: "Tuesday", from: "09:00", to: "11:00", hall: "lab (c2-22)", doctor: "م. زكريا أحمد زكريا", email: "zakaria.ahmed@campus.edu.eg" },
    exam: { title: "ميدتيرم - الفتره الرابعه", date: "2026-11-07", from: "14:30", to: "15:30", hall: "Hall 3 (H1-03)" }
  },
  { code: "CS304", name: "Software Engineering", credits: 3,
    lecture: { day: "Wednesday", from: "13:40", to: "15:40", hall: "Hall 1 (C1-11)", doctor: "د/ ولاء عبد العال فرج عفيفي", email: "walaa.afifi@campus.edu.eg" },
    section: { day: "Monday", from: "13:40", to: "15:40", hall: "c2-14", doctor: "sama salem", email: "sama.salem@campus.edu.eg" },
    exam: { title: "ميدتيرم - الفتره الرابعه", date: "2026-11-12", from: "14:30", to: "15:30", hall: "Hall 4 (H2-01)" }
  },
  { code: "IT312", name: "Computer Architecture and Organization", credits: 3,
    lecture: { day: "Monday", from: "09:00", to: "11:00", hall: "Hall 1(H1-01)", doctor: "د/مروان فؤاد", email: "marwan.fouad@campus.edu.eg" },
    section: { day: "Wednesday", from: "09:00", to: "11:00", hall: "c3-16", doctor: "م/سهيلة نشأت", email: "sohaela.neshat@campus.edu.eg" },
    exam: { title: "ميدتيرم - الفتره الرابعه", date: "2026-11-10", from: "14:30", to: "15:30", hall: "Hall 4 (H2-01)" }
  },
  { code: "CS412", name: "Formal Languages and Automata Theory", credits: 3,
    lecture: { day: "Tuesday", from: "13:40", to: "15:40", hall: "Hall 3 (H1-03)", doctor: "م/ محمد عيسي", email: "mohamed.isa@campus.edu.eg" },
    section: { day: "Saturday", from: "11:00", to: "13:00", hall: "Class room (7)", doctor: "م/ بسمه أيمن", email: "basma.ayman@campus.edu.eg" },
    exam: { title: "ميدتيرم - الفتره الرابعه", date: "2026-11-09", from: "14:30", to: "15:30", hall: "قاعه تدريس 1 (H0-06)" }
  },
];

function roleId(name) {
  const row = db.prepare('SELECT id FROM roles WHERE name = ?').get(name);
  if (row) return row.id;
  return db.prepare('INSERT INTO roles (name) VALUES (?)').run(name).lastInsertRowid;
}

function facultyId() {
  const row = db.prepare('SELECT id FROM faculties WHERE code = ?').get(FACULTY_CODE);
  if (row) return row.id;
  return db.prepare('INSERT INTO faculties (name, code) VALUES (?, ?)').run(FACULTY_NAME, FACULTY_CODE).lastInsertRowid;
}

function instructor(doctor) {
  const existing = db.prepare('SELECT id FROM users WHERE email = ?').get(doctor.email);
  if (existing) {
    db.prepare('UPDATE users SET full_name = ? WHERE id = ?').run(doctor.name || doctor.doctor, existing.id);
    return existing.id;
  }
  const hash = bcrypt.hashSync(PASSWORD, 10);
  return db.prepare(
    'INSERT INTO users (email, password_hash, full_name, role_id) VALUES (?, ?, ?, ?)'
  ).run(doctor.email, hash, doctor.name || doctor.doctor, INSTRUCTOR_ROLE).lastInsertRowid;
}

const INSTRUCTOR_ROLE = roleId('instructor');
const FACULTY_ID = facultyId();

function findStudent() {
  const arg = process.argv[2];
  if (arg) {
    const picked = db.prepare('SELECT id, full_name, email FROM users WHERE email = ? OR student_id = ?').get(arg, arg);
    if (picked) return picked;
    console.error('No user matches: ' + arg);
    process.exit(1);
  }
  const byCode = db.prepare('SELECT id, full_name, email FROM users WHERE student_id = ?').get(STUDENT_CODE);
  if (byCode) return byCode;
  const students = db.prepare(
    'SELECT u.id, u.full_name, u.email, u.student_id FROM users u JOIN roles r ON u.role_id = r.id WHERE r.name = ?'
  ).all('student');
  if (students.length === 1) {
    console.log('Using the only student account in the database: ' + students[0].email);
    return students[0];
  }
  console.error('Could not pick a student account automatically. Student accounts found:');
  for (const s of students) console.error('  ' + (s.student_id || '-') + '   ' + s.email + '   ' + s.full_name);
  console.error('Run it again with one of them, for example:');
  console.error('  node scripts/seed-portal.js ' + (students[0] ? students[0].email : 'you@example.com'));
  process.exit(1);
}

const student = findStudent();

const summary = [];

const seed = db.transaction(() => {
  for (const c of COURSES) {
    const lectureId = instructor({ email: c.lecture.email, name: c.lecture.doctor });
    const sectionId = instructor({ email: c.section.email, name: c.section.doctor });

    const existing = db.prepare('SELECT id FROM courses WHERE code = ?').get(c.code);
    let courseId;
    if (existing) {
      courseId = existing.id;
      db.prepare('UPDATE courses SET name=?, credit_hours=?, faculty_id=?, instructor_id=?, semester=?, year=? WHERE id=?')
        .run(c.name, c.credits, FACULTY_ID, lectureId, SEMESTER, YEAR, courseId);
    } else {
      courseId = db.prepare(
        'INSERT INTO courses (code, name, description, credit_hours, faculty_id, instructor_id, semester, year) VALUES (?,?,?,?,?,?,?,?)'
      ).run(c.code, c.name, null, c.credits, FACULTY_ID, lectureId, SEMESTER, YEAR).lastInsertRowid;
    }

    db.prepare('INSERT OR IGNORE INTO enrollments (student_id, course_id, status) VALUES (?, ?, ?)')
      .run(student.id, courseId, 'active');
    db.prepare("UPDATE enrollments SET status = 'active' WHERE student_id = ? AND course_id = ?")
      .run(student.id, courseId);

    db.prepare('DELETE FROM timetable_slots WHERE course_id = ?').run(courseId);
    db.prepare(
      'INSERT INTO timetable_slots (course_id, instructor_id, day_of_week, start_time, end_time, room, slot_type) VALUES (?,?,?,?,?,?,?)'
    ).run(courseId, lectureId, DAY[c.lecture.day], c.lecture.from, c.lecture.to, c.lecture.hall, 'lecture');
    db.prepare(
      'INSERT INTO timetable_slots (course_id, instructor_id, day_of_week, start_time, end_time, room, slot_type) VALUES (?,?,?,?,?,?,?)'
    ).run(courseId, sectionId, DAY[c.section.day], c.section.from, c.section.to, c.section.hall, 'tutorial');

    db.prepare('DELETE FROM exams WHERE course_id = ?').run(courseId);
    if (c.exam) {
      db.prepare(
        'INSERT INTO exams (course_id, title, exam_date, start_time, end_time, room, exam_type) VALUES (?,?,?,?,?,?,?)'
      ).run(courseId, c.exam.title, c.exam.date, c.exam.from, c.exam.to, c.exam.hall, 'midterm');
    }

    summary.push({
      code: c.code,
      name: c.name,
      doctor: c.lecture.doctor,
      email: c.lecture.email,
      lecture: c.lecture.day + ' ' + c.lecture.from + '-' + c.lecture.to,
      section: c.section.day + ' ' + c.section.from + '-' + c.section.to,
    });
  }
});

seed();

console.log('');
console.log('Seeded ' + summary.length + ' courses for ' + student.full_name + ' (student ' + STUDENT_CODE + ')');
console.log('');
for (const s of summary) {
  console.log(s.code.padEnd(6) + s.name.padEnd(40) + s.lecture.padEnd(18) + s.section.padEnd(18) + s.email);
}
console.log('');
console.log('Every doctor account uses the password: ' + PASSWORD);
console.log('Log in with any email above to see the instructor side of the app.');
console.log('');
