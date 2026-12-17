const express = require('express');
const router = express.Router();
const { db } = require('../config/database');
const { authenticateToken, optionalAuth } = require('../middleware/auth');
const { authorizeRoles } = require('../middleware/roleAuth');

// GET /api/courses - List all courses with optional search & filters
router.get('/', optionalAuth, (req, res) => {
  try {
    const { search, facultyId, semester, year, page = 1, limit = 50 } = req.query;
    const pageNum = Math.max(1, parseInt(page, 10) || 1);
    const limitNum = Math.max(1, Math.min(100, parseInt(limit, 10) || 50));
    const offset = (pageNum - 1) * limitNum;

    const conditions = [];
    const params = [];

    if (search) {
      conditions.push('(c.name LIKE ? OR c.code LIKE ? OR c.description LIKE ?)');
      const pat = `%${search}%`;
      params.push(pat, pat, pat);
    }
    if (facultyId) {
      conditions.push('c.faculty_id = ?');
      params.push(facultyId);
    }
    // A student is scoped to their own faculty; staff see everything.
    if (req.user && req.user.role === 'student') {
      const me = db.prepare('SELECT faculty_id FROM users WHERE id = ?').get(req.user.id);
      if (me && me.faculty_id) {
        conditions.push('c.faculty_id = ?');
        params.push(me.faculty_id);
      }
    }
    if (semester) {
      conditions.push('c.semester = ?');
      params.push(semester);
    }
    if (year) {
      conditions.push('c.year = ?');
      params.push(parseInt(year, 10));
    }

    const whereClause = conditions.length ? `WHERE ${conditions.join(' AND ')}` : '';

    const { total } = db.prepare(`SELECT COUNT(*) AS total FROM courses c ${whereClause}`).get(...params);

    const courses = db.prepare(`
      SELECT
        c.*,
        u.full_name AS instructor_name,
        u.email AS instructor_email,
        f.name AS faculty_name,
        (SELECT COUNT(*) FROM enrollments e WHERE e.course_id = c.id AND e.status = 'active') AS enrollment_count
      FROM courses c
      LEFT JOIN users u ON c.instructor_id = u.id
      LEFT JOIN faculties f ON c.faculty_id = f.id
      ${whereClause}
      ORDER BY c.code ASC
      LIMIT ? OFFSET ?
    `).all(...params, limitNum, offset);

    return res.json({
      success: true,
      data: { courses, total, page: pageNum, totalPages: Math.ceil(total / limitNum) }
    });
  } catch (err) {
    console.error('Error listing courses:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// GET /api/courses/mine - Courses for authenticated user
router.get('/mine', authenticateToken, (req, res) => {
  try {
    let courses;
    if (req.user.role === 'student') {
      courses = db.prepare(`
        SELECT
          c.*,
          u.full_name AS instructor_name,
          u.email AS instructor_email,
          f.name AS faculty_name,
          e.status AS enrollment_status,
          (SELECT COUNT(*) FROM enrollments e2 WHERE e2.course_id = c.id AND e2.status = 'active') AS enrollment_count
        FROM enrollments e
        JOIN courses c ON e.course_id = c.id
        LEFT JOIN users u ON c.instructor_id = u.id
        LEFT JOIN faculties f ON c.faculty_id = f.id
        WHERE e.student_id = ? AND e.status = 'active'
        ORDER BY c.code ASC
      `).all(req.user.id);
    } else if (req.user.role === 'instructor') {
      courses = db.prepare(`
        SELECT
          c.*,
          u.full_name AS instructor_name,
          u.email AS instructor_email,
          f.name AS faculty_name,
          (SELECT COUNT(*) FROM enrollments e WHERE e.course_id = c.id AND e.status = 'active') AS enrollment_count
        FROM courses c
        LEFT JOIN users u ON c.instructor_id = u.id
        LEFT JOIN faculties f ON c.faculty_id = f.id
        WHERE c.instructor_id = ?
        ORDER BY c.code ASC
      `).all(req.user.id);
    } else {
      courses = db.prepare(`
        SELECT
          c.*,
          u.full_name AS instructor_name,
          u.email AS instructor_email,
          f.name AS faculty_name,
          (SELECT COUNT(*) FROM enrollments e WHERE e.course_id = c.id AND e.status = 'active') AS enrollment_count
        FROM courses c
        LEFT JOIN users u ON c.instructor_id = u.id
        LEFT JOIN faculties f ON c.faculty_id = f.id
        ORDER BY c.code ASC
      `).all();
    }

    return res.json({ success: true, data: { courses, total: courses.length } });
  } catch (err) {
    console.error('Error fetching my courses:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// GET /api/courses/:id
router.get('/:id', optionalAuth, (req, res) => {
  try {
    const course = db.prepare(`
      SELECT
        c.*,
        u.full_name AS instructor_name,
        u.email AS instructor_email,
        f.name AS faculty_name,
        (SELECT COUNT(*) FROM enrollments e WHERE e.course_id = c.id AND e.status = 'active') AS enrollment_count
      FROM courses c
      LEFT JOIN users u ON c.instructor_id = u.id
      LEFT JOIN faculties f ON c.faculty_id = f.id
      WHERE c.id = ?
    `).get(req.params.id);

    if (!course) {
      return res.status(404).json({ success: false, message: 'Course not found' });
    }

    return res.json({ success: true, data: course });
  } catch (err) {
    console.error('Error fetching course:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// POST /api/courses (admin only)
router.post('/', authenticateToken, authorizeRoles('admin'), (req, res) => {
  try {
    const { code, name, description, credit_hours = 3, faculty_id = 1, instructor_id, semester = 'Fall', year = 2026 } = req.body;

    if (!code || !name || !instructor_id) {
      return res.status(400).json({ success: false, message: 'Code, name, and instructor_id are required' });
    }

    const instructor = db.prepare(`
      SELECT u.id FROM users u JOIN roles r ON u.role_id = r.id
      WHERE u.id = ? AND r.name IN ('instructor', 'admin')
    `).get(instructor_id);

    if (!instructor) {
      return res.status(400).json({ success: false, message: 'Invalid instructor_id' });
    }

    const dup = db.prepare('SELECT id FROM courses WHERE code = ?').get(code.trim().toUpperCase());
    if (dup) {
      return res.status(409).json({ success: false, message: 'Course code already exists' });
    }

    const result = db.prepare(`
      INSERT INTO courses (code, name, description, credit_hours, faculty_id, instructor_id, semester, year)
      VALUES (?, ?, ?, ?, ?, ?, ?, ?)
    `).run(code.trim().toUpperCase(), name.trim(), description || null, credit_hours, faculty_id, instructor_id, semester, year);

    const created = db.prepare(`
      SELECT c.*, u.full_name AS instructor_name, f.name AS faculty_name
      FROM courses c
      LEFT JOIN users u ON c.instructor_id = u.id
      LEFT JOIN faculties f ON c.faculty_id = f.id
      WHERE c.id = ?
    `).get(result.lastInsertRowid);

    return res.status(201).json({ success: true, data: created });
  } catch (err) {
    console.error('Error creating course:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// PUT /api/courses/:id (admin or assigned instructor)
router.put('/:id', authenticateToken, authorizeRoles('admin', 'instructor'), (req, res) => {
  try {
    const existing = db.prepare('SELECT * FROM courses WHERE id = ?').get(req.params.id);
    if (!existing) {
      return res.status(404).json({ success: false, message: 'Course not found' });
    }

    if (req.user.role === 'instructor' && existing.instructor_id !== req.user.id) {
      return res.status(403).json({ success: false, message: 'You can only update your assigned courses' });
    }

    const { code, name, description, credit_hours, faculty_id, instructor_id, semester, year } = req.body;

    db.prepare(`
      UPDATE courses
      SET code = ?, name = ?, description = ?, credit_hours = ?, faculty_id = ?, instructor_id = ?, semester = ?, year = ?, updated_at = datetime('now')
      WHERE id = ?
    `).run(
      code ? code.trim().toUpperCase() : existing.code,
      name ? name.trim() : existing.name,
      description !== undefined ? description : existing.description,
      credit_hours !== undefined ? credit_hours : existing.credit_hours,
      faculty_id !== undefined ? faculty_id : existing.faculty_id,
      instructor_id !== undefined ? instructor_id : existing.instructor_id,
      semester || existing.semester,
      year !== undefined ? year : existing.year,
      req.params.id
    );

    const updated = db.prepare(`
      SELECT c.*, u.full_name AS instructor_name, f.name AS faculty_name
      FROM courses c
      LEFT JOIN users u ON c.instructor_id = u.id
      LEFT JOIN faculties f ON c.faculty_id = f.id
      WHERE c.id = ?
    `).get(req.params.id);

    return res.json({ success: true, data: updated });
  } catch (err) {
    console.error('Error updating course:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// DELETE /api/courses/:id (admin only)
router.delete('/:id', authenticateToken, authorizeRoles('admin'), (req, res) => {
  try {
    const existing = db.prepare('SELECT id FROM courses WHERE id = ?').get(req.params.id);
    if (!existing) {
      return res.status(404).json({ success: false, message: 'Course not found' });
    }
    db.prepare('DELETE FROM courses WHERE id = ?').run(req.params.id);
    return res.json({ success: true, message: 'Course deleted successfully' });
  } catch (err) {
    console.error('Error deleting course:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// GET /api/courses/:id/enrollments
router.get('/:id/enrollments', authenticateToken, authorizeRoles('instructor', 'admin'), (req, res) => {
  try {
    const course = db.prepare('SELECT * FROM courses WHERE id = ?').get(req.params.id);
    if (!course) {
      return res.status(404).json({ success: false, message: 'Course not found' });
    }
    if (req.user.role === 'instructor' && course.instructor_id !== req.user.id) {
      return res.status(403).json({ success: false, message: 'Forbidden' });
    }

    const enrollments = db.prepare(`
      SELECT e.*, u.full_name AS student_name, u.email AS student_email, u.student_id AS student_code,
             c.name AS course_name, c.code AS course_code
      FROM enrollments e
      JOIN users u ON e.student_id = u.id
      JOIN courses c ON e.course_id = c.id
      WHERE e.course_id = ?
      ORDER BY u.full_name ASC
    `).all(req.params.id);

    return res.json({ success: true, data: { enrollments } });
  } catch (err) {
    console.error('Error fetching course enrollments:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// GET /api/courses/:id/materials
router.get('/:id/materials', authenticateToken, (req, res) => {
  try {
    const course = db.prepare('SELECT * FROM courses WHERE id = ?').get(req.params.id);
    if (!course) {
      return res.status(404).json({ success: false, message: 'Course not found' });
    }

    if (req.user.role === 'student') {
      const enrolled = db.prepare(
        "SELECT id FROM enrollments WHERE student_id = ? AND course_id = ? AND status = 'active'"
      ).get(req.user.id, req.params.id);
      if (!enrolled) {
        return res.status(403).json({ success: false, message: 'You are not enrolled in this course' });
      }
    }

    const materials = db.prepare(`
      SELECT m.*, u.full_name AS uploader_name, c.name AS course_name, c.code AS course_code
      FROM materials m
      LEFT JOIN users u ON m.uploaded_by = u.id
      LEFT JOIN courses c ON m.course_id = c.id
      WHERE m.course_id = ?
      ORDER BY m.created_at DESC
    `).all(req.params.id);

    return res.json({ success: true, data: { materials } });
  } catch (err) {
    console.error('Error fetching course materials:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// GET /api/courses/:id/grades
router.get('/:id/grades', authenticateToken, (req, res) => {
  try {
    const course = db.prepare('SELECT * FROM courses WHERE id = ?').get(req.params.id);
    if (!course) {
      return res.status(404).json({ success: false, message: 'Course not found' });
    }

    if (req.user.role === 'instructor' && course.instructor_id !== req.user.id) {
      return res.status(403).json({ success: false, message: 'Forbidden' });
    }

    let query = `
      SELECT g.*, c.name AS course_name, c.code AS course_code,
             u.full_name AS student_name, u.student_id AS student_code
      FROM grades g
      JOIN courses c ON g.course_id = c.id
      JOIN users u ON g.student_id = u.id
      WHERE g.course_id = ?
    `;
    const params = [req.params.id];

    if (req.user.role === 'student') {
      query += ' AND g.student_id = ?';
      params.push(req.user.id);
    }

    query += ' ORDER BY g.created_at DESC';
    const grades = db.prepare(query).all(...params);

    return res.json({ success: true, data: { grades } });
  } catch (err) {
    console.error('Error fetching course grades:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

module.exports = router;
