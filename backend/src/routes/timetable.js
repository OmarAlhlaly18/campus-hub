const express = require('express');
const router = express.Router();
const { db } = require('../config/database');
const { authenticateToken } = require('../middleware/auth');
const { authorizeRoles } = require('../middleware/roleAuth');

// GET /api/timetable
router.get('/', authenticateToken, (req, res) => {
  try {
    const { userId } = req.query;
    let slots;

    if (req.user.role === 'student') {
      slots = db.prepare(`
        SELECT ts.*, c.name AS course_name, c.code AS course_code, u.full_name AS instructor_name
        FROM timetable_slots ts
        JOIN courses c ON ts.course_id = c.id
        JOIN users u ON ts.instructor_id = u.id
        JOIN enrollments e ON e.course_id = c.id
        WHERE e.student_id = ? AND e.status = 'active'
        ORDER BY ts.day_of_week ASC, ts.start_time ASC
      `).all(req.user.id);
    } else if (req.user.role === 'instructor') {
      slots = db.prepare(`
        SELECT ts.*, c.name AS course_name, c.code AS course_code, u.full_name AS instructor_name
        FROM timetable_slots ts
        JOIN courses c ON ts.course_id = c.id
        JOIN users u ON ts.instructor_id = u.id
        WHERE ts.instructor_id = ?
        ORDER BY ts.day_of_week ASC, ts.start_time ASC
      `).all(req.user.id);
    } else {
      if (userId) {
        slots = db.prepare(`
          SELECT ts.*, c.name AS course_name, c.code AS course_code, u.full_name AS instructor_name
          FROM timetable_slots ts
          JOIN courses c ON ts.course_id = c.id
          JOIN users u ON ts.instructor_id = u.id
          LEFT JOIN enrollments e ON e.course_id = c.id AND e.student_id = ?
          WHERE ts.instructor_id = ? OR e.student_id = ?
          ORDER BY ts.day_of_week ASC, ts.start_time ASC
        `).all(userId, userId, userId);
      } else {
        slots = db.prepare(`
          SELECT ts.*, c.name AS course_name, c.code AS course_code, u.full_name AS instructor_name
          FROM timetable_slots ts
          JOIN courses c ON ts.course_id = c.id
          JOIN users u ON ts.instructor_id = u.id
          ORDER BY ts.day_of_week ASC, ts.start_time ASC
        `).all();
      }
    }

    return res.json({ success: true, data: { slots } });
  } catch (err) {
    console.error('Error fetching timetable:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// POST /api/timetable
router.post('/', authenticateToken, authorizeRoles('admin', 'instructor'), (req, res) => {
  try {
    const { course_id, instructor_id, day_of_week, start_time, end_time, room, slot_type = 'lecture' } = req.body;

    if (course_id === undefined || day_of_week === undefined || !start_time || !end_time || !room) {
      return res.status(400).json({ success: false, message: 'course_id, day_of_week, start_time, end_time, and room are required' });
    }

    const course = db.prepare('SELECT * FROM courses WHERE id = ?').get(course_id);
    if (!course) {
      return res.status(404).json({ success: false, message: 'Course not found' });
    }

    if (req.user.role === 'instructor' && course.instructor_id !== req.user.id) {
      return res.status(403).json({ success: false, message: 'You can only manage timetable for your own courses' });
    }

    const effectiveInstructorId = instructor_id || course.instructor_id;

    // Check room or instructor time conflict on the same day
    const conflict = db.prepare(`
      SELECT id FROM timetable_slots
      WHERE day_of_week = ?
        AND (room = ? OR instructor_id = ?)
        AND NOT (end_time <= ? OR start_time >= ?)
    `).get(day_of_week, room, effectiveInstructorId, start_time, end_time);

    if (conflict) {
      return res.status(409).json({ success: false, message: 'Time conflict detected for this room or instructor' });
    }

    const validTypes = ['lecture', 'lab', 'tutorial', 'seminar'];
    const safeType = validTypes.includes(slot_type) ? slot_type : 'lecture';

    const result = db.prepare(`
      INSERT INTO timetable_slots (course_id, instructor_id, day_of_week, start_time, end_time, room, slot_type)
      VALUES (?, ?, ?, ?, ?, ?, ?)
    `).run(course_id, effectiveInstructorId, day_of_week, start_time, end_time, room.trim(), safeType);

    const created = db.prepare(`
      SELECT ts.*, c.name AS course_name, c.code AS course_code, u.full_name AS instructor_name
      FROM timetable_slots ts
      JOIN courses c ON ts.course_id = c.id
      JOIN users u ON ts.instructor_id = u.id
      WHERE ts.id = ?
    `).get(result.lastInsertRowid);

    return res.status(201).json({ success: true, data: created });
  } catch (err) {
    console.error('Error creating timetable slot:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// PUT /api/timetable/:id
router.put('/:id', authenticateToken, authorizeRoles('admin', 'instructor'), (req, res) => {
  try {
    const existing = db.prepare('SELECT * FROM timetable_slots WHERE id = ?').get(req.params.id);
    if (!existing) {
      return res.status(404).json({ success: false, message: 'Timetable slot not found' });
    }

    if (req.user.role === 'instructor' && existing.instructor_id !== req.user.id) {
      return res.status(403).json({ success: false, message: 'Forbidden' });
    }

    const { day_of_week, start_time, end_time, room, slot_type } = req.body;
    db.prepare(`
      UPDATE timetable_slots
      SET day_of_week = ?, start_time = ?, end_time = ?, room = ?, slot_type = ?
      WHERE id = ?
    `).run(
      day_of_week !== undefined ? day_of_week : existing.day_of_week,
      start_time || existing.start_time,
      end_time || existing.end_time,
      room ? room.trim() : existing.room,
      slot_type || existing.slot_type,
      req.params.id
    );

    const updated = db.prepare(`
      SELECT ts.*, c.name AS course_name, c.code AS course_code, u.full_name AS instructor_name
      FROM timetable_slots ts
      JOIN courses c ON ts.course_id = c.id
      JOIN users u ON ts.instructor_id = u.id
      WHERE ts.id = ?
    `).get(req.params.id);

    return res.json({ success: true, data: updated });
  } catch (err) {
    console.error('Error updating timetable slot:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// DELETE /api/timetable/:id
router.delete('/:id', authenticateToken, authorizeRoles('admin', 'instructor'), (req, res) => {
  try {
    const existing = db.prepare('SELECT * FROM timetable_slots WHERE id = ?').get(req.params.id);
    if (!existing) {
      return res.status(404).json({ success: false, message: 'Timetable slot not found' });
    }
    if (req.user.role === 'instructor' && existing.instructor_id !== req.user.id) {
      return res.status(403).json({ success: false, message: 'Forbidden' });
    }
    db.prepare('DELETE FROM timetable_slots WHERE id = ?').run(req.params.id);
    return res.json({ success: true, message: 'Timetable slot deleted' });
  } catch (err) {
    console.error('Error deleting timetable slot:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

module.exports = router;
