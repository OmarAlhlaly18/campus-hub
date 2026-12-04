const express = require('express');
const router = express.Router();
const { db } = require('../config/database');
const { authenticateToken } = require('../middleware/auth');
const { authorizeRoles } = require('../middleware/roleAuth');

// GET /api/notifications
router.get('/', authenticateToken, (req, res) => {
  try {
    const { unread, page = 1, limit = 30 } = req.query;
    const pageNum = Math.max(1, parseInt(page, 10) || 1);
    const limitNum = Math.max(1, Math.min(100, parseInt(limit, 10) || 30));
    const offset = (pageNum - 1) * limitNum;

    let query = 'SELECT * FROM notifications WHERE user_id = ?';
    const params = [req.user.id];

    if (unread === 'true') {
      query += ' AND is_read = 0';
    }
    query += ' ORDER BY created_at DESC LIMIT ? OFFSET ?';
    params.push(limitNum, offset);

    const notifications = db.prepare(query).all(...params);
    const { unread_count } = db.prepare(
      'SELECT COUNT(*) AS unread_count FROM notifications WHERE user_id = ? AND is_read = 0'
    ).get(req.user.id);

    return res.json({ success: true, data: { notifications, unread_count } });
  } catch (err) {
    console.error('Error fetching notifications:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// PUT /api/notifications/read-all
router.put('/read-all', authenticateToken, (req, res) => {
  try {
    db.prepare('UPDATE notifications SET is_read = 1 WHERE user_id = ?').run(req.user.id);
    return res.json({ success: true, message: 'All notifications marked as read' });
  } catch (err) {
    console.error('Error marking all notifications read:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// PUT /api/notifications/:id/read
router.put('/:id/read', authenticateToken, (req, res) => {
  try {
    const notif = db.prepare('SELECT * FROM notifications WHERE id = ? AND user_id = ?').get(req.params.id, req.user.id);
    if (!notif) {
      return res.status(404).json({ success: false, message: 'Notification not found' });
    }
    db.prepare('UPDATE notifications SET is_read = 1 WHERE id = ?').run(req.params.id);
    return res.json({ success: true, message: 'Notification marked as read' });
  } catch (err) {
    console.error('Error marking notification read:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// POST /api/notifications (admin only)
router.post('/', authenticateToken, authorizeRoles('admin'), (req, res) => {
  try {
    const { user_id, title, message, type = 'info', reference_id = null } = req.body;
    if (!user_id || !title || !message) {
      return res.status(400).json({ success: false, message: 'user_id, title, and message are required' });
    }
    const result = db.prepare(`
      INSERT INTO notifications (user_id, title, message, type, reference_id)
      VALUES (?, ?, ?, ?, ?)
    `).run(user_id, title.trim(), message.trim(), type, reference_id);

    const created = db.prepare('SELECT * FROM notifications WHERE id = ?').get(result.lastInsertRowid);
    return res.status(201).json({ success: true, data: created });
  } catch (err) {
    console.error('Error creating notification:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

module.exports = router;
