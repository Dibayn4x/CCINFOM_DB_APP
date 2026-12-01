-- User Library, Favorites and Wishlist tables (all members)
-- Run this after games.sql, because it needs the users and games tables.
USE cogs;

-- Games a user owns
CREATE TABLE IF NOT EXISTS user_library (
  steam_id   INT  NOT NULL,
  game_id    INT  NOT NULL,
  lib_status ENUM('Available','Unavailable') NOT NULL DEFAULT 'Available',
  date_added DATE NOT NULL,
  PRIMARY KEY (steam_id, game_id),
  CONSTRAINT fk_library_user FOREIGN KEY (steam_id) REFERENCES users (steam_id)
    ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_library_game FOREIGN KEY (game_id) REFERENCES games (game_id)
    ON DELETE RESTRICT ON UPDATE CASCADE
);

-- A user's favorite games
CREATE TABLE IF NOT EXISTS user_favorites (
  steam_id   INT  NOT NULL,
  game_id    INT  NOT NULL,
  date_added DATE NOT NULL,
  PRIMARY KEY (steam_id, game_id),
  CONSTRAINT fk_favorite_user FOREIGN KEY (steam_id) REFERENCES users (steam_id)
    ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_favorite_game FOREIGN KEY (game_id) REFERENCES games (game_id)
    ON DELETE RESTRICT ON UPDATE CASCADE
);

-- Games a user wants to buy
-- priority: 1 = want the most, 5 = want the least
CREATE TABLE IF NOT EXISTS user_wishlist (
  steam_id   INT     NOT NULL,
  game_id    INT     NOT NULL,
  priority   TINYINT NOT NULL DEFAULT 3,
  date_added DATE    NOT NULL,
  PRIMARY KEY (steam_id, game_id),
  CONSTRAINT chk_wishlist_priority CHECK (priority BETWEEN 1 AND 5),
  CONSTRAINT fk_wishlist_user FOREIGN KEY (steam_id) REFERENCES users (steam_id)
    ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT fk_wishlist_game FOREIGN KEY (game_id) REFERENCES games (game_id)
    ON DELETE RESTRICT ON UPDATE CASCADE
);

-- 10 sample library rows
-- each one matches a Completed purchase in transactions.sql + transaction_detail.sql
-- (except the last one, which has no purchase, so date-filtered reports leave it out)
INSERT IGNORE INTO user_library (steam_id, game_id, lib_status, date_added) VALUES
(1001, 1,  'Available', '2025-01-05'),
(1001, 2,  'Available', '2025-01-05'),
(1002, 2,  'Available', '2025-01-18'),
(1002, 3,  'Available', '2025-01-18'),
(1004, 4,  'Available', '2025-02-14'),
(1004, 5,  'Available', '2025-02-14'),
(1006, 6,  'Available', '2025-03-09'),
(1008, 8,  'Available', '2025-04-04'),
(1010, 10, 'Available', '2025-05-01'),
(1009, 4,  'Available', '2024-11-11');

-- 10 sample favorites (games the user owns)
INSERT IGNORE INTO user_favorites (steam_id, game_id, date_added) VALUES
(1001, 1,  '2025-01-10'),
(1001, 2,  '2025-01-12'),
(1002, 2,  '2025-01-20'),
(1002, 3,  '2025-02-01'),
(1004, 4,  '2025-02-20'),
(1004, 5,  '2025-03-01'),
(1006, 6,  '2025-03-15'),
(1008, 8,  '2025-04-10'),
(1010, 10, '2025-05-05'),
(1009, 4,  '2024-12-01');

-- 10 sample wishlist rows (games the user does NOT own yet)
INSERT IGNORE INTO user_wishlist (steam_id, game_id, priority, date_added) VALUES
(1001, 4,  1, '2025-02-01'),
(1001, 6,  2, '2025-02-02'),
(1002, 1,  1, '2025-02-10'),
(1003, 1,  1, '2025-03-01'),
(1003, 4,  2, '2025-03-02'),
(1004, 6,  2, '2025-03-05'),
(1005, 4,  1, '2025-03-10'),
(1006, 8,  3, '2025-03-20'),
(1007, 3,  2, '2025-04-01'),
(1010, 7,  1, '2025-05-10');
