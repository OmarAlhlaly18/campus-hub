const express = require('express');
const router = express.Router();
const { db } = require('../config/database');
const { authenticateToken } = require('../middleware/auth');

// GET /api/faculties - List faculties with their departments
router.get('/', authenticateToken, (_req, res) => {
  try {
    const faculties = db.prepare('SELECT id, name, code, description FROM faculties ORDER BY name ASC').all();
    const departments = db.prepare('SELECT id, name, code, faculty_id FROM departments ORDER BY name ASC').all();

    const data = faculties.map((f) => ({
      ...f,
      departments: departments.filter((d) => d.faculty_id === f.id),
    }));

    return res.json({ success: true, data: { faculties: data } });
  } catch (err) {
    console.error('Error listing faculties:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

module.exports = router;
