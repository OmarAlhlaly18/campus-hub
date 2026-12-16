const express = require('express');
const router = express.Router();
const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');
const { body, validationResult } = require('express-validator');
const { db } = require('../config/database');
const { authenticateToken } = require('../middleware/auth');
const rateLimit = require('express-rate-limit');

const JWT_SECRET = process.env.JWT_SECRET;
if (!JWT_SECRET) throw new Error('JWT_SECRET is missing in .env');
const JWT_EXPIRATION = process.env.JWT_EXPIRATION || '24h';
const loginLimiter = rateLimit({
  windowMs: 15 * 60 * 1000,
  max: 20,
  message: { success: false, message: 'Too many login attempts. Try again in 15 minutes.' },
  standardHeaders: true,
  legacyHeaders: false,
});

// POST /api/auth/register
router.post(
  '/register',
  [
    body('full_name').trim().isLength({ min: 2, max: 100 }).withMessage('Full name must be 2-100 characters'),
    body('email').trim().isEmail().normalizeEmail().withMessage('Valid email is required'),
    body('password').isLength({ min: 6 }).withMessage('Password must be at least 6 characters'),
    body('role').optional().isIn(['student', 'instructor']).withMessage('Role must be student or instructor'),
  ],
  async (req, res) => {
    try {
      return res.status(403).json({ success: false, message: 'Registration is closed. Ask the admin to create your account.' });
      const errors = validationResult(req);
      if (!errors.isEmpty()) {
        return res.status(400).json({ success: false, message: errors.array()[0].msg, errors: errors.array() });
      }
      // Only university accounts may register.
      const signupEmail = String(req.body.email || '').trim().toLowerCase();
      if (!signupEmail.endsWith('@campus.edu.eg')) {
        return res.status(400).json({
          success: false,
          message: 'Registration requires a university email ending in @campus.edu.eg'
        });
      }

      const { full_name, email, password, role = 'student', student_id, phone } = req.body;

      // Never allow public admin registration
      if (role === 'admin') {
        return res.status(403).json({ success: false, message: 'Admin accounts cannot be created via public registration' });
      }

      const existing = db.prepare('SELECT id FROM users WHERE email = ?').get(email);
      if (existing) {
        return res.status(409).json({ success: false, message: 'Email is already registered' });
      }

      if (student_id) {
        const existingSid = db.prepare('SELECT id FROM users WHERE student_id = ?').get(student_id);
        if (existingSid) {
          return res.status(409).json({ success: false, message: 'Student/Instructor ID is already registered' });
        }
      }

      const roleRow = db.prepare('SELECT id, name FROM roles WHERE name = ?').get(role);
      if (!roleRow) {
        return res.status(400).json({ success: false, message: 'Invalid role specified' });
      }

      const passwordHash = await bcrypt.hash(password, 10);

      const result = db.prepare(`
        INSERT INTO users (email, password_hash, full_name, role_id, student_id, phone)
        VALUES (?, ?, ?, ?, ?, ?)
      `).run(email, passwordHash, full_name, roleRow.id, student_id || null, phone || null);

      const user = {
        id: result.lastInsertRowid,
        email,
        full_name,
        role: roleRow.name,
        student_id: student_id || null,
        phone: phone || null,
        avatar_url: null
      };

      const token = jwt.sign(
        { id: user.id, email: user.email, role: user.role, full_name: user.full_name },
        JWT_SECRET,
        { expiresIn: JWT_EXPIRATION }
      );

      return res.status(201).json({
        success: true,
        data: { token, user },
        message: 'Registration successful'
      });
    } catch (err) {
      console.error('Register error:', err);
      return res.status(500).json({ success: false, message: 'Internal server error' });
    }
  }
);

// POST /api/auth/login
router.post(
  '/login',
  loginLimiter,
  [
    body('email').trim().isEmail().normalizeEmail().withMessage('Valid email is required'),
    body('password').notEmpty().withMessage('Password is required'),
  ],
  async (req, res) => {
    try {
      const errors = validationResult(req);
      if (!errors.isEmpty()) {
        return res.status(400).json({ success: false, message: errors.array()[0].msg });
      }

      const { email, password } = req.body;

      const userRow = db.prepare(`
        SELECT u.*, r.name AS role
        FROM users u
        JOIN roles r ON u.role_id = r.id
        WHERE u.email = ?
      `).get(email);

      if (!userRow) {
        return res.status(401).json({ success: false, message: 'Invalid email or password' });
      }

      const isMatch = await bcrypt.compare(password, userRow.password_hash);
      if (!isMatch) {
        return res.status(401).json({ success: false, message: 'Invalid email or password' });
      }

      const user = {
        id: userRow.id,
        email: userRow.email,
        full_name: userRow.full_name,
        role: userRow.role,
        student_id: userRow.student_id,
        phone: userRow.phone,
        avatar_url: userRow.avatar_url
      };

      const token = jwt.sign(
        { id: user.id, email: user.email, role: user.role, full_name: user.full_name },
        JWT_SECRET,
        { expiresIn: JWT_EXPIRATION }
      );

      return res.json({
        success: true,
        data: { token, user },
        message: 'Login successful'
      });
    } catch (err) {
      console.error('Login error:', err);
      return res.status(500).json({ success: false, message: 'Internal server error' });
    }
  }
);

// GET /api/auth/me (alias)
router.get('/me', authenticateToken, (req, res) => {
  try {
    const userRow = db.prepare(`
      SELECT u.id, u.email, u.full_name, r.name AS role, u.student_id, u.phone, u.avatar_url, u.created_at
      FROM users u
      JOIN roles r ON u.role_id = r.id
      WHERE u.id = ?
    `).get(req.user.id);

    if (!userRow) {
      return res.status(404).json({ success: false, message: 'User not found' });
    }

    return res.json({ success: true, data: userRow });
  } catch (err) {
    console.error('Get profile error:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

module.exports = router;
