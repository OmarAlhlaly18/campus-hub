const express = require('express');
const router = express.Router();
const { body, validationResult } = require('express-validator');
const bcrypt = require('bcryptjs');
const { db } = require('../config/database');
const { authenticateToken } = require('../middleware/auth');
const { authorizeRoles } = require('../middleware/roleAuth');

// GET /api/users/me
router.get('/me', authenticateToken, (req, res) => {
  try {
    const user = db.prepare(`
      SELECT u.id, u.email, u.full_name, r.name AS role, u.student_id, u.phone, u.avatar_url,
             u.faculty_id, u.department_id,
             f.name AS faculty_name, d.name AS department_name,
             u.created_at, u.updated_at
      FROM users u
      JOIN roles r ON u.role_id = r.id
      LEFT JOIN faculties f ON u.faculty_id = f.id
      LEFT JOIN departments d ON u.department_id = d.id
      WHERE u.id = ?
    `).get(req.user.id);

    if (!user) {
      return res.status(404).json({ success: false, message: 'User not found' });
    }

    return res.json({ success: true, data: user });
  } catch (err) {
    console.error('Error getting profile:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// PUT /api/users/me
router.put(
  '/me',
  authenticateToken,
  [
    body('full_name').optional().trim().isLength({ min: 2, max: 100 }).withMessage('Full name must be 2-100 characters'),
    body('phone').optional({ nullable: true }).trim().isLength({ max: 30 }).withMessage('Phone number too long'),
    body('student_id').optional({ nullable: true }).trim().isLength({ max: 40 }).withMessage('Student ID too long'),
  ],
  (req, res) => {
    try {
      const errors = validationResult(req);
      if (!errors.isEmpty()) {
        return res.status(400).json({ success: false, message: errors.array()[0].msg });
      }

      const current = db.prepare('SELECT * FROM users WHERE id = ?').get(req.user.id);
      if (!current) {
        return res.status(404).json({ success: false, message: 'User not found' });
      }

      const { full_name, phone, student_id } = req.body;

      if (student_id && student_id !== current.student_id) {
        const dup = db.prepare('SELECT id FROM users WHERE student_id = ? AND id != ?').get(student_id, req.user.id);
        if (dup) {
          return res.status(409).json({ success: false, message: 'Student ID already in use' });
        }
      }

      db.prepare(`
        UPDATE users
        SET full_name = ?, phone = ?, student_id = ?, updated_at = datetime('now')
        WHERE id = ?
      `).run(
        full_name !== undefined ? full_name : current.full_name,
        phone !== undefined ? phone : current.phone,
        student_id !== undefined ? student_id : current.student_id,
        req.user.id
      );

      const updated = db.prepare(`
        SELECT u.id, u.email, u.full_name, r.name AS role, u.student_id, u.phone, u.avatar_url,
               u.faculty_id, u.department_id,
               f.name AS faculty_name, d.name AS department_name,
               u.created_at, u.updated_at
        FROM users u
        JOIN roles r ON u.role_id = r.id
        LEFT JOIN faculties f ON u.faculty_id = f.id
        LEFT JOIN departments d ON u.department_id = d.id
        WHERE u.id = ?
      `).get(req.user.id);

      return res.json({ success: true, data: updated, message: 'Profile updated successfully' });
    } catch (err) {
      console.error('Error updating profile:', err);
      return res.status(500).json({ success: false, message: 'Internal server error' });
    }
  }
);

// PUT /api/users/me/password
router.put(
  '/me/password',
  authenticateToken,
  [
    body('current_password').notEmpty().withMessage('Current password is required'),
    body('new_password').isLength({ min: 6 }).withMessage('New password must be at least 6 characters'),
  ],
  async (req, res) => {
    try {
      const errors = validationResult(req);
      if (!errors.isEmpty()) {
        return res.status(400).json({ success: false, message: errors.array()[0].msg });
      }

      const { current_password, new_password } = req.body;

      const current = db.prepare('SELECT id, password_hash FROM users WHERE id = ?').get(req.user.id);
      if (!current) {
        return res.status(404).json({ success: false, message: 'User not found' });
      }

      const isMatch = await bcrypt.compare(current_password, current.password_hash);
      if (!isMatch) {
        return res.status(400).json({ success: false, message: 'Current password is incorrect' });
      }

      const newHash = await bcrypt.hash(new_password, 10);
      db.prepare("UPDATE users SET password_hash = ?, updated_at = datetime('now') WHERE id = ?")
        .run(newHash, req.user.id);

      // A password change must not leave old sessions renewable.
      db.prepare('DELETE FROM refresh_tokens WHERE user_id = ?').run(req.user.id);

      return res.json({ success: true, message: 'Password changed successfully' });
    } catch (err) {
      console.error('Error changing password:', err);
      return res.status(500).json({ success: false, message: 'Internal server error' });
    }
  }
);
// GET /api/users (admin only)
router.get('/', authenticateToken, authorizeRoles('admin'), (req, res) => {
  try {
    const { role } = req.query;
    let query = `
      SELECT u.id, u.email, u.full_name, r.name AS role, u.student_id, u.phone, u.avatar_url, u.created_at
      FROM users u
      JOIN roles r ON u.role_id = r.id
    `;
    const params = [];
    if (role) {
      query += ' WHERE r.name = ?';
      params.push(role);
    }
    query += ' ORDER BY u.created_at DESC';

    const users = db.prepare(query).all(...params);
    return res.json({ success: true, data: { users } });
  } catch (err) {
    console.error('Error listing users:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

module.exports = router;
