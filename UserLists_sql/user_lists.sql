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
-- each one matches a Completed purchase in the transactions table
INSERT IGNORE INTO user_library (steam_id, game_id, lib_status, date_added) VALUES
(1005, 1,  'Available', '2023-03-14'),
(1003, 2,  'Available', '2025-02-02'),
(1004, 3,  'Available', '2024-12-25'),
(1001, 4,  'Available', '2024-06-10'),
(1001, 7,  'Available', '2024-07-01'),
(1006, 2,  'Available', '2023-11-20'),
(1007, 3,  'Available', '2025-05-05'),
(1009, 6,  'Available', '2022-09-30'),
(1002, 5,  'Available', '2021-01-01'),
(1002, 10, 'Available', '2021-01-01');

-- 10 sample favorites (games the user owns)
INSERT IGNORE INTO user_favorites (steam_id, game_id, date_added) VALUES
(1001, 4,  '2024-06-12'),
(1001, 7,  '2024-07-05'),
(1002, 5,  '2021-02-01'),
(1002, 10, '2021-03-15'),
(1003, 2,  '2025-02-10'),
(1004, 3,  '2025-01-01'),
(1005, 1,  '2023-04-01'),
(1006, 2,  '2023-12-01'),
(1007, 3,  '2025-05-20'),
(1009, 6,  '2022-10-15');

-- 10 sample wishlist rows (games the user does NOT own yet)
INSERT IGNORE INTO user_wishlist (steam_id, game_id, priority, date_added) VALUES
(1001, 1,  1, '2025-01-10'),
(1001, 2,  2, '2025-01-11'),
(1002, 4,  1, '2024-11-01'),
(1003, 1,  1, '2025-03-01'),
(1004, 6,  2, '2025-02-14'),
(1005, 4,  1, '2024-08-08'),
(1006, 8,  3, '2024-01-20'),
(1008, 4,  1, '2025-08-01'),
(1010, 3,  2, '2025-06-06'),
(1010, 7,  1, '2025-06-07');
