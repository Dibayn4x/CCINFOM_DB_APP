-- SQL used by the developer functions and report (Banzon)
-- The ? marks are filled in by the Java code.

-- Add a developer
INSERT INTO developers (developer_id, developer_name, steam_id) VALUES (?, ?, ?);

-- Rename a developer (the id stays the same)
UPDATE developers SET developer_name = ? WHERE developer_id = ?;

-- Delete a developer
-- First count their games. Only delete if the count is 0.
SELECT COUNT(*) FROM games WHERE developer_id = ?;
DELETE FROM developers WHERE developer_id = ?;

-- View a developer and their games (by id)
SELECT d.developer_id, d.developer_name, g.game_id, g.game_name
FROM developers d
LEFT JOIN games g ON g.developer_id = d.developer_id
WHERE d.developer_id = ?
ORDER BY g.game_name;

-- View a developer and their games (by name)
SELECT d.developer_id, d.developer_name, g.game_id, g.game_name
FROM developers d
LEFT JOIN games g ON g.developer_id = d.developer_id
WHERE d.developer_name LIKE CONCAT('%', ?, '%')
ORDER BY d.developer_name, g.game_name;

-- List developers A to Z
SELECT developer_id, developer_name FROM developers ORDER BY developer_name ASC;

-- List developers by most games published
SELECT d.developer_id, d.developer_name, COUNT(g.game_id) AS published_count
FROM developers d
LEFT JOIN games g ON g.developer_id = d.developer_id
GROUP BY d.developer_id, d.developer_name
ORDER BY published_count DESC, d.developer_name ASC;

-- Customer Game Ownership Report
-- Shows each user and the games they bought between two dates.
-- Only completed purchases are counted.
SELECT u.steam_id, u.username,
       g.game_id, g.game_name, g.genre,
       t.transaction_id, t.purchase_date, ul.lib_status
FROM user_library ul
JOIN transactions t ON t.steam_id = ul.steam_id
JOIN transaction_detail td ON td.transaction_id = t.transaction_id AND td.game_id = ul.game_id
JOIN games g        ON g.game_id  = ul.game_id
JOIN users u        ON u.steam_id = ul.steam_id
WHERE t.transaction_status = 'Completed'
  AND t.purchase_date BETWEEN ? AND ?
ORDER BY u.username ASC, t.purchase_date ASC;

-- Report total: number of games each user bought in the same dates
SELECT u.steam_id, u.username, COUNT(DISTINCT ul.game_id) AS games_owned
FROM user_library ul
JOIN transactions t ON t.steam_id = ul.steam_id
JOIN transaction_detail td ON td.transaction_id = t.transaction_id AND td.game_id = ul.game_id
JOIN users u        ON u.steam_id = ul.steam_id
WHERE t.transaction_status = 'Completed'
  AND t.purchase_date BETWEEN ? AND ?
GROUP BY u.steam_id, u.username
ORDER BY games_owned DESC, u.username ASC;
