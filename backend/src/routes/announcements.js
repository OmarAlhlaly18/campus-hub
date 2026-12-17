const express = require('express');
const router = express.Router();
const { db } = require('../config/database');
const { authenticateToken, optionalAuth } = require('../middleware/auth');
const { authorizeRoles } = require('../middleware/roleAuth');

// GET / - List announcements
router.get('/', optionalAuth, (req, res) => {
  try {
    const {
      courseId,
      facultyId,
      search,
      page = 1,
      limit = 20
    } = req.query;

    const pageNum = Math.max(1, parseInt(page, 10) || 1);
    const limitNum = Math.max(1, Math.min(100, parseInt(limit, 10) || 20));
    const offset = (pageNum - 1) * limitNum;

    const conditions = [];
    const params = [];

    if (courseId) {
      conditions.push('a.course_id = ?');
      params.push(courseId);
    }

    if (facultyId) {
      conditions.push('a.faculty_id = ?');
      params.push(facultyId);
    }

    // A student sees announcements for their own faculty plus university-wide ones.
    if (req.user && req.user.role === 'student') {
      const me = db.prepare('SELECT faculty_id FROM users WHERE id = ?').get(req.user.id);
      if (me && me.faculty_id) {
        conditions.push('(a.faculty_id = ? OR a.faculty_id IS NULL)');
        params.push(me.faculty_id);
      }
    }

    if (search) {
      conditions.push('(a.title LIKE ? OR a.content LIKE ?)');
      const searchPattern = `%${search}%`;
      params.push(searchPattern, searchPattern);
    }

    const whereClause = conditions.length > 0
      ? 'WHERE ' + conditions.join(' AND ')
      : '';

    const { total } = db.prepare(
      `SELECT COUNT(*) AS total FROM announcements a ${whereClause}`
    ).get(...params);

    const userId = req.user ? req.user.id : -1;
    const rows = db.prepare(`
      SELECT
        a.*,
        u.id AS author_user_id,
        u.full_name AS author_name,
        u.email AS author_email,
        c.id AS course_id_ref,
        c.name AS course_name,
        c.code AS course_code,
        f.name AS faculty_name,
        CASE WHEN ars.id IS NOT NULL THEN 1 ELSE 0 END AS is_read
      FROM announcements a
      LEFT JOIN users u ON a.author_id = u.id
      LEFT JOIN courses c ON a.course_id = c.id
      LEFT JOIN faculties f ON a.faculty_id = f.id
      LEFT JOIN announcement_read_status ars ON ars.announcement_id = a.id AND ars.user_id = ?
      ${whereClause}
      ORDER BY a.created_at DESC
      LIMIT ? OFFSET ?
    `).all(userId, ...params, limitNum, offset);

    const announcements = rows.map(formatAnnouncement);
    const totalPages = Math.ceil(total / limitNum);

    return res.json({
      success: true,
      data: {
        announcements,
        total,
        page: pageNum,
        totalPages
      }
    });
  } catch (err) {
    console.error('Error listing announcements:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// GET /:id - Get single announcement
router.get('/:id', optionalAuth, (req, res) => {
  try {
    const userId = req.user ? req.user.id : -1;
    const row = db.prepare(`
      SELECT
        a.*,
        u.id AS author_user_id,
        u.full_name AS author_name,
        u.email AS author_email,
        c.id AS course_id_ref,
        c.name AS course_name,
        c.code AS course_code,
        f.name AS faculty_name,
        CASE WHEN ars.id IS NOT NULL THEN 1 ELSE 0 END AS is_read
      FROM announcements a
      LEFT JOIN users u ON a.author_id = u.id
      LEFT JOIN courses c ON a.course_id = c.id
      LEFT JOIN faculties f ON a.faculty_id = f.id
      LEFT JOIN announcement_read_status ars ON ars.announcement_id = a.id AND ars.user_id = ?
      WHERE a.id = ?
    `).get(userId, req.params.id);

    if (!row) {
      return res.status(404).json({ success: false, message: 'Announcement not found' });
    }

    return res.json({ success: true, data: formatAnnouncement(row) });
  } catch (err) {
    console.error('Error fetching announcement:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// POST / - Create announcement (instructor or admin only)
router.post('/', authenticateToken, authorizeRoles('instructor', 'admin'), (req, res) => {
  try {
    const { title, content, course_id, faculty_id, priority } = req.body;

    if (!title || !content) {
      return res.status(400).json({ success: false, message: 'Title and content are required' });
    }

    const validPriorities = ['low', 'normal', 'high', 'urgent'];
    const announcementPriority = priority && validPriorities.includes(priority) ? priority : 'normal';

    if (course_id && req.user.role === 'instructor') {
      const course = db.prepare('SELECT id FROM courses WHERE id = ? AND instructor_id = ?').get(course_id, req.user.id);
      if (!course) {
        return res.status(403).json({
          success: false,
          message: 'You can only create announcements for courses you teach'
        });
      }
    }

    const result = db.prepare(`
      INSERT INTO announcements (title, content, author_id, course_id, faculty_id, priority)
      VALUES (?, ?, ?, ?, ?, ?)
    `).run(
      title.trim(),
      content.trim(),
      req.user.id,
      course_id || null,
      faculty_id || null,
      announcementPriority
    );

    const announcementId = result.lastInsertRowid;

    // Create in-app notifications for relevant users
    if (course_id) {
      const enrolledStudents = db.prepare(
        "SELECT student_id FROM enrollments WHERE course_id = ? AND status = 'active'"
      ).all(course_id);
      const insertNotif = db.prepare(`
        INSERT INTO notifications (user_id, title, message, type, reference_id)
        VALUES (?, ?, ?, 'announcement', ?)
      `);
      for (const s of enrolledStudents) {
        insertNotif.run(s.student_id, `New Announcement: ${title.trim()}`, content.trim().slice(0, 120), announcementId);
      }
    } else {
      const allUsers = db.prepare('SELECT id FROM users WHERE id != ?').all(req.user.id);
      const insertNotif = db.prepare(`
        INSERT INTO notifications (user_id, title, message, type, reference_id)
        VALUES (?, ?, ?, 'announcement', ?)
      `);
      for (const u of allUsers) {
        insertNotif.run(u.id, `New Announcement: ${title.trim()}`, content.trim().slice(0, 120), announcementId);
      }
    }

    const created = db.prepare(`
      SELECT
        a.*,
        u.id AS author_user_id,
        u.full_name AS author_name,
        u.email AS author_email,
        c.id AS course_id_ref,
        c.name AS course_name,
        c.code AS course_code,
        f.name AS faculty_name,
        0 AS is_read
      FROM announcements a
      LEFT JOIN users u ON a.author_id = u.id
      LEFT JOIN courses c ON a.course_id = c.id
      LEFT JOIN faculties f ON a.faculty_id = f.id
      WHERE a.id = ?
    `).get(announcementId);

    return res.status(201).json({ success: true, data: formatAnnouncement(created) });
  } catch (err) {
    console.error('Error creating announcement:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// PUT /:id - Update announcement
router.put('/:id', authenticateToken, authorizeRoles('instructor', 'admin'), (req, res) => {
  try {
    const announcement = db.prepare('SELECT * FROM announcements WHERE id = ?').get(req.params.id);

    if (!announcement) {
      return res.status(404).json({ success: false, message: 'Announcement not found' });
    }

    if (req.user.role === 'instructor' && announcement.author_id !== req.user.id) {
      return res.status(403).json({
        success: false,
        message: 'You can only update your own announcements'
      });
    }

    const { title, content, course_id, faculty_id, priority } = req.body;
    const validPriorities = ['low', 'normal', 'high', 'urgent'];
    if (priority && !validPriorities.includes(priority)) {
      return res.status(400).json({ success: false, message: 'Invalid priority value' });
    }

    db.prepare(`
      UPDATE announcements
      SET title = ?, content = ?, course_id = ?, faculty_id = ?, priority = ?, updated_at = datetime('now')
      WHERE id = ?
    `).run(
      title ? title.trim() : announcement.title,
      content ? content.trim() : announcement.content,
      course_id !== undefined ? (course_id || null) : announcement.course_id,
      faculty_id !== undefined ? (faculty_id || null) : announcement.faculty_id,
      priority || announcement.priority,
      req.params.id
    );

    const updated = db.prepare(`
      SELECT
        a.*,
        u.id AS author_user_id,
        u.full_name AS author_name,
        u.email AS author_email,
        c.id AS course_id_ref,
        c.name AS course_name,
        c.code AS course_code,
        f.name AS faculty_name,
        0 AS is_read
      FROM announcements a
      LEFT JOIN users u ON a.author_id = u.id
      LEFT JOIN courses c ON a.course_id = c.id
      LEFT JOIN faculties f ON a.faculty_id = f.id
      WHERE a.id = ?
    `).get(req.params.id);

    return res.json({ success: true, data: formatAnnouncement(updated) });
  } catch (err) {
    console.error('Error updating announcement:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// DELETE /:id - Delete announcement
router.delete('/:id', authenticateToken, authorizeRoles('instructor', 'admin'), (req, res) => {
  try {
    const announcement = db.prepare('SELECT * FROM announcements WHERE id = ?').get(req.params.id);

    if (!announcement) {
      return res.status(404).json({ success: false, message: 'Announcement not found' });
    }

    if (req.user.role === 'instructor' && announcement.author_id !== req.user.id) {
      return res.status(403).json({
        success: false,
        message: 'You can only delete your own announcements'
      });
    }

    db.prepare('DELETE FROM announcements WHERE id = ?').run(req.params.id);

    return res.json({ success: true, message: 'Announcement deleted successfully' });
  } catch (err) {
    console.error('Error deleting announcement:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// POST /:id/read - Mark announcement as read
router.post('/:id/read', authenticateToken, (req, res) => {
  try {
    const announcement = db.prepare('SELECT id FROM announcements WHERE id = ?').get(req.params.id);
    if (!announcement) {
      return res.status(404).json({ success: false, message: 'Announcement not found' });
    }

    db.prepare(`
      INSERT OR IGNORE INTO announcement_read_status (announcement_id, user_id)
      VALUES (?, ?)
    `).run(req.params.id, req.user.id);

    return res.json({ success: true, message: 'Announcement marked as read' });
  } catch (err) {
    console.error('Error marking announcement as read:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

function formatAnnouncement(row) {
  return {
    id: row.id,
    title: row.title,
    content: row.content,
    priority: row.priority,
    course_id: row.course_id,
    faculty_id: row.faculty_id,
    faculty_name: row.faculty_name || null,
    author_name: row.author_name || 'Unknown',
    course_name: row.course_name || null,
    course_code: row.course_code || null,
    is_read: Boolean(row.is_read),
    created_at: row.created_at,
    updated_at: row.updated_at,
    author: {
      id: row.author_user_id,
      full_name: row.author_name,
      email: row.author_email
    },
    course: row.course_id_ref
      ? {
          id: row.course_id_ref,
          name: row.course_name,
          code: row.course_code
        }
      : null
  };
}

module.exports = router;
