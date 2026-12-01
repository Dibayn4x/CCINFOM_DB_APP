const router = require('express').Router();
const db = require('../db');

function validate(steam_id, username) {
  if (!Number.isInteger(steam_id) || steam_id <= 0) return 'Steam ID must be a positive whole number.';
  if (!username || !username.trim()) return 'Username is required.';
  if (username.trim().length > 50) return 'Username must be 50 characters or fewer.';
  return null;
}

// List (default A-Z by username). Optional ?q= searches steam_id or username.
router.get('/', async (req, res) => {
  const dir = req.query.sort === 'desc' ? 'DESC' : 'ASC';
  const q = (req.query.q || '').trim();
  try {
    const [rows] = q
      ? await db.query(
          `SELECT steam_id, username FROM users
           WHERE CAST(steam_id AS CHAR) LIKE ? OR username LIKE ?
           ORDER BY username ${dir}`, [`%${q}%`, `%${q}%`])
      : await db.query(`SELECT steam_id, username FROM users ORDER BY username ${dir}`);
    res.json(rows);
  } catch (e) { res.status(500).json({ error: 'Could not load users.' }); }
});

// View profile
router.get('/:id', async (req, res) => {
  try {
    const [rows] = await db.query('SELECT steam_id, username FROM users WHERE steam_id = ?', [req.params.id]);
    if (!rows.length) return res.status(404).json({ error: 'User not found.' });
    res.json(rows[0]);
  } catch (e) { res.status(500).json({ error: 'Could not load profile.' }); }
});

// Add
router.post('/', async (req, res) => {
  const steam_id = Number(req.body.steam_id);
  const username = (req.body.username || '').trim();
  const err = validate(steam_id, username);
  if (err) return res.status(400).json({ error: err });
  try {
    await db.query('INSERT INTO users (steam_id, username) VALUES (?, ?)', [steam_id, username]);
    res.status(201).json({ steam_id, username });
  } catch (e) {
    if (e.code === 'ER_DUP_ENTRY') return res.status(409).json({ error: 'That Steam ID is already registered.' });
    res.status(500).json({ error: 'Could not add user.' });
  }
});

// Update display name (steam_id cannot change)
router.put('/:id', async (req, res) => {
  const username = (req.body.username || '').trim();
  const err = validate(Number(req.params.id), username);
  if (err) return res.status(400).json({ error: err });
  try {
    const [r] = await db.query('UPDATE users SET username = ? WHERE steam_id = ?', [username, req.params.id]);
    if (!r.affectedRows) return res.status(404).json({ error: 'User not found.' });
    res.json({ steam_id: Number(req.params.id), username });
  } catch (e) { res.status(500).json({ error: 'Could not update user.' }); }
});

// Delete. Blocked if other tables (library, wishlist, transactions...) still reference the user.
router.delete('/:id', async (req, res) => {
  try {
    const [r] = await db.query('DELETE FROM users WHERE steam_id = ?', [req.params.id]);
    if (!r.affectedRows) return res.status(404).json({ error: 'User not found.' });
    res.json({ deleted: Number(req.params.id) });
  } catch (e) {
    if (e.code === 'ER_ROW_IS_REFERENCED_2')
      return res.status(409).json({ error: 'Cannot delete: this user still has library, wishlist, favorites or transaction records.' });
    res.status(500).json({ error: 'Could not delete user.' });
  }
});

module.exports = router;