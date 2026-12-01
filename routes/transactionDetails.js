const router = require('express').Router();
const db = require('../db');

const validPrice = p => p !== '' && p !== null && !isNaN(Number(p)) && Number(p) >= 0 && Number(p) < 100000000;

// Games for the dropdowns
router.get('/games/list', async (req, res) => {
  try {
    const [rows] = await db.query('SELECT game_id, game_name FROM games ORDER BY game_name');
    res.json(rows);
  } catch (e) { res.status(500).json({ error: 'Could not load games.' }); }
});

// List / view. Filters: transaction_id, game_id. sort=game (by game_id) | price (highest first)
router.get('/', async (req, res) => {
  const { transaction_id, game_id, sort } = req.query;
  const where = [], args = [];
  if (transaction_id) { where.push('d.transaction_id = ?'); args.push(transaction_id); }
  if (game_id) { where.push('d.game_id = ?'); args.push(game_id); }
  const order = sort === 'price' ? 'd.game_price DESC, d.game_id' : 'd.transaction_id, d.game_id';
  try {
    const [rows] = await db.query(
      `SELECT d.transaction_id, d.game_id, g.game_name, d.game_price, t.transaction_status
       FROM transaction_detail d
       JOIN games g ON g.game_id = d.game_id
       JOIN transactions t ON t.transaction_id = d.transaction_id
       ${where.length ? 'WHERE ' + where.join(' AND ') : ''} ORDER BY ${order}`, args);
    res.json(rows);
  } catch (e) { res.status(500).json({ error: 'Could not load transaction details.' }); }
});

// Add a game + price to a transaction (only while the transaction is Pending)
router.post('/', async (req, res) => {
  const transaction_id = Number(req.body.transaction_id), game_id = Number(req.body.game_id);
  const { game_price } = req.body;
  if (!Number.isInteger(transaction_id) || transaction_id <= 0) return res.status(400).json({ error: 'Enter a valid transaction ID.' });
  if (!Number.isInteger(game_id) || game_id <= 0) return res.status(400).json({ error: 'Pick a game.' });
  if (!validPrice(game_price)) return res.status(400).json({ error: 'Enter a valid price (0 or more).' });
  try {
    const [t] = await db.query('SELECT transaction_status FROM transactions WHERE transaction_id = ?', [transaction_id]);
    if (!t.length) return res.status(404).json({ error: 'No transaction with that ID.' });
    if (t[0].transaction_status !== 'Pending')
      return res.status(409).json({ error: 'Games can only be added to Pending transactions.' });
    await db.query('INSERT INTO transaction_detail (transaction_id, game_id, game_price) VALUES (?, ?, ?)',
      [transaction_id, game_id, Number(game_price).toFixed(2)]);
    res.status(201).json({ transaction_id, game_id });
  } catch (e) {
    if (e.code === 'ER_DUP_ENTRY') return res.status(409).json({ error: 'That game is already in this transaction.' });
    if (e.code === 'ER_NO_REFERENCED_ROW_2') return res.status(400).json({ error: 'Unknown transaction or game.' });
    res.status(500).json({ error: 'Could not add game to transaction.' });
  }
});

// Correct the price of one transaction-game pair
router.put('/:tid/:gid', async (req, res) => {
  if (!validPrice(req.body.game_price)) return res.status(400).json({ error: 'Enter a valid price (0 or more).' });
  try {
    const [r] = await db.query('UPDATE transaction_detail SET game_price = ? WHERE transaction_id = ? AND game_id = ?',
      [Number(req.body.game_price).toFixed(2), req.params.tid, req.params.gid]);
    if (!r.affectedRows) return res.status(404).json({ error: 'Detail row not found.' });
    res.json({ updated: true });
  } catch (e) { res.status(500).json({ error: 'Could not update price.' }); }
});

// Remove a row (not from Completed transactions: purchase history is kept)
router.delete('/:tid/:gid', async (req, res) => {
  try {
    const [t] = await db.query('SELECT transaction_status FROM transactions WHERE transaction_id = ?', [req.params.tid]);
    if (!t.length) return res.status(404).json({ error: 'Transaction not found.' });
    if (t[0].transaction_status === 'Completed')
      return res.status(409).json({ error: 'Rows of Completed transactions cannot be removed.' });
    const [r] = await db.query('DELETE FROM transaction_detail WHERE transaction_id = ? AND game_id = ?',
      [req.params.tid, req.params.gid]);
    if (!r.affectedRows) return res.status(404).json({ error: 'Detail row not found.' });
    res.json({ deleted: true });
  } catch (e) { res.status(500).json({ error: 'Could not remove row.' }); }
});

module.exports = router;
