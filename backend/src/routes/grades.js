const express = require('express');
const router = express.Router();
const { db } = require('../config/database');
const { authenticateToken } = require('../middleware/auth');
const { authorizeRoles } = require('../middleware/roleAuth');

// GET /api/grades
router.get('/', authenticateToken, (req, res) => {
  try {
    const { courseId, studentId, semester } = req.query;
    const conditions = [];
    const params = [];

    if (req.user.role === 'student') {
      conditions.push('g.student_id = ?');
      params.push(req.user.id);
    } else if (req.user.role === 'instructor') {
      conditions.push('c.instructor_id = ?');
      params.push(req.user.id);
      if (studentId) {
        conditions.push('g.student_id = ?');
        params.push(studentId);
      }
    } else if (studentId) {
      conditions.push('g.student_id = ?');
      params.push(studentId);
    }

    if (courseId) {
      conditions.push('g.course_id = ?');
      params.push(courseId);
    }
    if (semester) {
      conditions.push('g.semester = ?');
      params.push(semester);
    }

    const whereClause = conditions.length ? `WHERE ${conditions.join(' AND ')}` : '';

    const grades = db.prepare(`
      SELECT g.*, c.name AS course_name, c.code AS course_code,
             s.full_name AS student_name, s.student_id AS student_code,
             gb.full_name AS graded_by_name
      FROM grades g
      JOIN courses c ON g.course_id = c.id
      JOIN users s ON g.student_id = s.id
      LEFT JOIN users gb ON g.graded_by = gb.id
      ${whereClause}
      ORDER BY g.created_at DESC
    `).all(...params);

    return res.json({ success: true, data: { grades } });
  } catch (err) {
    console.error('Error fetching grades:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// POST /api/grades
router.post('/', authenticateToken, authorizeRoles('instructor', 'admin'), (req, res) => {
  try {
    const { student_id, course_id, assessment_name, grade, max_grade, semester = 'Fall', academic_year = '2026-2027' } = req.body;

    if (!student_id || !course_id || !assessment_name || grade === undefined || max_grade === undefined) {
      return res.status(400).json({ success: false, message: 'student_id, course_id, assessment_name, grade, and max_grade are required' });
    }

    const numGrade = Number(grade);
    const numMax = Number(max_grade);
    if (isNaN(numGrade) || isNaN(numMax) || numMax <= 0 || numGrade < 0 || numGrade > numMax) {
      return res.status(400).json({ success: false, message: 'Grade must be between 0 and max_grade (and max_grade > 0)' });
    }

    const course = db.prepare('SELECT * FROM courses WHERE id = ?').get(course_id);
    if (!course) {
      return res.status(404).json({ success: false, message: 'Course not found' });
    }

    if (req.user.role === 'instructor' && course.instructor_id !== req.user.id) {
      return res.status(403).json({ success: false, message: 'You are not authorized to grade this course' });
    }

    const enrollment = db.prepare(
      "SELECT id FROM enrollments WHERE student_id = ? AND course_id = ? AND status = 'active'"
    ).get(student_id, course_id);

    if (!enrollment) {
      return res.status(400).json({ success: false, message: 'Student is not enrolled in this course' });
    }

    const result = db.prepare(`
      INSERT INTO grades (student_id, course_id, assessment_name, grade, max_grade, graded_by, semester, academic_year)
      VALUES (?, ?, ?, ?, ?, ?, ?, ?)
    `).run(student_id, course_id, assessment_name.trim(), numGrade, numMax, req.user.id, semester, academic_year);

    // Notify student
    db.prepare(`
      INSERT INTO notifications (user_id, title, message, type, reference_id)
      VALUES (?, ?, ?, 'grade', ?)
    `).run(student_id, `New Grade Posted: ${course.code}`, `${assessment_name.trim()}: ${numGrade}/${numMax}`, result.lastInsertRowid);

    const created = db.prepare(`
      SELECT g.*, c.name AS course_name, c.code AS course_code,
             s.full_name AS student_name, s.student_id AS student_code
      FROM grades g
      JOIN courses c ON g.course_id = c.id
      JOIN users s ON g.student_id = s.id
      WHERE g.id = ?
    `).get(result.lastInsertRowid);

    return res.status(201).json({ success: true, data: created });
  } catch (err) {
    console.error('Error creating grade:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// PUT /api/grades/:id
router.put('/:id', authenticateToken, authorizeRoles('instructor', 'admin'), (req, res) => {
  try {
    const existing = db.prepare(`
      SELECT g.*, c.instructor_id
      FROM grades g
      JOIN courses c ON g.course_id = c.id
      WHERE g.id = ?
    `).get(req.params.id);

    if (!existing) {
      return res.status(404).json({ success: false, message: 'Grade not found' });
    }

    if (req.user.role === 'instructor' && existing.instructor_id !== req.user.id) {
      return res.status(403).json({ success: false, message: 'You are not authorized to update this grade' });
    }

    const { assessment_name, grade, max_grade, semester, academic_year } = req.body;
    const numGrade = grade !== undefined ? Number(grade) : existing.grade;
    const numMax = max_grade !== undefined ? Number(max_grade) : existing.max_grade;

    if (isNaN(numGrade) || isNaN(numMax) || numMax <= 0 || numGrade < 0 || numGrade > numMax) {
      return res.status(400).json({ success: false, message: 'Invalid grade or max_grade values' });
    }

    db.prepare(`
      UPDATE grades
      SET assessment_name = ?, grade = ?, max_grade = ?, semester = ?, academic_year = ?, updated_at = datetime('now')
      WHERE id = ?
    `).run(
      assessment_name ? assessment_name.trim() : existing.assessment_name,
      numGrade,
      numMax,
      semester || existing.semester,
      academic_year || existing.academic_year,
      req.params.id
    );

    const updated = db.prepare(`
      SELECT g.*, c.name AS course_name, c.code AS course_code,
             s.full_name AS student_name, s.student_id AS student_code
      FROM grades g
      JOIN courses c ON g.course_id = c.id
      JOIN users s ON g.student_id = s.id
      WHERE g.id = ?
    `).get(req.params.id);

    return res.json({ success: true, data: updated });
  } catch (err) {
    console.error('Error updating grade:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// DELETE /api/grades/:id (admin only)
router.delete('/:id', authenticateToken, authorizeRoles('admin'), (req, res) => {
  try {
    const existing = db.prepare('SELECT id FROM grades WHERE id = ?').get(req.params.id);
    if (!existing) {
      return res.status(404).json({ success: false, message: 'Grade not found' });
    }
    db.prepare('DELETE FROM grades WHERE id = ?').run(req.params.id);
    return res.json({ success: true, message: 'Grade deleted' });
  } catch (err) {
    console.error('Error deleting grade:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// GET /api/grades/students/:studentId
router.get('/students/:studentId', authenticateToken, (req, res) => {
  try {
    const targetId = parseInt(req.params.studentId, 10);
    if (req.user.role === 'student' && req.user.id !== targetId) {
      return res.status(403).json({ success: false, message: 'Students can only view their own grades' });
    }

    let query = `
      SELECT g.*, c.name AS course_name, c.code AS course_code,
             s.full_name AS student_name, s.student_id AS student_code
      FROM grades g
      JOIN courses c ON g.course_id = c.id
      JOIN users s ON g.student_id = s.id
      WHERE g.student_id = ?
    `;
    const params = [targetId];

    if (req.user.role === 'instructor') {
      query += ' AND c.instructor_id = ?';
      params.push(req.user.id);
    }

    query += ' ORDER BY g.created_at DESC';
    const grades = db.prepare(query).all(...params);
    return res.json({ success: true, data: { grades } });
  } catch (err) {
    console.error('Error fetching student grades:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

module.exports = router;
