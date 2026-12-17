const express = require('express');
const router = express.Router();
const bcrypt = require('bcryptjs');
const { db } = require('../config/database');
const { authenticateToken } = require('../middleware/auth');
const { authorizeRoles } = require('../middleware/roleAuth');

// All admin routes require authentication + admin role
router.use(authenticateToken, authorizeRoles('admin'));

// GET /api/admin/stats
router.get('/stats', (_req, res) => {
  try {
    const totalUsers = db.prepare('SELECT COUNT(*) AS count FROM users').get().count;
    const totalStudents = db.prepare("SELECT COUNT(*) AS count FROM users u JOIN roles r ON u.role_id = r.id WHERE r.name = 'student'").get().count;
    const totalInstructors = db.prepare("SELECT COUNT(*) AS count FROM users u JOIN roles r ON u.role_id = r.id WHERE r.name = 'instructor'").get().count;
    const totalAdmins = db.prepare("SELECT COUNT(*) AS count FROM users u JOIN roles r ON u.role_id = r.id WHERE r.name = 'admin'").get().count;
    const totalCourses = db.prepare('SELECT COUNT(*) AS count FROM courses').get().count;
    const totalEnrollments = db.prepare("SELECT COUNT(*) AS count FROM enrollments WHERE status = 'active'").get().count;
    const totalAnnouncements = db.prepare('SELECT COUNT(*) AS count FROM announcements').get().count;
    const upcomingEvents = db.prepare("SELECT COUNT(*) AS count FROM events WHERE event_date >= date('now')").get().count;
    const totalMaterials = db.prepare('SELECT COUNT(*) AS count FROM materials').get().count;

    return res.json({
      success: true,
      data: {
        totalUsers,
        totalStudents,
        totalInstructors,
        totalAdmins,
        totalCourses,
        totalEnrollments,
        totalAnnouncements,
        upcomingEvents,
        totalMaterials
      }
    });
  } catch (err) {
    console.error('Error fetching admin stats:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// GET /api/admin/users
router.get('/users', (req, res) => {
  try {
    const { role, search } = req.query;
    const conditions = [];
    const params = [];

    if (role) {
      conditions.push('r.name = ?');
      params.push(role);
    }
    if (search) {
      conditions.push('(u.full_name LIKE ? OR u.email LIKE ? OR u.student_id LIKE ?)');
      const pat = `%${search}%`;
      params.push(pat, pat, pat);
    }

    const whereClause = conditions.length ? `WHERE ${conditions.join(' AND ')}` : '';
    const users = db.prepare(`
      SELECT u.id, u.email, u.full_name, r.name AS role, u.student_id, u.phone, u.avatar_url,
             u.faculty_id, u.department_id,
             f.name AS faculty_name, d.name AS department_name,
             u.created_at
      FROM users u
      JOIN roles r ON u.role_id = r.id
      LEFT JOIN faculties f ON u.faculty_id = f.id
      LEFT JOIN departments d ON u.department_id = d.id
      ${whereClause}
      ORDER BY u.created_at DESC
    `).all(...params);

    return res.json({ success: true, data: { users } });
  } catch (err) {
    console.error('Error listing admin users:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// POST /api/admin/users
router.post('/users', async (req, res) => {
  try {
    const { email, password, full_name, role = 'student', student_id, phone, faculty_id, department_id } = req.body;
    if (!email || !password || !full_name) {
      return res.status(400).json({ success: false, message: 'email, password, and full_name are required' });
    }

    const dup = db.prepare('SELECT id FROM users WHERE email = ?').get(email.trim().toLowerCase());
    if (dup) {
      return res.status(409).json({ success: false, message: 'Email already exists' });
    }

    const roleRow = db.prepare('SELECT id, name FROM roles WHERE name = ?').get(role);
    if (!roleRow) {
      return res.status(400).json({ success: false, message: 'Invalid role' });
    }

    const passwordHash = await bcrypt.hash(password, 10);
    const result = db.prepare(`
      INSERT INTO users (email, password_hash, full_name, role_id, student_id, phone, faculty_id, department_id)
      VALUES (?, ?, ?, ?, ?, ?, ?, ?)
    `).run(
      email.trim().toLowerCase(),
      passwordHash,
      full_name.trim(),
      roleRow.id,
      student_id || null,
      phone || null,
      faculty_id || null,
      department_id || null
    );

    const created = db.prepare(`
      SELECT u.id, u.email, u.full_name, r.name AS role, u.student_id, u.phone, u.avatar_url,
             u.faculty_id, u.department_id, f.name AS faculty_name, d.name AS department_name, u.created_at
      FROM users u
      JOIN roles r ON u.role_id = r.id
      LEFT JOIN faculties f ON u.faculty_id = f.id
      LEFT JOIN departments d ON u.department_id = d.id
      WHERE u.id = ?
    `).get(result.lastInsertRowid);

    return res.status(201).json({ success: true, data: created });
  } catch (err) {
    console.error('Error creating user:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// PUT /api/admin/users/:id
router.put('/users/:id', (req, res) => {
  try {
    const targetId = parseInt(req.params.id, 10);
    const existing = db.prepare(`
      SELECT u.*, r.name AS role FROM users u JOIN roles r ON u.role_id = r.id WHERE u.id = ?
    `).get(targetId);

    if (!existing) {
      return res.status(404).json({ success: false, message: 'User not found' });
    }

    const { full_name, email, role, student_id, phone, faculty_id, department_id } = req.body;
    let roleId = existing.role_id;

    if (role && role !== existing.role) {
      if (targetId === req.user.id) {
        return res.status(400).json({ success: false, message: 'Cannot change your own role' });
      }
      const roleRow = db.prepare('SELECT id FROM roles WHERE name = ?').get(role);
      if (!roleRow) {
        return res.status(400).json({ success: false, message: 'Invalid role' });
      }
      roleId = roleRow.id;
    }

    db.prepare(`
      UPDATE users
      SET full_name = ?, email = ?, role_id = ?, student_id = ?, phone = ?,
          faculty_id = ?, department_id = ?, updated_at = datetime('now')
      WHERE id = ?
    `).run(
      full_name ? full_name.trim() : existing.full_name,
      email ? email.trim().toLowerCase() : existing.email,
      roleId,
      student_id !== undefined ? student_id : existing.student_id,
      phone !== undefined ? phone : existing.phone,
      faculty_id !== undefined ? faculty_id : existing.faculty_id,
      department_id !== undefined ? department_id : existing.department_id,
      targetId
    );

    const updated = db.prepare(`
      SELECT u.id, u.email, u.full_name, r.name AS role, u.student_id, u.phone, u.avatar_url,
             u.faculty_id, u.department_id, f.name AS faculty_name, d.name AS department_name, u.created_at
      FROM users u
      JOIN roles r ON u.role_id = r.id
      LEFT JOIN faculties f ON u.faculty_id = f.id
      LEFT JOIN departments d ON u.department_id = d.id
      WHERE u.id = ?
    `).get(targetId);

    return res.json({ success: true, data: updated });
  } catch (err) {
    console.error('Error updating user:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// DELETE /api/admin/users/:id
router.delete('/users/:id', (req, res) => {
  try {
    const targetId = parseInt(req.params.id, 10);
    if (targetId === req.user.id) {
      return res.status(400).json({ success: false, message: 'Cannot delete your own account' });
    }
    const existing = db.prepare('SELECT id FROM users WHERE id = ?').get(targetId);
    if (!existing) {
      return res.status(404).json({ success: false, message: 'User not found' });
    }
    db.prepare('DELETE FROM users WHERE id = ?').run(targetId);
    return res.json({ success: true, message: 'User deleted' });
  } catch (err) {
    console.error('Error deleting user:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// GET /api/admin/courses
router.get('/courses', (req, res) => {
  try {
    const { search } = req.query;
    let query = `
      SELECT c.*, u.full_name AS instructor_name, f.name AS faculty_name,
             (SELECT COUNT(*) FROM enrollments e WHERE e.course_id = c.id AND e.status = 'active') AS enrollment_count
      FROM courses c
      LEFT JOIN users u ON c.instructor_id = u.id
      LEFT JOIN faculties f ON c.faculty_id = f.id
    `;
    const params = [];
    if (search) {
      query += ' WHERE c.name LIKE ? OR c.code LIKE ?';
      const pat = `%${search}%`;
      params.push(pat, pat);
    }
    query += ' ORDER BY c.code ASC';

    const courses = db.prepare(query).all(...params);
    return res.json({ success: true, data: { courses } });
  } catch (err) {
    console.error('Error listing admin courses:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// POST /api/admin/courses
router.post('/courses', (req, res) => {
  try {
    const { code, name, description, credit_hours = 3, faculty_id = 1, instructor_id, semester = 'Fall', year = 2026 } = req.body;
    if (!code || !name || !instructor_id) {
      return res.status(400).json({ success: false, message: 'code, name, and instructor_id are required' });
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
      FROM courses c LEFT JOIN users u ON c.instructor_id = u.id LEFT JOIN faculties f ON c.faculty_id = f.id
      WHERE c.id = ?
    `).get(result.lastInsertRowid);

    return res.status(201).json({ success: true, data: created });
  } catch (err) {
    console.error('Error creating admin course:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// PUT /api/admin/courses/:id
router.put('/courses/:id', (req, res) => {
  try {
    const existing = db.prepare('SELECT * FROM courses WHERE id = ?').get(req.params.id);
    if (!existing) {
      return res.status(404).json({ success: false, message: 'Course not found' });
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
      FROM courses c LEFT JOIN users u ON c.instructor_id = u.id LEFT JOIN faculties f ON c.faculty_id = f.id
      WHERE c.id = ?
    `).get(req.params.id);

    return res.json({ success: true, data: updated });
  } catch (err) {
    console.error('Error updating admin course:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// DELETE /api/admin/courses/:id
router.delete('/courses/:id', (req, res) => {
  try {
    const existing = db.prepare('SELECT id FROM courses WHERE id = ?').get(req.params.id);
    if (!existing) {
      return res.status(404).json({ success: false, message: 'Course not found' });
    }
    db.prepare('DELETE FROM courses WHERE id = ?').run(req.params.id);
    return res.json({ success: true, message: 'Course deleted' });
  } catch (err) {
    console.error('Error deleting admin course:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

module.exports = router;
