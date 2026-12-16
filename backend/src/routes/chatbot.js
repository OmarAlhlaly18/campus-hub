const express = require('express');
const https = require('https');
const router = express.Router();
const { db } = require('../config/database');
const { authenticateToken } = require('../middleware/auth');

const DAY_NAMES = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'];
const DAY_NAMES_AR = ['الأحد', 'الإثنين', 'الثلاثاء', 'الأربعاء', 'الخميس', 'الجمعة', 'السبت'];

// Ensure chat_messages table exists even on pre-existing SQLite databases
function ensureChatTable() {
  db.exec(`
    CREATE TABLE IF NOT EXISTS chat_messages (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      user_id INTEGER NOT NULL,
      sender TEXT NOT NULL CHECK (sender IN ('user', 'assistant')),
      message TEXT NOT NULL,
      created_at TEXT NOT NULL DEFAULT (datetime('now')),
      FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
    );
    CREATE INDEX IF NOT EXISTS idx_chat_messages_user_id ON chat_messages(user_id);
  `);
}

function getUserUniversityContext(user) {
  let courses = [];
  let timetable = [];
  let grades = [];
  let exams = [];

  if (user.role === 'student') {
    courses = db.prepare(`
      SELECT c.code, c.name, c.credit_hours, u.full_name AS instructor_name
      FROM enrollments e
      JOIN courses c ON e.course_id = c.id
      LEFT JOIN users u ON c.instructor_id = u.id
      WHERE e.student_id = ? AND e.status = 'active'
      ORDER BY c.code ASC
    `).all(user.id);

    timetable = db.prepare(`
      SELECT ts.day_of_week, ts.start_time, ts.end_time, ts.room, ts.slot_type,
             c.code AS course_code, c.name AS course_name, u.full_name AS instructor_name
      FROM timetable_slots ts
      JOIN courses c ON ts.course_id = c.id
      JOIN users u ON ts.instructor_id = u.id
      JOIN enrollments e ON e.course_id = c.id
      WHERE e.student_id = ? AND e.status = 'active'
      ORDER BY ts.day_of_week ASC, ts.start_time ASC
    `).all(user.id);

    grades = db.prepare(`
      SELECT g.assessment_name, g.grade, g.max_grade, g.semester, c.code AS course_code, c.name AS course_name
      FROM grades g
      JOIN courses c ON g.course_id = c.id
      WHERE g.student_id = ?
      ORDER BY g.created_at DESC
    `).all(user.id);

    try {
      exams = db.prepare(`
        SELECT e.title, e.exam_date, e.start_time, e.end_time, e.room, e.exam_type,
               c.code AS course_code, c.name AS course_name
        FROM exams e
        JOIN courses c ON e.course_id = c.id
        JOIN enrollments en ON en.course_id = c.id
        WHERE en.student_id = ? AND en.status = 'active'
        ORDER BY e.exam_date ASC, e.start_time ASC
      `).all(user.id);
    } catch (_) { exams = []; }
  } else if (user.role === 'instructor') {
    courses = db.prepare(`
      SELECT c.code, c.name, c.credit_hours
      FROM courses c WHERE c.instructor_id = ? ORDER BY c.code ASC
    `).all(user.id);

    try {
      exams = db.prepare(`
        SELECT e.title, e.exam_date, e.start_time, e.end_time, e.room, e.exam_type,
               c.code AS course_code, c.name AS course_name
        FROM exams e
        JOIN courses c ON e.course_id = c.id
        WHERE c.instructor_id = ?
        ORDER BY e.exam_date ASC, e.start_time ASC
      `).all(user.id);
    } catch (_) { exams = []; }

    timetable = db.prepare(`
      SELECT ts.day_of_week, ts.start_time, ts.end_time, ts.room, ts.slot_type,
             c.code AS course_code, c.name AS course_name
      FROM timetable_slots ts
      JOIN courses c ON ts.course_id = c.id
      WHERE ts.instructor_id = ?
      ORDER BY ts.day_of_week ASC, ts.start_time ASC
    `).all(user.id);
  }

  const announcements = db.prepare(`
    SELECT a.title, a.priority, a.created_at, c.code AS course_code
    FROM announcements a
    LEFT JOIN courses c ON a.course_id = c.id
    ORDER BY a.created_at DESC
    LIMIT 5
  `).all();

  const events = db.prepare(`
    SELECT title, event_date, start_time, location, category
    FROM events
    WHERE event_date >= date('now')
    ORDER BY event_date ASC
    LIMIT 5
  `).all();

  return { courses, timetable, grades, exams, announcements, events };
}

function callGeminiApi(apiKey, systemPrompt, userPrompt) {
  return new Promise((resolve, reject) => {
    const payload = JSON.stringify({
      contents: [
        {
          role: 'user',
          parts: [{ text: `${systemPrompt}\n\nUser question: ${userPrompt}` }]
        }
      ],
      generationConfig: {
        temperature: 0.4,
        maxOutputTokens: 700
      }
    });

    const req = https.request(
      {
        hostname: 'generativelanguage.googleapis.com',
        path: `/v1beta/models/gemini-2.5-flash:generateContent?key=${encodeURIComponent(apiKey)}`,
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Content-Length': Buffer.byteLength(payload)
        },
        timeout: 15000
      },
      (res) => {
        let raw = '';
        res.on('data', (chunk) => { raw += chunk; });
        res.on('end', () => {
          try {
            const parsed = JSON.parse(raw);
            const text = parsed?.candidates?.[0]?.content?.parts?.[0]?.text;
            if (res.statusCode >= 200 && res.statusCode < 300 && text) {
              resolve(text.trim());
            } else {
              reject(new Error(parsed?.error?.message || `Gemini HTTP ${res.statusCode}`));
            }
          } catch (e) {
            reject(e);
          }
        });
      }
    );

    req.on('error', reject);
    req.on('timeout', () => {
      req.destroy(new Error('Gemini request timed out'));
    });
    req.write(payload);
    req.end();
  });
}

function buildLocalAssistantReply(user, question, ctx) {
  const q = question.toLowerCase();
  const isArabic = /[\u0600-\u06FF]/.test(question);

  if (q.includes('grade') || q.includes('gpa') || q.includes('score') || q.includes('درج') || q.includes('معدل') || q.includes('تقدير')) {
    if (ctx.grades.length === 0) {
      return isArabic
        ? 'لا توجد درجات مسجلة لك حتى الآن. يمكنك متابعة شاشة الدرجات عند نشر النتائج.'
        : 'You do not have any recorded grades yet. Check back in the My Grades section once your instructors publish assessments.';
    }
    const avg = ctx.grades.reduce((acc, g) => acc + (g.grade / g.max_grade) * 100, 0) / ctx.grades.length;
    const lines = ctx.grades.slice(0, 6).map(
      (g) => `• ${g.course_code} (${g.assessment_name}): ${g.grade}/${g.max_grade}`
    );
    return isArabic
      ? `متوسط درجاتك الحالي هو ${avg.toFixed(1)}%:\n${lines.join('\n')}`
      : `Your current overall average is ${avg.toFixed(1)}%:\n${lines.join('\n')}`;
  }

  if (q.includes('exam') || q.includes('midterm') || q.includes('final') || q.includes('امتحان')) {
    if (ctx.exams.length === 0) {
      return isArabic
        ? 'لا توجد امتحانات معلنة لك حالياً.'
        : 'No exams are published for you yet.';
    }
    const lines = ctx.exams.slice(0, 8).map((e) => {
      const time = e.end_time ? `${e.start_time}–${e.end_time}` : e.start_time;
      const room = e.room ? `, ${e.room}` : '';
      return `• ${e.course_code}: ${e.exam_date} ${time}${room} (${e.exam_type})`;
    });
    return isArabic
      ? `جدول امتحاناتك:\n${lines.join('\n')}`
      : `Your exam schedule:\n${lines.join('\n')}`;
  }

  if (q.includes('timetable') || q.includes('schedule') || q.includes('class') || q.includes('lecture') || q.includes('جدول') || q.includes('محاضر') || q.includes('مواعيد')) {
    if (ctx.timetable.length === 0) {
      return isArabic
        ? 'لا توجد حصص أو محاضرات مسجلة في جدولك حالياً.'
        : 'No classes are currently scheduled in your timetable.';
    }
    const lines = ctx.timetable.slice(0, 6).map((s) => {
      const day = isArabic ? (DAY_NAMES_AR[s.day_of_week] || DAY_NAMES[s.day_of_week]) : DAY_NAMES[s.day_of_week];
      return `• ${day}: ${s.course_code} (${s.start_time}–${s.end_time}, ${s.room})`;
    });
    return isArabic
      ? `جدولك الأسبوعي:\n${lines.join('\n')}`
      : `Here is your weekly class schedule:\n${lines.join('\n')}`;
  }

  if (q.includes('course') || q.includes('subject') || q.includes('مواد') || q.includes('مادة') || q.includes('كورس')) {
    if (ctx.courses.length === 0) {
      return isArabic
        ? 'لست مسجلاً في أي مواد دراسية حالياً.'
        : 'You are not currently enrolled in any courses.';
    }
    const lines = ctx.courses.map(
      (c) => `• ${c.code} - ${c.name} (${c.credit_hours} cr${c.instructor_name ? `, ${c.instructor_name}` : ''})`
    );
    return isArabic
      ? `المواد المسجلة لك (${ctx.courses.length}):\n${lines.join('\n')}`
      : `Your courses (${ctx.courses.length}):\n${lines.join('\n')}`;
  }

  if (q.includes('announcement') || q.includes('news') || q.includes('إعلان') || q.includes('اعلان') || q.includes('أخبار')) {
    if (ctx.announcements.length === 0) {
      return isArabic ? 'لا توجد إعلانات جديدة حالياً.' : 'There are no announcements right now.';
    }
    const lines = ctx.announcements.map(
      (a) => `• [${a.priority.toUpperCase()}] ${a.title}${a.course_code ? ` (${a.course_code})` : ''}`
    );
    return isArabic
      ? `أحدث الإعلانات:\n${lines.join('\n')}`
      : `Latest university announcements:\n${lines.join('\n')}`;
  }

  if (q.includes('event') || q.includes('rsvp') || q.includes('activit') || q.includes('فعال') || q.includes('حدث') || q.includes('مؤتمر')) {
    if (ctx.events.length === 0) {
      return isArabic ? 'لا توجد فعاليات قادمة مسجلة حالياً.' : 'No upcoming campus events are scheduled right now.';
    }
    const lines = ctx.events.map(
      (e) => `• ${e.title} — ${e.event_date} at ${e.start_time} (${e.location})`
    );
    return isArabic
      ? `الفعاليات القادمة في الجامعة:\n${lines.join('\n')}`
      : `Upcoming campus events:\n${lines.join('\n')}`;
  }

  return isArabic
    ? `أهلاً بك يا ${user.full_name}! أنا مساعد Campus Hub الذكي.\nيمكنني مساعدتك في:\n• عرض جدول المحاضرات والمواعيد\n• مراجعة المواد الدراسية المسجلة\n• متابعة درجاتك ومتوسطك\n• مواعيد الامتحانات\n• أحدث الإعلانات والفعاليات الجامعية\n\nجرب أن تسألني: "ما هي درجاتي؟" أو "ما هو جدولي؟"`
    : `Hello ${user.full_name}! I'm your Campus Hub AI Assistant.\nI can help you with:\n• Your weekly class timetable\n• Enrolled courses & instructors\n• Your grades & overall average\n• Your exam schedule\n• Latest announcements & upcoming events\n\nTry asking: "What are my classes?", "Show my grades", or "Any upcoming events?"`;
}

// GET /api/chatbot/history
router.get('/history', authenticateToken, (req, res) => {
  try {
    ensureChatTable();
    const messages = db.prepare(`
      SELECT id, user_id, sender, message, created_at
      FROM chat_messages
      WHERE user_id = ?
      ORDER BY id ASC
      LIMIT 100
    `).all(req.user.id);

    return res.json({ success: true, data: { messages } });
  } catch (err) {
    console.error('Error fetching chat history:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// DELETE /api/chatbot/history
router.delete('/history', authenticateToken, (req, res) => {
  try {
    ensureChatTable();
    db.prepare('DELETE FROM chat_messages WHERE user_id = ?').run(req.user.id);
    return res.json({ success: true, message: 'Chat history cleared' });
  } catch (err) {
    console.error('Error clearing chat history:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

// POST /api/chatbot/ask
router.post('/ask', authenticateToken, async (req, res) => {
  try {
    ensureChatTable();
    const { message } = req.body;
    if (!message || typeof message !== 'string' || !message.trim()) {
      return res.status(400).json({ success: false, message: 'Message is required' });
    }

    const cleanQuestion = message.trim();
    const insertStmt = db.prepare(`
      INSERT INTO chat_messages (user_id, sender, message)
      VALUES (?, ?, ?)
    `);

    const userRes = insertStmt.run(req.user.id, 'user', cleanQuestion);
    const userMessage = db.prepare('SELECT * FROM chat_messages WHERE id = ?').get(userRes.lastInsertRowid);

    const ctx = getUserUniversityContext(req.user);
    let replyText;
    let mode = 'local_context';

    const geminiKey = process.env.GEMINI_API_KEY;
    if (geminiKey && geminiKey.trim()) {
      const systemPrompt = [
        `You are Campus Hub AI, a helpful university assistant for ${req.user.full_name} (role: ${req.user.role}).`,
        'Reply concisely and helpfully in the same language as the user (Arabic or English).',
        'Use the following live university data for this user when answering:',
        `Courses: ${JSON.stringify(ctx.courses)}`,
        `Timetable: ${JSON.stringify(ctx.timetable)}`,
        `Grades: ${JSON.stringify(ctx.grades)}`,
        `Recent Announcements: ${JSON.stringify(ctx.announcements)}`,
        `Upcoming Events: ${JSON.stringify(ctx.events)}`
      ].join('\n');

      try {
        replyText = await callGeminiApi(geminiKey.trim(), systemPrompt, cleanQuestion);
        mode = 'gemini';
      } catch (aiErr) {
        console.warn('Gemini fallback to local assistant:', aiErr.message);
        replyText = buildLocalAssistantReply(req.user, cleanQuestion, ctx);
      }
    } else {
      replyText = buildLocalAssistantReply(req.user, cleanQuestion, ctx);
    }

    const botRes = insertStmt.run(req.user.id, 'assistant', replyText);
    const assistantMessage = db.prepare('SELECT * FROM chat_messages WHERE id = ?').get(botRes.lastInsertRowid);

    return res.status(201).json({
      success: true,
      data: { userMessage, assistantMessage, mode }
    });
  } catch (err) {
    console.error('Chatbot ask error:', err);
    return res.status(500).json({ success: false, message: 'Internal server error' });
  }
});

module.exports = router;
