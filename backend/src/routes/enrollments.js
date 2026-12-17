const express = require('express');
const router = express.Router();
const { db } = require('../config/database');
const { authenticateToken } = require('../middleware/auth');
const { authorizeRoles } = require('../middleware/roleAuth');

// GET /api/enrollments
router.get('/', authenticateToken, (req, res) => {
  try {
    let query = `
      SELECT e.*, u.full_name AS student_name, u.email AS student_email, u.student_id AS student_code,
             c.name AS course_name, c.code AS course_code
      FROM enrollments e
      JOIN users u ON e.student_id = u.id
      JOIN courses c ON e.course_id = c.id
    `;
    const params = [];

    if (req.user.role === 'student') {
      query += ' WHERE e.student_id = ?';
      params.push(req.user.id);
    } else if (req.user.role === 'instructor') {
      query += ' WHERE c.instructor_id = ?';
      params.push(req.user.id);
    }

    query += ' ORDER BY e.enrolled_at DESC';
    const enrollments = db.prepare(query).all(...params);
    return res.json({ success: true, data: { enrollments } });
  } catch (err) {
    console.error('Error listing enrollments:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// POST /api/enrollments (admin only)
router.post('/', authenticateToken, authorizeRoles('admin'), (req, res) => {
  try {
    const { student_id, course_id, status = 'active' } = req.body;
    if (!student_id || !course_id) {
      return res.status(400).json({ success: false, message: 'student_id and course_id are required' });
    }

    const student = db.prepare(`
      SELECT u.id FROM users u JOIN roles r ON u.role_id = r.id WHERE u.id = ? AND r.name = 'student'
    `).get(student_id);
    if (!student) {
      return res.status(400).json({ success: false, message: 'Valid student_id is required' });
    }

    const course = db.prepare('SELECT id FROM courses WHERE id = ?').get(course_id);
    if (!course) {
      return res.status(404).json({ success: false, message: 'Course not found' });
    }

    const dup = db.prepare('SELECT id FROM enrollments WHERE student_id = ? AND course_id = ?').get(student_id, course_id);
    if (dup) {
      return res.status(409).json({ success: false, message: 'Student is already enrolled in this course' });
    }

    const result = db.prepare(`
      INSERT INTO enrollments (student_id, course_id, status) VALUES (?, ?, ?)
    `).run(student_id, course_id, status);

    const created = db.prepare(`
      SELECT e.*, u.full_name AS student_name, u.student_id AS student_code,
             c.name AS course_name, c.code AS course_code
      FROM enrollments e
      JOIN users u ON e.student_id = u.id
      JOIN courses c ON e.course_id = c.id
      WHERE e.id = ?
    `).get(result.lastInsertRowid);

    return res.status(201).json({ success: true, data: created });
  } catch (err) {
    console.error('Error creating enrollment:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// PUT /api/enrollments/:id (admin only)
router.put('/:id', authenticateToken, authorizeRoles('admin'), (req, res) => {
  try {
    const { status } = req.body;
    if (!['active', 'dropped', 'completed'].includes(status)) {
      return res.status(400).json({ success: false, message: 'Invalid status' });
    }

    const existing = db.prepare('SELECT id FROM enrollments WHERE id = ?').get(req.params.id);
    if (!existing) {
      return res.status(404).json({ success: false, message: 'Enrollment not found' });
    }

    db.prepare('UPDATE enrollments SET status = ? WHERE id = ?').run(status, req.params.id);
    const updated = db.prepare('SELECT * FROM enrollments WHERE id = ?').get(req.params.id);
    return res.json({ success: true, data: updated });
  } catch (err) {
    console.error('Error updating enrollment:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// DELETE /api/enrollments/:id (admin only)
router.delete('/:id', authenticateToken, authorizeRoles('admin'), (req, res) => {
  try {
    const existing = db.prepare('SELECT id FROM enrollments WHERE id = ?').get(req.params.id);
    if (!existing) {
      return res.status(404).json({ success: false, message: 'Enrollment not found' });
    }
    db.prepare('DELETE FROM enrollments WHERE id = ?').run(req.params.id);
    return res.json({ success: true, message: 'Enrollment deleted' });
  } catch (err) {
    console.error('Error deleting enrollment:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// GET /api/enrollments/course/:courseId
router.get('/course/:courseId', authenticateToken, authorizeRoles('admin', 'instructor'), (req, res) => {
  try {
    const enrollments = db.prepare(`
      SELECT e.*, u.full_name AS student_name, u.email AS student_email, u.student_id AS student_code,
             c.name AS course_name, c.code AS course_code
      FROM enrollments e
      JOIN users u ON e.student_id = u.id
      JOIN courses c ON e.course_id = c.id
      WHERE e.course_id = ?
      ORDER BY u.full_name ASC
    `).all(req.params.courseId);

    return res.json({ success: true, data: { enrollments } });
  } catch (err) {
    console.error('Error fetching course enrollments:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});
// ── Student self-registration ────────────────────────────────────────────────

const MAX_CREDIT_HOURS = 18;

// GET /api/enrollments/available
router.get('/available', authenticateToken, (req, res) => {
  try {
    const enrolled = db.prepare(`
      SELECT c.id, c.code, c.name, c.credit_hours
      FROM enrollments e
      JOIN courses c ON e.course_id = c.id
      WHERE e.student_id = ? AND e.status = 'active'
      ORDER BY c.code ASC
    `).all(req.user.id);

    const usedHours = enrolled.reduce((sum, c) => sum + (c.credit_hours || 0), 0);

    const me = db.prepare('SELECT faculty_id FROM users WHERE id = ?').get(req.user.id);
    const facultyClause = me && me.faculty_id ? ' AND c.faculty_id = ?' : '';
    const availableParams = facultyClause ? [req.user.id, me.faculty_id] : [req.user.id];

    const available = db.prepare(`
      SELECT c.*, u.full_name AS instructor_name, f.name AS faculty_name,
             (SELECT COUNT(*) FROM enrollments e2
               WHERE e2.course_id = c.id AND e2.status = 'active') AS enrollment_count
      FROM courses c
      LEFT JOIN users u ON c.instructor_id = u.id
      LEFT JOIN faculties f ON c.faculty_id = f.id
      WHERE c.id NOT IN (
        SELECT course_id FROM enrollments WHERE student_id = ? AND status = 'active'
      )${facultyClause}
      ORDER BY c.code ASC
    `).all(...availableParams);

    const sections = db.prepare(`
      SELECT s.*, u.full_name AS instructor_name,
             (SELECT COUNT(*) FROM enrollments e3
               WHERE e3.section_id = s.id AND e3.status = 'active') AS seats_taken
      FROM course_sections s
      LEFT JOIN users u ON s.instructor_id = u.id
      ORDER BY s.course_id, s.group_code
    `).all();

    return res.json({
      success: true,
      data: { enrolled, available, sections, usedHours, maxHours: MAX_CREDIT_HOURS }
    });
  } catch (err) {
    console.error('Error loading available courses:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// POST /api/enrollments/self
router.post('/self', authenticateToken, authorizeRoles('student'), (req, res) => {
  try {
    const { course_id, section_id } = req.body;
    if (!course_id) {
      return res.status(400).json({ success: false, message: 'course_id is required' });
    }

    const course = db.prepare('SELECT * FROM courses WHERE id = ?').get(course_id);
    if (!course) {
      return res.status(404).json({ success: false, message: 'Course not found' });
    }

    const already = db.prepare(
      'SELECT id FROM enrollments WHERE student_id = ? AND course_id = ?'
    ).get(req.user.id, course_id);
    if (already) {
      return res.status(409).json({ success: false, message: 'You are already registered for this course' });
    }

    const usedHours = db.prepare(`
      SELECT COALESCE(SUM(c.credit_hours), 0) AS hours
      FROM enrollments e JOIN courses c ON e.course_id = c.id
      WHERE e.student_id = ? AND e.status = 'active'
    `).get(req.user.id).hours;

    if (usedHours + (course.credit_hours || 0) > MAX_CREDIT_HOURS) {
      return res.status(400).json({
        success: false,
        message: 'Registering for ' + course.code + ' would exceed the ' + MAX_CREDIT_HOURS +
          ' credit hour limit (you have ' + usedHours + ' now)'
      });
    }

    if (section_id) {
      const section = db.prepare(
        'SELECT * FROM course_sections WHERE id = ? AND course_id = ?'
      ).get(section_id, course_id);
      if (!section) {
        return res.status(400).json({ success: false, message: 'That section does not belong to this course' });
      }
      const taken = db.prepare(
        "SELECT COUNT(*) AS c FROM enrollments WHERE section_id = ? AND status = 'active'"
      ).get(section_id).c;
      if (taken >= section.seats_total) {
        return res.status(409).json({ success: false, message: 'Section ' + section.group_code + ' is full' });
      }
    }

    const info = db.prepare(
      'INSERT INTO enrollments (student_id, course_id, section_id, status) VALUES (?, ?, ?, ?)'
    ).run(req.user.id, course_id, section_id || null, 'active');

    return res.status(201).json({
      success: true,
      data: {
        id: info.lastInsertRowid,
        student_id: req.user.id,
        course_id: course_id,
        status: 'active',
        course_name: course.name,
        course_code: course.code
      }
    });
  } catch (err) {
    console.error('Error registering for course:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});
module.exports = router;
