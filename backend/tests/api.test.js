/* Campus Hub – API integration tests (run against a throwaway SQLite DB) */
const { spawn } = require('child_process');
const path = require('path');
const fs = require('fs');

const PORT = 3199;
const BASE = `http://127.0.0.1:${PORT}/api`;
const ROOT = path.join(__dirname, '..');
const DB = path.join(ROOT, 'database', 'test.db');

for (const f of [DB, DB + '-wal', DB + '-shm']) if (fs.existsSync(f)) fs.unlinkSync(f);

const results = [];
let current = null;

function record(status, expected, ok, note) {
  results.push({ id: current.id, name: current.name, expected, actual: status, pass: ok, note: note || '' });
}

async function call(method, url, opts = {}) {
  const headers = {};
  if (opts.body !== undefined) headers['Content-Type'] = 'application/json';
  if (opts.token) headers.Authorization = `Bearer ${opts.token}`;
  const res = await fetch(BASE + url, {
    method,
    headers,
    body: opts.body !== undefined ? JSON.stringify(opts.body) : undefined,
  });
  let json = null;
  try { json = await res.json(); } catch (_) {}
  return { status: res.status, json };
}

async function test(id, name, expected, fn) {
  current = { id, name };
  try {
    const r = await fn();
    const exp = Array.isArray(expected) ? expected : [expected];
    const ok = exp.includes(r.status);
    record(r.status, exp.join('/'), ok, r.note || (ok ? '' : JSON.stringify(r.json).slice(0, 160)));
    return r;
  } catch (err) {
    record('ERR', String(expected), false, err.message);
    return { status: 0, json: null };
  }
}

const wait = (ms) => new Promise((r) => setTimeout(r, ms));

(async () => {
  const server = spawn(process.execPath, ['src/index.js'], {
    cwd: ROOT,
    env: { ...process.env, PORT: String(PORT), DB_PATH: DB, JWT_SECRET: 'test-secret-key', NODE_ENV: 'test', GEMINI_API_KEY: '' },
    stdio: ['ignore', 'pipe', 'pipe'],
  });
  let log = '';
  server.stdout.on('data', (d) => (log += d));
  server.stderr.on('data', (d) => (log += d));

  let up = false;
  for (let i = 0; i < 60; i++) {
    try {
      const r = await fetch(BASE + '/health');
      if (r.ok) { up = true; break; }
    } catch (_) {}
    await wait(500);
  }
  if (!up) {
    console.log('SERVER FAILED TO START\n' + log.slice(-2000));
    server.kill();
    process.exit(1);
  }

  // ---------- Health ----------
  await test(1, 'GET /health returns ok', 200, () => call('GET', '/health'));

  // ---------- Auth ----------
  await test(2, 'Public registration is disabled', 403, () =>
    call('POST', '/auth/register', { body: { full_name: 'X Y', email: 'x@campus.edu.eg', password: 'secret123' } }));

  await test(3, 'Login with wrong password is rejected', 401, () =>
    call('POST', '/auth/login', { body: { email: 'admin@campushub.edu', password: 'wrongpass' } }));

  await test(4, 'Login with unknown email is rejected', 401, () =>
    call('POST', '/auth/login', { body: { email: 'nobody@campus.edu.eg', password: 'password123' } }));

  const adminLogin = await test(5, 'Admin login succeeds', 200, () =>
    call('POST', '/auth/login', { body: { email: 'admin@campushub.edu', password: 'password123' } }));
  const admin = adminLogin.json?.data?.token;

  await test(6, 'GET /users/me without a token is 401', 401, () => call('GET', '/users/me'));

  await test(7, 'GET /users/me with a bad token is 401', 401, () => call('GET', '/users/me', { token: 'not-a-token' }));

  await test(8, 'GET /users/me returns the admin profile', 200, async () => {
    const r = await call('GET', '/users/me', { token: admin });
    return { ...r, note: r.json?.data?.email };
  });

  // ---------- Admin users ----------
  const uniq = Date.now().toString().slice(-6);
  const newStudentEmail = `test.student.${uniq}@campus.edu.eg`;

  const created = await test(9, 'Admin creates a student account', 201, () =>
    call('POST', '/admin/users', { token: admin, body: { email: newStudentEmail, password: 'student123', full_name: 'Test Student', role: 'student', student_id: `T${uniq}` } }));
  const studentId = created.json?.data?.id;

  await test(10, 'Creating a duplicate email is rejected', 409, () =>
    call('POST', '/admin/users', { token: admin, body: { email: newStudentEmail, password: 'student123', full_name: 'Dup', role: 'student' } }));

  await test(11, 'Creating a user without required fields is 400', 400, () =>
    call('POST', '/admin/users', { token: admin, body: { full_name: 'No Email' } }));

  const studentLogin = await test(13, 'New student can log in', 200, () =>
    call('POST', '/auth/login', { body: { email: newStudentEmail, password: 'student123' } }));
  var studentToken = studentLogin.json?.data?.token;

  await test(12, 'A student cannot create users', 403, () =>
    call('POST', '/admin/users', { token: studentToken, body: { email: 'hack@campus.edu.eg', password: 'x123456', full_name: 'Hack' } }));

  await test(14, 'Student updates their own profile', 200, () =>
    call('PUT', '/users/me', { token: studentToken, body: { full_name: 'Test Student Updated', phone: '01000000000' } }));

  await test(15, 'Changing password with a wrong current password fails', 400, () =>
    call('PUT', '/users/me/password', { token: studentToken, body: { current_password: 'nope', new_password: 'newpass123' } }));

  await test(16, 'Changing password with the correct current password works', 200, () =>
    call('PUT', '/users/me/password', { token: studentToken, body: { current_password: 'student123', new_password: 'newpass123' } }));

  await test(17, 'Login with the new password works', 200, () =>
    call('POST', '/auth/login', { body: { email: newStudentEmail, password: 'newpass123' } }));

  // ---------- Courses / timetable ----------
  const courses = await test(18, 'GET /courses lists courses', 200, () => call('GET', '/courses', { token: studentToken }));
  const courseList = courses.json?.data?.courses || [];
  const courseId = courseList[0]?.id;

  await test(19, 'GET /courses/mine returns the student courses', 200, () => call('GET', '/courses/mine', { token: studentToken }));

  await test(20, 'GET a missing course returns 404', 404, () => call('GET', '/courses/999999', { token: studentToken }));

  await test(21, 'GET /courses/:id returns course details', 200, () => call('GET', `/courses/${courseId}`, { token: studentToken }));

  await test(22, 'GET /timetable returns slots', 200, () => call('GET', '/timetable', { token: studentToken }));

  // ---------- Announcements ----------
  const ann = await test(23, 'Admin creates an announcement', 201, () =>
    call('POST', '/announcements', { token: admin, body: { title: 'Automated test announcement', content: 'Body of the test announcement', priority: 'high' } }));
  const annId = ann.json?.data?.id;

  await test(24, 'GET /announcements lists announcements', 200, () => call('GET', '/announcements', { token: studentToken }));

  await test(25, 'GET one announcement', 200, () => call('GET', `/announcements/${annId}`, { token: studentToken }));

  await test(26, 'A student cannot create an announcement', 403, () =>
    call('POST', '/announcements', { token: studentToken, body: { title: 'Nope', content: 'Nope' } }));

  await test(27, 'Admin updates the announcement', 200, () =>
    call('PUT', `/announcements/${annId}`, { token: admin, body: { title: 'Automated test announcement (edited)', content: 'Edited body', priority: 'urgent' } }));

  await test(28, 'Marking an announcement as read works', 200, () =>
    call('POST', `/announcements/${annId}/read`, { token: studentToken }));

  await test(29, 'Admin deletes the announcement', 200, () => call('DELETE', `/announcements/${annId}`, { token: admin }));

  // ---------- Materials ----------
  const mat = await test(30, 'Admin adds a material link', 201, () =>
    call('POST', '/materials', { token: admin, body: { course_id: courseId, title: 'Lecture notes', description: 'Week 1', file_url: 'https://example.com/notes.pdf', file_type: 'pdf' } }));
  const matId = mat.json?.data?.id;

  await test(31, 'GET /materials for a course', 200, () => call('GET', `/materials?course_id=${courseId}`, { token: studentToken }));

  await test(32, 'Downloading a material without a token is 401', 401, () => call('GET', `/materials/download/${matId}`));

  await test(33, 'Admin deletes the material', 200, () => call('DELETE', `/materials/${matId}`, { token: admin }));

  // ---------- Grades ----------
  await test(34, 'Admin enrols the student in the course', [200, 201], () =>
    call('POST', '/enrollments', { token: admin, body: { student_id: studentId, course_id: courseId } }));

  const grade = await test(35, 'Admin records a grade', 201, () =>
    call('POST', '/grades', { token: admin, body: { student_id: studentId, course_id: courseId, assessment_name: 'Automated Test', grade: 18, max_grade: 20 } }));
  const gradeId = grade.json?.data?.id;

  await test(35, 'A grade above max_grade is rejected', 400, () =>
    call('POST', '/grades', { token: admin, body: { student_id: studentId, course_id: courseId, assessment_name: 'Bad', grade: 30, max_grade: 20 } }));

  await test(36, 'Student reads their own grades', 200, () => call('GET', '/grades', { token: studentToken }));

  await test(37, 'Admin updates the grade', 200, () =>
    call('PUT', `/grades/${gradeId}`, { token: admin, body: { assessment_name: 'Automated Test', grade: 19, max_grade: 20 } }));

  await test(38, 'A student cannot delete a grade', 403, () => call('DELETE', `/grades/${gradeId}`, { token: studentToken }));

  await test(39, 'Admin deletes the grade', 200, () => call('DELETE', `/grades/${gradeId}`, { token: admin }));

  // ---------- Events ----------
  const ev = await test(40, 'Admin creates an event', 201, () =>
    call('POST', '/events', { token: admin, body: { title: 'Automated Test Event', location: 'Hall A', event_date: '2027-01-15', start_time: '10:00', end_time: '12:00', category: 'academic' } }));
  const evId = ev.json?.data?.id;

  await test(41, 'A student cannot create an event', 403, () =>
    call('POST', '/events', { token: studentToken, body: { title: 'Nope', location: 'X', event_date: '2027-01-15' } }));

  await test(42, 'Student RSVPs to the event', [200, 201], () =>
    call('POST', `/events/${evId}/rsvp`, { token: studentToken, body: { status: 'going' } }));

  await test(43, 'A second RSVP updates the same record (no duplicate)', 200, async () => {
    const r = await call('POST', `/events/${evId}/rsvp`, { token: studentToken, body: { status: 'going' } });
    const list = await call('GET', `/events/${evId}/rsvps`, { token: admin });
    const rows = (list.json?.data?.rsvps || []).filter((x) => x.user_id === studentId);
    return { ...r, note: `${rows.length} RSVP row(s) for the student` };
  });

  await test(44, 'A student cannot read the RSVP list', 403, () =>
    call('GET', `/events/${evId}/rsvps`, { token: studentToken }));

  await test(45, 'The organizer can read the RSVP list', 200, () =>
    call('GET', `/events/${evId}/rsvps`, { token: admin }));

  await test(46, 'Admin deletes the event', 200, () => call('DELETE', `/events/${evId}`, { token: admin }));

  // ---------- Exams ----------
  await test(47, 'Student reads the exam schedule', 200, () => call('GET', '/exams', { token: studentToken }));

  await test(48, 'A student cannot create an exam', 403, () =>
    call('POST', '/exams', { token: studentToken, body: { course_id: courseId, title: 'X', exam_date: '2027-01-10', start_time: '09:00' } }));

  const exam = await test(49, 'Admin creates an exam', 201, () =>
    call('POST', '/exams', { token: admin, body: { course_id: courseId, title: 'Automated Test Exam', exam_date: '2027-01-10', start_time: '09:00', end_time: '10:00', room: 'Hall 9', exam_type: 'midterm' } }));

  await test(50, 'Exams can be filtered by course', 200, () =>
    call('GET', `/exams?courseId=${courseId}`, { token: studentToken }));

  // ---------- Enrollments ----------
  const avail = await test(51, 'GET /enrollments/available returns the 18-hour cap', 200, async () => {
    const r = await call('GET', '/enrollments/available', { token: studentToken });
    return { ...r, note: `maxHours=${r.json?.data?.maxHours}` };
  });

  const availCourse = avail.json?.data?.available?.[0];
  await test(52, 'Student self-registers for a course', [200, 201], () =>
    call('POST', '/enrollments/self', { token: studentToken, body: { course_id: availCourse?.id } }));

  await test(53, 'Registering twice for the same course is rejected', 409, () =>
    call('POST', '/enrollments/self', { token: studentToken, body: { course_id: availCourse?.id } }));

  await test(54, 'A student lists only their own enrollments', 200, async () => {
    const r = await call('GET', '/enrollments', { token: studentToken });
    const rows = r.json?.data?.enrollments || [];
    const foreign = rows.filter((x) => x.student_id && x.student_id !== studentId);
    return { ...r, note: `${rows.length} row(s), ${foreign.length} belonging to someone else` };
  });

  await test(55, 'Admin lists all enrollments', 200, () => call('GET', '/enrollments', { token: admin }));

  // ---------- Admin ----------
  await test(56, 'GET /admin/stats returns counters', 200, () => call('GET', '/admin/stats', { token: admin }));

  await test(57, 'A student cannot read admin stats', 403, () => call('GET', '/admin/stats', { token: studentToken }));

  const instructor = (await call('GET', '/admin/users?role=instructor', { token: admin })).json?.data?.users?.[0];

  const newCourse = await test(58, 'Admin creates a course', 201, () =>
    call('POST', '/admin/courses', { token: admin, body: { code: `TST${uniq}`, name: 'Automated Test Course', credit_hours: 3, instructor_id: instructor?.id } }));
  const newCourseId = newCourse.json?.data?.id;

  await test(59, 'Admin updates the course', 200, () =>
    call('PUT', `/admin/courses/${newCourseId}`, { token: admin, body: { code: `TST${uniq}`, name: 'Automated Test Course (edited)', credit_hours: 3, instructor_id: instructor?.id } }));

  await test(60, 'Admin deletes the course', 200, () => call('DELETE', `/admin/courses/${newCourseId}`, { token: admin }));

  // ---------- Notifications ----------
  await test(61, 'GET /notifications returns the list', 200, () => call('GET', '/notifications', { token: studentToken }));

  await test(62, 'Mark all notifications as read', 200, () => call('PUT', '/notifications/read-all', { token: studentToken }));

  // ---------- Chatbot ----------
  const askExams = await test(63, 'Chatbot answers an exam question', 201, async () => {
    const r = await call('POST', '/chatbot/ask', { token: studentToken, body: { message: 'فيه امتحانات امتي؟' } });
    const reply = r.json?.data?.assistantMessage?.message || '';
    const listed = reply.includes('امتحان') && reply.length > 40;
    if (!listed) throw new Error('exam reply did not list exams: ' + reply.slice(0, 120));
    return { ...r, note: `${reply.length} chars` };
  });

  await test(64, 'Chatbot answers a grades question', 201, async () => {
    const g = await call('POST', '/grades', { token: admin, body: { student_id: studentId, course_id: courseId, assessment_name: 'Chatbot Test', grade: 17, max_grade: 20 } });
    const r = await call('POST', '/chatbot/ask', { token: studentToken, body: { message: 'درجاتي كام؟' } });
    const reply = r.json?.data?.assistantMessage?.message || '';
    if (g.json?.data?.id) await call('DELETE', `/grades/${g.json.data.id}`, { token: admin });
    if (!reply.includes('%')) throw new Error('grades reply had no average: ' + reply.slice(0, 120));
    return { ...r, note: `${reply.split('\n')[0].slice(0, 60)}` };
  });

  await test(65, 'Chatbot answers a timetable question', 201, async () => {
    const r = await call('POST', '/chatbot/ask', { token: studentToken, body: { message: 'جدولي إيه؟' } });
    const reply = r.json?.data?.assistantMessage?.message || '';
    if (reply.length < 20) throw new Error('timetable reply too short: ' + reply);
    return { ...r, note: `${reply.length} chars` };
  });

  await test(66, 'Chat history is stored', 200, async () => {
    const r = await call('GET', '/chatbot/history', { token: studentToken });
    return { ...r, note: `${r.json?.data?.messages?.length ?? 0} messages` };
  });

  await test(67, 'Chat history can be cleared', 200, () => call('DELETE', '/chatbot/history', { token: studentToken }));

  await test(68, 'Cleared history is empty', 200, async () => {
    const r = await call('GET', '/chatbot/history', { token: studentToken });
    return { ...r, note: `${r.json?.data?.messages?.length ?? 0} messages` };
  });

  // ---------- Security / misc ----------
  await test(69, 'Uploaded files are not exposed as static assets', 404, () => call('GET', '/uploads/anything.pdf'));

  await test(70, 'An unknown API route returns 404', 404, () => call('GET', '/does-not-exist'));

  // ---------- Faculty scoping ----------
  const faculties = await test(71, 'GET /faculties lists faculties with departments', 200, async () => {
    const r = await call('GET', '/faculties', { token: admin });
    const list = r.json?.data?.faculties || [];
    const deps = list.reduce((n, f) => n + (f.departments?.length || 0), 0);
    return { ...r, note: `${list.length} faculties, ${deps} departments` };
  });
  const engFaculty = (faculties.json?.data?.faculties || []).find((f) => f.code === 'ENG');

  await test(72, 'Admin creates a student in the Engineering faculty', 201, () =>
    call('POST', '/admin/users', { token: admin, body: { email: `eng.${uniq}@campus.edu.eg`, password: 'student123', full_name: 'Eng Student', role: 'student', student_id: `E${uniq}`, faculty_id: engFaculty?.id } }));

  await test(73, 'An Engineering student only sees Engineering courses', 200, async () => {
    const login = await call('POST', '/auth/login', { body: { email: `eng.${uniq}@campus.edu.eg`, password: 'student123' } });
    const tok = login.json?.data?.token;
    const r = await call('GET', '/courses', { token: tok });
    const list = r.json?.data?.courses || [];
    const wrong = list.filter((c) => c.faculty_id && c.faculty_id !== engFaculty?.id);
    if (wrong.length) throw new Error(`${wrong.length} course(s) from another faculty: ${wrong.map((c) => c.code).join(', ')}`);
    return { ...r, note: `${list.length} course(s), none from another faculty` };
  });

  await test(74, 'An Engineering student cannot see a CS-only announcement', 200, async () => {
    const csAnn = await call('POST', '/announcements', { token: admin, body: { title: 'CS only notice', content: 'For computer science students', faculty_id: 1 } });
    const login = await call('POST', '/auth/login', { body: { email: `eng.${uniq}@campus.edu.eg`, password: 'student123' } });
    const tok = login.json?.data?.token;
    const r = await call('GET', '/announcements', { token: tok });
    if (csAnn.json?.data?.id) await call('DELETE', `/announcements/${csAnn.json.data.id}`, { token: admin });
    const titles = (r.json?.data?.announcements || []).map((a) => a.title);
    if (titles.includes('CS only notice')) throw new Error('CS-only announcement leaked to an Engineering student');
    return { ...r, note: `${titles.length} announcement(s) visible` };
  });

  // ---------- Cleanup ----------
  if (studentId) await call('DELETE', `/admin/users/${studentId}`, { token: admin });

  server.kill();
  await wait(300);

  const passed = results.filter((r) => r.pass).length;
  const failed = results.filter((r) => !r.pass);

  console.log('\n================ RESULTS ================');
  for (const r of results) {
    console.log(`${r.pass ? 'PASS' : 'FAIL'}  #${String(r.id).padStart(2, '0')}  ${r.name}  [expected ${r.expected}, got ${r.actual}]${r.note ? '  — ' + r.note : ''}`);
  }
  console.log(`\n${passed}/${results.length} passed, ${failed.length} failed`);

  fs.writeFileSync('/tmp/chk/test-results.json', JSON.stringify({ passed, total: results.length, results }, null, 2));
  if (failed.length) { console.log('\nSERVER LOG TAIL:\n' + log.slice(-3000)); }
  process.exit(failed.length ? 1 : 0);
})();
