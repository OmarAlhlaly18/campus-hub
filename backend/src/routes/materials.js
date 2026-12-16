const express = require('express');
const router = express.Router();
const path = require('path');
const fs = require('fs');
const { db } = require('../config/database');
const { authenticateToken } = require('../middleware/auth');
const { authorizeRoles } = require('../middleware/roleAuth');
const upload = require('../middleware/upload');

const ALLOWED_FILE_TYPES = new Set([
  'pdf', 'doc', 'docx', 'ppt', 'pptx', 'xls', 'xlsx', 'zip', 'video', 'image', 'other'
]);

function resolveFileType(filename, mimetype) {
  const ext = path.extname(filename || '').toLowerCase().replace('.', '');
  if (ALLOWED_FILE_TYPES.has(ext)) return ext;
  if (mimetype && mimetype.startsWith('image/')) return 'image';
  if (mimetype && mimetype.startsWith('video/')) return 'video';
  return 'other';
}

// GET /api/materials
router.get('/', authenticateToken, (req, res) => {
  try {
    const { courseId } = req.query;
    let query = `
      SELECT m.*, c.name AS course_name, c.code AS course_code, u.full_name AS uploader_name
      FROM materials m
      JOIN courses c ON m.course_id = c.id
      LEFT JOIN users u ON m.uploaded_by = u.id
    `;
    const params = [];
    const conditions = [];

    if (courseId) {
      conditions.push('m.course_id = ?');
      params.push(courseId);
    }

    if (req.user.role === 'student') {
      conditions.push(`m.course_id IN (
        SELECT course_id FROM enrollments
        WHERE student_id = ? AND status = 'active'
      )`);
      params.push(req.user.id);
    }

    if (conditions.length) {
      query += ' WHERE ' + conditions.join(' AND ');
    }

    query += ' ORDER BY m.created_at DESC';

    const materials = db.prepare(query).all(...params);
    return res.json({ success: true, data: { materials } });
  } catch (err) {
    console.error('Error listing materials:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// POST /api/materials/upload (multipart file upload)
router.post('/upload', authenticateToken, authorizeRoles('instructor', 'admin'), upload.single('file'), (req, res) => {
  try {
    if (!req.file) {
      return res.status(400).json({ success: false, message: 'File is required' });
    }

    const { course_id, title, description } = req.body;
    if (!course_id || !title) {
      fs.unlink(req.file.path, () => {});
      return res.status(400).json({ success: false, message: 'course_id and title are required' });
    }

    const course = db.prepare('SELECT * FROM courses WHERE id = ?').get(course_id);
    if (!course) {
      fs.unlink(req.file.path, () => {});
      return res.status(404).json({ success: false, message: 'Course not found' });
    }

    if (req.user.role === 'instructor' && course.instructor_id !== req.user.id) {
      fs.unlink(req.file.path, () => {});
      return res.status(403).json({ success: false, message: 'You can only upload materials for your own courses' });
    }

    const fileUrl = `/uploads/${req.file.filename}`;
    const fileType = resolveFileType(req.file.originalname, req.file.mimetype);

    const result = db.prepare(`
      INSERT INTO materials (course_id, title, description, file_url, file_type, file_size, uploaded_by)
      VALUES (?, ?, ?, ?, ?, ?, ?)
    `).run(course_id, title.trim(), description || null, fileUrl, fileType, req.file.size, req.user.id);

    const created = db.prepare(`
      SELECT m.*, c.name AS course_name, c.code AS course_code, u.full_name AS uploader_name
      FROM materials m
      JOIN courses c ON m.course_id = c.id
      LEFT JOIN users u ON m.uploaded_by = u.id
      WHERE m.id = ?
    `).get(result.lastInsertRowid);

    return res.status(201).json({ success: true, data: created });
  } catch (err) {
    console.error('Error uploading material:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// POST /api/materials - Create material with external URL
router.post('/', authenticateToken, authorizeRoles('instructor', 'admin'), (req, res) => {
  try {
    const { course_id, title, description, file_url, file_type = 'other', file_size = 0 } = req.body;
    if (!course_id || !title || !file_url) {
      return res.status(400).json({ success: false, message: 'course_id, title, and file_url are required' });
    }

    const course = db.prepare('SELECT * FROM courses WHERE id = ?').get(course_id);
    if (!course) {
      return res.status(404).json({ success: false, message: 'Course not found' });
    }

    if (req.user.role === 'instructor' && course.instructor_id !== req.user.id) {
      return res.status(403).json({ success: false, message: 'You can only add materials for your own courses' });
    }

    const safeType = ALLOWED_FILE_TYPES.has(file_type) ? file_type : 'other';
    const result = db.prepare(`
      INSERT INTO materials (course_id, title, description, file_url, file_type, file_size, uploaded_by)
      VALUES (?, ?, ?, ?, ?, ?, ?)
    `).run(course_id, title.trim(), description || null, file_url.trim(), safeType, file_size, req.user.id);

    const created = db.prepare(`
      SELECT m.*, c.name AS course_name, c.code AS course_code, u.full_name AS uploader_name
      FROM materials m
      JOIN courses c ON m.course_id = c.id
      LEFT JOIN users u ON m.uploaded_by = u.id
      WHERE m.id = ?
    `).get(result.lastInsertRowid);

    return res.status(201).json({ success: true, data: created });
  } catch (err) {
    console.error('Error creating material:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// PUT /api/materials/:id
router.put('/:id', authenticateToken, authorizeRoles('instructor', 'admin'), (req, res) => {
  try {
    const existing = db.prepare('SELECT * FROM materials WHERE id = ?').get(req.params.id);
    if (!existing) {
      return res.status(404).json({ success: false, message: 'Material not found' });
    }

    if (req.user.role === 'instructor' && existing.uploaded_by !== req.user.id) {
      return res.status(403).json({ success: false, message: 'You can only update your own materials' });
    }

    const { title, description } = req.body;
    db.prepare('UPDATE materials SET title = ?, description = ? WHERE id = ?')
      .run(title ? title.trim() : existing.title, description !== undefined ? description : existing.description, req.params.id);

    const updated = db.prepare(`
      SELECT m.*, c.name AS course_name, c.code AS course_code, u.full_name AS uploader_name
      FROM materials m
      JOIN courses c ON m.course_id = c.id
      LEFT JOIN users u ON m.uploaded_by = u.id
      WHERE m.id = ?
    `).get(req.params.id);

    return res.json({ success: true, data: updated });
  } catch (err) {
    console.error('Error updating material:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// DELETE /api/materials/:id
router.delete('/:id', authenticateToken, authorizeRoles('instructor', 'admin'), (req, res) => {
  try {
    const existing = db.prepare('SELECT * FROM materials WHERE id = ?').get(req.params.id);
    if (!existing) {
      return res.status(404).json({ success: false, message: 'Material not found' });
    }

    if (req.user.role === 'instructor') {
      const ownsCourse = db.prepare(
        'SELECT id FROM courses WHERE id = ? AND instructor_id = ?'
      ).get(existing.course_id, req.user.id);
      if (!ownsCourse) {
        return res.status(403).json({ success: false, message: 'You can only delete materials for your own courses' });
      }
    }

    if (existing.file_url && existing.file_url.startsWith('/uploads/')) {
      const filePath = path.resolve(process.env.UPLOAD_DIR || './uploads', path.basename(existing.file_url));
      if (fs.existsSync(filePath)) {
        fs.unlinkSync(filePath);
      }
    }

    db.prepare('DELETE FROM materials WHERE id = ?').run(req.params.id);
    return res.json({ success: true, message: 'Material deleted successfully' });
  } catch (err) {
    console.error('Error deleting material:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// GET /api/materials/download/:id
router.get('/download/:id', (req, _res, next) => {
  // A browser opening a link cannot send an Authorization header, so the app
  // passes the same JWT as ?token=. authenticateToken still verifies it.
  if (req.query.token && !req.headers.authorization) {
    req.headers.authorization = 'Bearer ' + req.query.token;
  }
  next();
}, authenticateToken, (req, res) => {
  try {
    const material = db.prepare('SELECT * FROM materials WHERE id = ?').get(req.params.id);
    if (!material) {
      return res.status(404).json({ success: false, message: 'Material not found' });
    }

    if (req.user.role === 'student') {
      const enrolled = db.prepare(
        "SELECT id FROM enrollments WHERE student_id = ? AND course_id = ? AND status = 'active'"
      ).get(req.user.id, material.course_id);
      if (!enrolled) {
        return res.status(403).json({ success: false, message: 'Access denied' });
      }
    }

    if (material.file_url.startsWith('/uploads/')) {
      const filePath = path.resolve(process.env.UPLOAD_DIR || './uploads', path.basename(material.file_url));
      if (!fs.existsSync(filePath)) {
        return res.status(404).json({ success: false, message: 'File not found on server' });
      }
      return res.download(filePath, `${material.title}.${material.file_type}`);
    }

    return res.redirect(material.file_url);
  } catch (err) {
    console.error('Error downloading material:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

module.exports = router;
