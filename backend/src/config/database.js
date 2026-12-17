const Database = require('better-sqlite3');
const path = require('path');
const fs = require('fs');

const DB_PATH = path.resolve(process.env.DB_PATH || './database/campus_hub.db');

// Ensure the directory for the database file exists
const dbDir = path.dirname(DB_PATH);
if (!fs.existsSync(dbDir)) {
  fs.mkdirSync(dbDir, { recursive: true });
}

// Create / open the database
const db = new Database(DB_PATH);

// Enable WAL mode for better concurrent-read performance
db.pragma('journal_mode = WAL');
// Enforce foreign-key constraints
db.pragma('foreign_keys = ON');

/**
 * Add columns that were introduced after a database file was created.
 * `CREATE TABLE IF NOT EXISTS` does not alter an existing table, so older
 * databases (including the one on the development machine) need this.
 */
function ensureColumns() {
  const addColumnIfMissing = (table, column, definition) => {
    let columns = [];
    try {
      columns = db.prepare(`PRAGMA table_info(${table})`).all().map((c) => c.name);
    } catch (_) {
      return;
    }
    if (columns.length && !columns.includes(column)) {
      db.exec(`ALTER TABLE ${table} ADD COLUMN ${column} ${definition}`);
      console.log(`Migration: added ${table}.${column}`);
    }
  };

  addColumnIfMissing('users', 'faculty_id', 'INTEGER');
  addColumnIfMissing('users', 'department_id', 'INTEGER');
  addColumnIfMissing('enrollments', 'section_id', 'INTEGER');
  try {
    db.exec('CREATE INDEX IF NOT EXISTS idx_enrollments_section ON enrollments(section_id)');
  } catch (_) {
    /* table not created yet */
  }
  addColumnIfMissing('exams', 'end_time', 'TEXT');
  addColumnIfMissing('exams', 'exam_type', "TEXT NOT NULL DEFAULT 'final'");
}

/**
 * Return the shared database instance.
 */
function getDb() {
  return db;
}

/**
 * Initialise the database schema and (optionally) seed data.
 *
 * - Reads and executes `schema.sql` to create tables if they don't exist.
 * - If the `users` table is empty after that, reads and executes `seed.sql`
 *   to insert default / demo data.
 */
function initializeDatabase() {
  const schemaPath = path.join(__dirname, '..', '..', 'database', 'schema.sql');
  const seedPath = path.join(__dirname, '..', '..', 'database', 'seed.sql');

  // Run schema
  if (fs.existsSync(schemaPath)) {
    const schemaSql = fs.readFileSync(schemaPath, 'utf-8');
    db.exec(schemaSql);
    console.log('Schema applied.');
  } else {
    console.warn('schema.sql not found – skipping schema initialisation.');
  }

  // Bring an older database up to date: columns added after it was created.
  ensureColumns();

  // Seed only when the database is empty (check users table)
  try {
    const row = db.prepare('SELECT COUNT(*) AS count FROM users').get();
    if (row.count === 0 && fs.existsSync(seedPath)) {
      const seedSql = fs.readFileSync(seedPath, 'utf-8');
      db.exec(seedSql);
      console.log('Seed data inserted.');
    }
  } catch (_err) {
    // Table may not exist yet if schema.sql was missing – nothing to seed.
  }
}

module.exports = { db, getDb, initializeDatabase };
