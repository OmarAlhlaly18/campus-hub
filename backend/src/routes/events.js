const express = require('express');
const router = express.Router();
const { db } = require('../config/database');
const { authenticateToken, optionalAuth } = require('../middleware/auth');
const { authorizeRoles } = require('../middleware/roleAuth');

// GET /api/events
router.get('/', optionalAuth, (req, res) => {
  try {
    const { category, upcoming, search, page = 1, limit = 50 } = req.query;
    const pageNum = Math.max(1, parseInt(page, 10) || 1);
    const limitNum = Math.max(1, Math.min(100, parseInt(limit, 10) || 50));
    const offset = (pageNum - 1) * limitNum;

    const conditions = [];
    const params = [];

    if (category) {
      conditions.push('e.category = ?');
      params.push(category);
    }
    if (upcoming === 'true') {
      conditions.push("e.event_date >= date('now')");
    } else if (upcoming === 'false') {
      conditions.push("e.event_date < date('now')");
    }
    if (search) {
      conditions.push('(e.title LIKE ? OR e.description LIKE ? OR e.location LIKE ?)');
      const pat = `%${search}%`;
      params.push(pat, pat, pat);
    }

    const whereClause = conditions.length ? `WHERE ${conditions.join(' AND ')}` : '';
    const orderDir = upcoming === 'false' ? 'DESC' : 'ASC';
    const userId = req.user ? req.user.id : -1;

    const events = db.prepare(`
      SELECT e.*,
             u.full_name AS organizer_name,
             (SELECT COUNT(*) FROM event_rsvps r WHERE r.event_id = e.id AND r.status = 'going') AS going_count,
             (SELECT status FROM event_rsvps r WHERE r.event_id = e.id AND r.user_id = ?) AS user_rsvp_status
      FROM events e
      LEFT JOIN users u ON e.organizer_id = u.id
      ${whereClause}
      ORDER BY e.event_date ${orderDir}, e.start_time ASC
      LIMIT ? OFFSET ?
    `).all(userId, ...params, limitNum, offset);

    return res.json({ success: true, data: { events } });
  } catch (err) {
    console.error('Error listing events:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// GET /api/events/:id
router.get('/:id', optionalAuth, (req, res) => {
  try {
    const userId = req.user ? req.user.id : -1;
    const event = db.prepare(`
      SELECT e.*,
             u.full_name AS organizer_name,
             (SELECT COUNT(*) FROM event_rsvps r WHERE r.event_id = e.id AND r.status = 'going') AS going_count,
             (SELECT status FROM event_rsvps r WHERE r.event_id = e.id AND r.user_id = ?) AS user_rsvp_status
      FROM events e
      LEFT JOIN users u ON e.organizer_id = u.id
      WHERE e.id = ?
    `).get(userId, req.params.id);

    if (!event) {
      return res.status(404).json({ success: false, message: 'Event not found' });
    }

    return res.json({ success: true, data: event });
  } catch (err) {
    console.error('Error fetching event:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// POST /api/events
router.post('/', authenticateToken, authorizeRoles('admin', 'instructor'), (req, res) => {
  try {
    const { title, description, location, event_date, start_time = '09:00', end_time = '11:00', category = 'academic', image_url } = req.body;
    if (!title || !location || !event_date) {
      return res.status(400).json({ success: false, message: 'title, location, and event_date are required' });
    }

    const validCategories = ['academic', 'social', 'sports', 'cultural', 'workshop', 'career', 'other'];
    const safeCategory = validCategories.includes(category) ? category : 'other';

    const result = db.prepare(`
      INSERT INTO events (title, description, location, event_date, start_time, end_time, organizer_id, category, image_url)
      VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
    `).run(title.trim(), description || null, location.trim(), event_date, start_time, end_time, req.user.id, safeCategory, image_url || null);

    const created = db.prepare(`
      SELECT e.*, u.full_name AS organizer_name, 0 AS going_count, NULL AS user_rsvp_status
      FROM events e
      LEFT JOIN users u ON e.organizer_id = u.id
      WHERE e.id = ?
    `).get(result.lastInsertRowid);

    return res.status(201).json({ success: true, data: created });
  } catch (err) {
    console.error('Error creating event:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// PUT /api/events/:id
router.put('/:id', authenticateToken, authorizeRoles('admin', 'instructor'), (req, res) => {
  try {
    const existing = db.prepare('SELECT * FROM events WHERE id = ?').get(req.params.id);
    if (!existing) {
      return res.status(404).json({ success: false, message: 'Event not found' });
    }
    if (req.user.role === 'instructor' && existing.organizer_id !== req.user.id) {
      return res.status(403).json({ success: false, message: 'Forbidden' });
    }

    const { title, description, location, event_date, start_time, end_time, category, image_url } = req.body;
    db.prepare(`
      UPDATE events
      SET title = ?, description = ?, location = ?, event_date = ?, start_time = ?, end_time = ?, category = ?, image_url = ?, updated_at = datetime('now')
      WHERE id = ?
    `).run(
      title ? title.trim() : existing.title,
      description !== undefined ? description : existing.description,
      location ? location.trim() : existing.location,
      event_date || existing.event_date,
      start_time || existing.start_time,
      end_time || existing.end_time,
      category || existing.category,
      image_url !== undefined ? image_url : existing.image_url,
      req.params.id
    );

    const updated = db.prepare('SELECT * FROM events WHERE id = ?').get(req.params.id);
    return res.json({ success: true, data: updated });
  } catch (err) {
    console.error('Error updating event:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// DELETE /api/events/:id
router.delete('/:id', authenticateToken, authorizeRoles('admin', 'instructor'), (req, res) => {
  try {
    const existing = db.prepare('SELECT * FROM events WHERE id = ?').get(req.params.id);
    if (!existing) {
      return res.status(404).json({ success: false, message: 'Event not found' });
    }
    if (req.user.role === 'instructor' && existing.organizer_id !== req.user.id) {
      return res.status(403).json({ success: false, message: 'Forbidden' });
    }
    db.prepare('DELETE FROM events WHERE id = ?').run(req.params.id);
    return res.json({ success: true, message: 'Event deleted' });
  } catch (err) {
    console.error('Error deleting event:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// POST /api/events/:id/rsvp
router.post('/:id/rsvp', authenticateToken, (req, res) => {
  try {
    const { status } = req.body;
    if (!['going', 'not_going'].includes(status)) {
      return res.status(400).json({ success: false, message: "status must be 'going' or 'not_going'" });
    }

    const event = db.prepare('SELECT id FROM events WHERE id = ?').get(req.params.id);
    if (!event) {
      return res.status(404).json({ success: false, message: 'Event not found' });
    }

    db.prepare(`
      INSERT INTO event_rsvps (event_id, user_id, status)
      VALUES (?, ?, ?)
      ON CONFLICT(event_id, user_id) DO UPDATE SET status = excluded.status, updated_at = datetime('now')
    `).run(req.params.id, req.user.id, status);

    const rsvp = db.prepare('SELECT * FROM event_rsvps WHERE event_id = ? AND user_id = ?').get(req.params.id, req.user.id);
    const { going_count } = db.prepare("SELECT COUNT(*) AS going_count FROM event_rsvps WHERE event_id = ? AND status = 'going'").get(req.params.id);

    return res.json({ success: true, data: { ...rsvp, going_count } });
  } catch (err) {
    console.error('Error updating RSVP:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// GET /api/events/:id/rsvps
// GET /api/events/:id/rsvps
router.get('/:id/rsvps', authenticateToken, (req, res) => {
  try {
    const eventRow = db.prepare('SELECT id, organizer_id FROM events WHERE id = ?').get(req.params.id);
    if (!eventRow) {
      return res.status(404).json({ success: false, message: 'Event not found' });
    }
    if (req.user.role !== 'admin' && eventRow.organizer_id !== req.user.id) {
      return res.status(403).json({ success: false, message: 'Only the organizer or an admin can see the RSVP list' });
    }

    const rsvps = db.prepare(`
      SELECT r.id, r.event_id, r.user_id, r.status, r.created_at, u.full_name
      FROM event_rsvps r
      JOIN users u ON r.user_id = u.id
      WHERE r.event_id = ?
      ORDER BY r.updated_at DESC
    `).all(req.params.id);

    return res.json({ success: true, data: { rsvps } });
  } catch (err) {
    console.error('Error fetching RSVPs:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

module.exports = router;
