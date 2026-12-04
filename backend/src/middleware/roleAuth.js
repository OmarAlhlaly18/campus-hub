/**
 * Role-based authorisation middleware factory.
 *
 * Usage:
 *   router.get('/admin-only', authenticateToken, authorizeRoles('admin'), handler);
 *   router.get('/staff', authenticateToken, authorizeRoles('admin', 'instructor'), handler);
 *
 * Must be used **after** authenticateToken so that `req.user` is available.
 *
 * @param  {...string} roles  Allowed roles (e.g. 'admin', 'instructor', 'student').
 * @returns {Function} Express middleware.
 */
function authorizeRoles(...roles) {
  return (req, res, next) => {
    if (!req.user) {
      return res.status(401).json({ error: 'Authentication required.' });
    }

    if (!roles.includes(req.user.role)) {
      return res.status(403).json({
        error: 'Forbidden. You do not have permission to access this resource.',
      });
    }

    next();
  };
}

module.exports = { authorizeRoles };
