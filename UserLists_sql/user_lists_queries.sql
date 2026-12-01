-- SQL used by the library, favorites and wishlist functions (all members)
-- The ? marks are filled in by the Java code.

-- ===== USER LIBRARY =====

-- Add a purchased game (only if the game is Available)
SELECT status FROM games WHERE game_id = ?;
INSERT INTO user_library (steam_id, game_id, lib_status, date_added) VALUES (?, ?, 'Available', ?);
-- the user owns it now, so take it off their wishlist
DELETE FROM user_wishlist WHERE steam_id = ? AND game_id = ?;

-- Remove a game from a library
DELETE FROM user_library WHERE steam_id = ? AND game_id = ?;

-- Update the library status
UPDATE user_library SET lib_status = ? WHERE steam_id = ? AND game_id = ?;

-- View a user's library, game names A to Z
SELECT ul.game_id, g.game_name, g.genre, ul.lib_status, ul.date_added
FROM user_library ul JOIN games g ON g.game_id = ul.game_id
WHERE ul.steam_id = ?
ORDER BY g.game_name ASC;

-- View a user's library, newest added first
SELECT ul.game_id, g.game_name, g.genre, ul.lib_status, ul.date_added
FROM user_library ul JOIN games g ON g.game_id = ul.game_id
WHERE ul.steam_id = ?
ORDER BY ul.date_added DESC;

-- Only the games added between two dates
SELECT ul.game_id, g.game_name, g.genre, ul.lib_status, ul.date_added
FROM user_library ul JOIN games g ON g.game_id = ul.game_id
WHERE ul.steam_id = ? AND ul.date_added BETWEEN ? AND ?
ORDER BY ul.date_added DESC;

-- ===== USER FAVORITES =====

-- Add a favorite
INSERT INTO user_favorites (steam_id, game_id, date_added) VALUES (?, ?, ?);

-- Remove a favorite
DELETE FROM user_favorites WHERE steam_id = ? AND game_id = ?;

-- Change the date a favorite was added
UPDATE user_favorites SET date_added = ? WHERE steam_id = ? AND game_id = ?;

-- View a user's favorites, game names A to Z
SELECT f.game_id, g.game_name, g.genre, f.date_added
FROM user_favorites f JOIN games g ON g.game_id = f.game_id
WHERE f.steam_id = ?
ORDER BY g.game_name ASC;

-- ===== USER WISHLIST =====

-- Add to wishlist (only if the user doesn't own the game yet)
SELECT 1 FROM user_library WHERE steam_id = ? AND game_id = ?;
INSERT INTO user_wishlist (steam_id, game_id, priority, date_added) VALUES (?, ?, ?, ?);

-- Change priority (1 = want the most, 5 = want the least)
UPDATE user_wishlist SET priority = ? WHERE steam_id = ? AND game_id = ?;

-- Remove from wishlist
DELETE FROM user_wishlist WHERE steam_id = ? AND game_id = ?;

-- View a user's wishlist, most wanted first
SELECT w.game_id, g.game_name, g.genre, w.priority, w.date_added
FROM user_wishlist w JOIN games g ON g.game_id = w.game_id
WHERE w.steam_id = ?
ORDER BY w.priority ASC, g.game_name ASC;

-- View a user's wishlist, game names A to Z
SELECT w.game_id, g.game_name, g.genre, w.priority, w.date_added
FROM user_wishlist w JOIN games g ON g.game_id = w.game_id
WHERE w.steam_id = ?
ORDER BY g.game_name ASC;
