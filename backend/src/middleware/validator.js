const { body, validationResult } = require('express-validator');

// ---------------------------------------------------------------------------
// Generic validation-error handler (use at the end of a validation chain)
// ---------------------------------------------------------------------------

/**
 * Middleware that checks for validation errors produced by express-validator.
 * If errors exist it returns 400 with a structured array; otherwise calls next().
 */
function handleValidationErrors(req, res, next) {
  const errors = validationResult(req);
  if (!errors.isEmpty()) {
    return res.status(400).json({
      error: 'Validation failed',
      details: errors.array().map((e) => ({
        field: e.path,
        message: e.msg,
      })),
    });
  }
  next();
}

// ---------------------------------------------------------------------------
// Validation rule sets
// ---------------------------------------------------------------------------

const validateRegistration = [
  body('email')
    .isEmail().withMessage('A valid email is required.')
    .normalizeEmail(),
  body('password')
    .isLength({ min: 6 }).withMessage('Password must be at least 6 characters.'),
  body('full_name')
    .trim()
    .notEmpty().withMessage('Full name is required.'),
  body('role')
    .optional()
    .isIn(['student', 'instructor', 'admin']).withMessage('Invalid role.'),
  handleValidationErrors,
];

const validateLogin = [
  body('email')
    .isEmail().withMessage('A valid email is required.')
    .normalizeEmail(),
  body('password')
    .notEmpty().withMessage('Password is required.'),
  handleValidationErrors,
];

const validateAnnouncement = [
  body('title')
    .trim()
    .notEmpty().withMessage('Title is required.')
    .isLength({ max: 255 }).withMessage('Title must be at most 255 characters.'),
  body('content')
    .trim()
    .notEmpty().withMessage('Content is required.'),
  body('priority')
    .optional()
    .isIn(['low', 'normal', 'high', 'urgent']).withMessage('Invalid priority level.'),
  body('target_audience')
    .optional()
    .isIn(['all', 'students', 'instructors', 'admin']).withMessage('Invalid target audience.'),
  handleValidationErrors,
];

const validateCourse = [
  body('course_code')
    .trim()
    .notEmpty().withMessage('Course code is required.')
    .isLength({ max: 20 }).withMessage('Course code must be at most 20 characters.'),
  body('title')
    .trim()
    .notEmpty().withMessage('Course title is required.')
    .isLength({ max: 255 }).withMessage('Title must be at most 255 characters.'),
  body('description')
    .optional()
    .trim(),
  body('credits')
    .optional()
    .isInt({ min: 1, max: 12 }).withMessage('Credits must be between 1 and 12.'),
  body('instructor_id')
    .optional()
    .isInt().withMessage('Instructor ID must be an integer.'),
  handleValidationErrors,
];

const validateGrade = [
  body('enrollment_id')
    .isInt().withMessage('Enrollment ID is required and must be an integer.'),
  body('assignment_name')
    .trim()
    .notEmpty().withMessage('Assignment name is required.'),
  body('score')
    .isFloat({ min: 0 }).withMessage('Score must be a non-negative number.'),
  body('max_score')
    .isFloat({ min: 0.01 }).withMessage('Max score must be greater than zero.'),
  body('weight')
    .optional()
    .isFloat({ min: 0, max: 100 }).withMessage('Weight must be between 0 and 100.'),
  handleValidationErrors,
];

const validateEvent = [
  body('title')
    .trim()
    .notEmpty().withMessage('Event title is required.')
    .isLength({ max: 255 }).withMessage('Title must be at most 255 characters.'),
  body('description')
    .optional()
    .trim(),
  body('location')
    .optional()
    .trim(),
  body('start_date')
    .notEmpty().withMessage('Start date is required.')
    .isISO8601().withMessage('Start date must be a valid ISO 8601 date.'),
  body('end_date')
    .optional()
    .isISO8601().withMessage('End date must be a valid ISO 8601 date.'),
  body('event_type')
    .optional()
    .isIn(['academic', 'social', 'sports', 'workshop', 'seminar', 'other'])
    .withMessage('Invalid event type.'),
  handleValidationErrors,
];

module.exports = {
  handleValidationErrors,
  validateRegistration,
  validateLogin,
  validateAnnouncement,
  validateCourse,
  validateGrade,
  validateEvent,
};
