const router = require('express').Router();
const db = require('../db');

const METHODS = ['Credit Card', 'GCash', 'PayPal'];
const STATUSES = ['Pending', 'Completed', 'Cancelled'];
const COLS = `t.transaction_id, t.steam_id, u.username,
              DATE_FORMAT(t.purchase_date, '%Y-%m-%d') AS purchase_date,
              t.payment_method, t.transaction_status`;
const FROM = 'FROM transactions t JOIN users u ON u.steam_id = t.steam_id';
const validDate = d => /^\d{4}-\d{2}-\d{2}$/.test(d || '') && !isNaN(Date.parse(d));

// List. Filters: steam_id, status, from, to (purchase date). sort=date|id
router.get('/', async (req, res) => {
  const { steam_id, status, from, to, sort } = req.query;
  const where = [], args = [];
  if (steam_id) { where.push('t.steam_id = ?'); args.push(steam_id); }
  if (status) { where.push('t.transaction_status = ?'); args.push(status); }
  if (from) { where.push('t.purchase_date >= ?'); args.push(from); }
  if (to) { where.push('t.purchase_date <= ?'); args.push(to); }
  const order = sort === 'id' ? 't.transaction_id' : 't.purchase_date DESC, t.transaction_id DESC';
  try {
    const [rows] = await db.query(
      `SELECT ${COLS} ${FROM} ${where.length ? 'WHERE ' + where.join(' AND ') : ''} ORDER BY ${order}`, args);
    res.json(rows);
  } catch (e) { res.status(500).json({ error: 'Could not load transactions.' }); }
});

// View one (with its user and status)
router.get('/:id', async (req, res) => {
  try {
    const [rows] = await db.query(`SELECT ${COLS} ${FROM} WHERE t.transaction_id = ?`, [req.params.id]);
    if (!rows.length) return res.status(404).json({ error: 'Transaction not found.' });
    res.json(rows[0]);
  } catch (e) { res.status(500).json({ error: 'Could not load transaction.' }); }
});

// Add a header
router.post('/', async (req, res) => {
  const steam_id = Number(req.body.steam_id);
  const { purchase_date, payment_method, transaction_status } = req.body;
  if (!Number.isInteger(steam_id) || steam_id <= 0) return res.status(400).json({ error: 'Enter a valid Steam ID.' });
  if (!validDate(purchase_date)) return res.status(400).json({ error: 'Enter a valid purchase date.' });
  if (!METHODS.includes(payment_method)) return res.status(400).json({ error: 'Pick a payment method.' });
  if (!STATUSES.includes(transaction_status)) return res.status(400).json({ error: 'Pick a status.' });
  try {
    const [r] = await db.query(
      'INSERT INTO transactions (steam_id, purchase_date, payment_method, transaction_status) VALUES (?, ?, ?, ?)',
      [steam_id, purchase_date, payment_method, transaction_status]);
    res.status(201).json({ transaction_id: r.insertId });
  } catch (e) {
    if (e.code === 'ER_NO_REFERENCED_ROW_2') return res.status(400).json({ error: 'No user with that Steam ID.' });
    res.status(500).json({ error: 'Could not add transaction.' });
  }
});

// Update ONLY payment_method and transaction_status
router.put('/:id', async (req, res) => {
  const { payment_method, transaction_status } = req.body;
  if (!METHODS.includes(payment_method)) return res.status(400).json({ error: 'Pick a payment method.' });
  if (!STATUSES.includes(transaction_status)) return res.status(400).json({ error: 'Pick a status.' });
  try {
    const [r] = await db.query(
      'UPDATE transactions SET payment_method = ?, transaction_status = ? WHERE transaction_id = ?',
      [payment_method, transaction_status, req.params.id]);
    if (!r.affectedRows) return res.status(404).json({ error: 'Transaction not found.' });
    res.json({ transaction_id: Number(req.params.id) });
  } catch (e) { res.status(500).json({ error: 'Could not update transaction.' }); }
});

// Delete only cancelled transactions (completed history is kept).
// Detail rows go with it once the detail table uses ON DELETE CASCADE.
router.delete('/:id', async (req, res) => {
  try {
    const [rows] = await db.query('SELECT transaction_status FROM transactions WHERE transaction_id = ?', [req.params.id]);
    if (!rows.length) return res.status(404).json({ error: 'Transaction not found.' });
    if (rows[0].transaction_status !== 'Cancelled')
      return res.status(409).json({ error: 'Only cancelled transactions can be deleted. Completed purchase history is kept.' });
    await db.query('DELETE FROM transactions WHERE transaction_id = ?', [req.params.id]);
    res.json({ deleted: Number(req.params.id) });
  } catch (e) {
    if (e.code === 'ER_ROW_IS_REFERENCED_2')
      return res.status(409).json({ error: 'This transaction still has detail rows. Remove them first.' });
    res.status(500).json({ error: 'Could not delete transaction.' });
  }
});

module.exports = router;
