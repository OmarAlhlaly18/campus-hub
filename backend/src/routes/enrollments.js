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

module.exports = router;
