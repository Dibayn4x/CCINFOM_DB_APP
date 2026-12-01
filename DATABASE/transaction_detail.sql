USE cogs;

-- Transaction Detail Record: the games (and price paid) inside each transaction.
-- Needs the transactions and games tables. Deleting a transaction removes its detail rows.
CREATE TABLE IF NOT EXISTS transaction_detail (
  transaction_id INT NOT NULL,
  game_id INT NOT NULL,
  game_price DECIMAL(10,2) NOT NULL CHECK (game_price >= 0),
  PRIMARY KEY (transaction_id, game_id),
  FOREIGN KEY (transaction_id) REFERENCES transactions(transaction_id) ON DELETE CASCADE,
  FOREIGN KEY (game_id) REFERENCES games(game_id)
);

-- Sample rows (MySQL 8). Pairs the n-th transaction with the n-th game, so it works with any game ids.
INSERT IGNORE INTO transaction_detail (transaction_id, game_id, game_price)
SELECT t.transaction_id, g.game_id, 100 + g.rn * 40
FROM (SELECT transaction_id, ROW_NUMBER() OVER (ORDER BY transaction_id) AS rn FROM transactions) t
JOIN (SELECT game_id, ROW_NUMBER() OVER (ORDER BY game_id) AS rn FROM games) g ON g.rn = t.rn;

-- A second game for the first five transactions, so some have more than one row.
INSERT IGNORE INTO transaction_detail (transaction_id, game_id, game_price)
SELECT t.transaction_id, g.game_id, 100 + g.rn * 40
FROM (SELECT transaction_id, ROW_NUMBER() OVER (ORDER BY transaction_id) AS rn FROM transactions) t
JOIN (SELECT game_id, ROW_NUMBER() OVER (ORDER BY game_id) AS rn,
             COUNT(*) OVER () AS cnt FROM games) g ON g.rn = (t.rn % g.cnt) + 1
WHERE t.rn <= 5;
