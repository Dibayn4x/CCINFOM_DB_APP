// routes/reports.js
// Genre, Ownership and Purchase reports.
// Save as routes/reports.js. In server.js add:
//   app.use('/api/reports', require('./routes/reports'));

const express = require('express');

const pool = require('../db'); 
const router = express.Router();
const isDate = s => /^\d{4}-\d{2}-\d{2}$/.test(s || '');

// Returns {start, end} (either may be null when optional) or throws a message.
function readRange(q, required) {
  const start = q.start || null, end = q.end || null;
  if (required && (!start || !end)) throw new Error('Choose a start date and an end date.');
  if ((start && !isDate(start)) || (end && !isDate(end))) throw new Error('Dates must look like YYYY-MM-DD.');
  if ((start && !end) || (!start && end)) throw new Error('Choose both a start date and an end date.');
  if (start && start > end) throw new Error('The start date cannot be after the end date.');
  return { start, end };
}

const fail = (res, e) => res.status(400).json({ error: e.message || 'Request failed.' });

// ---- list of genres for the dropdown ----
router.get('/genres', async (req, res) => {
  try {
    const [rows] = await pool.query('SELECT DISTINCT genre FROM games ORDER BY genre');
    res.json(rows.map(r => r.genre));
  } catch (e) { fail(res, e); }
});

// ---- Game Genre Report ----
// GET /api/reports/genre?start=&end=&genre=
router.get('/genre', async (req, res) => {
  try {
    const { start, end } = readRange(req.query, false);
    let sql = `SELECT g.genre, g.game_name, d.developer_name,
                      DATE_FORMAT(g.release_date, '%Y-%m-%d') AS release_date
               FROM games g JOIN developers d ON d.developer_id = g.developer_id
               WHERE 1=1 `;
    const p = [];
    if (start) { sql += 'AND g.release_date BETWEEN ? AND ? '; p.push(start, end); }
    if (req.query.genre) { sql += 'AND g.genre = ? '; p.push(req.query.genre); }
    sql += 'ORDER BY g.genre ASC, g.game_name ASC';
    const [rows] = await pool.query(sql, p);
    res.json(rows);
  } catch (e) { fail(res, e); }
});

// ---- Customer Game Ownership Report ----
// GET /api/reports/ownership?steam_id=&start=&end=
// Library is the ownership source. With dates, only entries bought in a
// Completed transaction inside the range are counted.
router.get('/ownership', async (req, res) => {
  try {
    const { start, end } = readRange(req.query, false);
    let sql = `SELECT u.steam_id, u.username,
                      COUNT(DISTINCT g.game_id) AS game_count,
                      GROUP_CONCAT(DISTINCT g.game_name ORDER BY g.game_name SEPARATOR ', ') AS owned_games
               FROM users u
               JOIN user_library ul ON ul.steam_id = u.steam_id
               JOIN games g ON g.game_id = ul.game_id
               WHERE 1=1 `;
    const p = [];
    if (req.query.steam_id) {
      const id = Number(req.query.steam_id);
      if (!Number.isInteger(id)) throw new Error('Steam ID must be a whole number.');
      sql += 'AND u.steam_id = ? '; p.push(id);
    }
    if (start) {
      sql += `AND EXISTS (SELECT 1 FROM transactions t
                          JOIN transaction_detail td ON td.transaction_id = t.transaction_id
                          WHERE t.steam_id = ul.steam_id AND td.game_id = ul.game_id
                            AND t.transaction_status = 'Completed'
                            AND t.purchase_date BETWEEN ? AND ?) `;
      p.push(start, end);
    }
    sql += 'GROUP BY u.steam_id, u.username ORDER BY u.username ASC';
    const [rows] = await pool.query(sql, p);
    res.json(rows.map(r => ({ ...r, game_count: Number(r.game_count) })));
  } catch (e) { fail(res, e); }
});

// ---- Game Purchase Transaction Report ----
// GET /api/reports/purchases?start=&end=&sort=amount|purchases
router.get('/purchases', async (req, res) => {
  try {
    const { start, end } = readRange(req.query, true);
    const order = req.query.sort === 'purchases'
      ? 'purchases DESC, total_paid DESC'
      : 'total_paid DESC, purchases DESC';           // whitelisted, never user text
    const [rows] = await pool.query(
      `SELECT g.game_id, g.game_name, d.developer_name, g.genre,
              COUNT(td.game_id) AS purchases, SUM(td.game_price) AS total_paid
       FROM transactions t
       JOIN transaction_detail td ON td.transaction_id = t.transaction_id
       JOIN games g ON g.game_id = td.game_id
       JOIN developers d ON d.developer_id = g.developer_id
       WHERE t.purchase_date BETWEEN ? AND ? AND t.transaction_status = 'Completed'
       GROUP BY g.game_id, g.game_name, d.developer_name, g.genre
       ORDER BY ${order}, g.game_name ASC`, [start, end]);

    const out = rows.map(r => ({ ...r, purchases: Number(r.purchases), total_paid: Number(r.total_paid) }));
    res.json({
      rows: out,
      grand_total_purchases: out.reduce((s, r) => s + r.purchases, 0),
      overall_revenue: out.reduce((s, r) => s + r.total_paid, 0),
    });
  } catch (e) { fail(res, e); }
});

// ---- developers list for the dropdown ----
router.get('/developers', async (req, res) => {
  try {
    const [rows] = await pool.query('SELECT developer_id, developer_name FROM developers ORDER BY developer_name');
    res.json(rows);
  } catch (e) { fail(res, e); }
});

// ---- Game Library Report ----
// GET /api/reports/library?start=&end=&genre=&status=&developer_id=
// Date range required; genre, status and developer are optional.
router.get('/library', async (req, res) => {
  try {
    const { start, end } = readRange(req.query, true);
    let sql = `SELECT g.game_id, g.game_name, g.genre, g.status,
                      DATE_FORMAT(g.release_date, '%Y-%m-%d') AS release_date, d.developer_name
               FROM games g JOIN developers d ON d.developer_id = g.developer_id
               WHERE g.release_date BETWEEN ? AND ? `;
    const p = [start, end];
    if (req.query.genre) { sql += 'AND g.genre = ? '; p.push(req.query.genre); }
    if (req.query.status) {
      if (!['Available', 'Unavailable'].includes(req.query.status)) throw new Error('Status must be Available or Unavailable.');
      sql += 'AND g.status = ? '; p.push(req.query.status);
    }
    if (req.query.developer_id) {
      const id = Number(req.query.developer_id);
      if (!Number.isInteger(id)) throw new Error('Developer must be a whole number.');
      sql += 'AND g.developer_id = ? '; p.push(id);
    }
    sql += 'ORDER BY g.release_date ASC, g.game_name ASC';
    const [rows] = await pool.query(sql, p);
    res.json(rows);
  } catch (e) { fail(res, e); }
});

module.exports = router;
