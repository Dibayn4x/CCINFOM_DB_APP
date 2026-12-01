-- SQL used by the game functions and the Game Library Report (Aninias)
-- The ? marks are filled in by the Java code.

-- Add a game
INSERT INTO games (game_id, developer_id, game_name, genre, status, release_date)
VALUES (?, ?, ?, ?, ?, ?);

-- Update a game's status (Available / Unavailable)
UPDATE games SET status = ? WHERE game_id = ?;

-- Delete: remove an Unavailable game from every user's library
-- First check the game's status. Only delete if it is Unavailable.
SELECT status FROM games WHERE game_id = ?;
DELETE FROM user_library WHERE game_id = ?;

-- View one game
SELECT g.game_id, g.developer_id, d.developer_name, g.game_name, g.genre, g.status, g.release_date
FROM games g JOIN developers d ON d.developer_id = g.developer_id
WHERE g.game_id = ?;

-- View the games in a user's library
SELECT g.game_id, g.status, g.game_name, g.genre
FROM games g JOIN user_library ul ON ul.game_id = g.game_id
WHERE ul.steam_id = ?
ORDER BY g.game_name ASC;

-- List games by release date (newest first)
SELECT g.game_id, g.game_name, g.genre, g.status, g.release_date, d.developer_name
FROM games g JOIN developers d ON d.developer_id = g.developer_id
ORDER BY g.release_date DESC;

-- Game Library Report
-- Shows the games released between two dates, with their developer.
SELECT g.game_id, g.developer_id, d.developer_name, g.game_name, g.genre, g.status, g.release_date
FROM games g JOIN developers d ON d.developer_id = g.developer_id
WHERE g.release_date BETWEEN ? AND ?
ORDER BY g.release_date ASC, g.game_name ASC;
