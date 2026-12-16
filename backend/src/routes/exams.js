const express = require('express');
const router = express.Router();
const { db } = require('../config/database');
const { authenticateToken } = require('../middleware/auth');
const { authorizeRoles } = require('../middleware/roleAuth');

// GET /api/exams
router.get('/', authenticateToken, (req, res) => {
  try {
    const { courseId } = req.query;
    const conditions = [];
    const params = [];

    if (req.user.role === 'student') {
      conditions.push(`EXISTS (
        SELECT 1 FROM enrollments en
        WHERE en.course_id = e.course_id
          AND en.student_id = ?
          AND en.status = 'active'
      )`);
      params.push(req.user.id);
    } else if (req.user.role === 'instructor') {
      conditions.push('c.instructor_id = ?');
      params.push(req.user.id);
    }

    if (courseId) {
      conditions.push('e.course_id = ?');
      params.push(courseId);
    }

    const whereClause = conditions.length ? `WHERE ${conditions.join(' AND ')}` : '';

    const exams = db.prepare(`
      SELECT e.*, c.name AS course_name, c.code AS course_code
      FROM exams e
      JOIN courses c ON e.course_id = c.id
      ${whereClause}
      ORDER BY e.exam_date, e.start_time
    `).all(...params);

    return res.json({ success: true, data: { exams } });
  } catch (err) {
    console.error('Error fetching exams:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});
// POST /api/exams
router.post('/', authenticateToken, authorizeRoles('instructor', 'admin'), (req, res) => {
  try {
    const { course_id, title, exam_date, start_time, end_time, room, exam_type = 'final' } = req.body;

    if (!course_id || !title || !exam_date || !start_time) {
      return res.status(400).json({
        success: false,
        message: 'course_id, title, exam_date and start_time are required',
      });
    }

    const course = db.prepare('SELECT * FROM courses WHERE id = ?').get(course_id);
    if (!course) {
      return res.status(404).json({ success: false, message: 'Course not found' });
    }

    if (req.user.role === 'instructor' && course.instructor_id !== req.user.id) {
      return res.status(403).json({
        success: false,
        message: 'You are not authorized to add exams for this course',
      });
    }

    const result = db.prepare(`
      INSERT INTO exams (course_id, title, exam_date, start_time, end_time, room, exam_type)
      VALUES (?, ?, ?, ?, ?, ?, ?)
    `).run(course_id, title.trim(), exam_date, start_time, end_time || null, room || null, exam_type);

    const created = db.prepare(`
      SELECT e.*, c.name AS course_name, c.code AS course_code
      FROM exams e
      JOIN courses c ON e.course_id = c.id
      WHERE e.id = ?
    `).get(result.lastInsertRowid);

    return res.status(201).json({ success: true, data: created });
  } catch (err) {
    console.error('Error creating exam:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

module.exports = router;