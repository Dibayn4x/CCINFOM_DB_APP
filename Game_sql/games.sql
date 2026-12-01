-- Game table (Aninias)
-- Run this after developers.sql, because it needs the developers table.
USE cogs;

-- status: Available = still sold, Unavailable = off the market
CREATE TABLE IF NOT EXISTS games (
  game_id      INT          PRIMARY KEY,
  developer_id INT          NOT NULL,
  game_name    VARCHAR(100) NOT NULL,
  genre        VARCHAR(50)  NOT NULL,
  status       ENUM('Available','Unavailable') NOT NULL DEFAULT 'Available',
  release_date DATE         NOT NULL,
  -- a developer with games can't be deleted
  CONSTRAINT fk_game_developer
    FOREIGN KEY (developer_id) REFERENCES developers (developer_id)
    ON DELETE RESTRICT ON UPDATE CASCADE
);

-- 10 sample games
INSERT IGNORE INTO games (game_id, developer_id, game_name, genre, status, release_date) VALUES
(1,  2, 'Hollow Knight',  'Souls-Like',  'Available',   '2017-02-24'),
(2,  3, 'Celeste',        'Platformer',  'Available',   '2018-01-25'),
(3,  1, 'Stardew Valley', 'Simulation',  'Available',   '2016-02-26'),
(4,  4, 'Hades',          'Roguelike',   'Available',   '2020-09-17'),
(5,  4, 'Bastion',        'Action RPG',  'Available',   '2011-07-20'),
(6,  5, 'Terraria',       'Sandbox',     'Available',   '2011-05-16'),
(7,  6, 'Slay the Spire', 'Deckbuilder', 'Available',   '2019-01-23'),
(8,  7, 'Dead Cells',     'Roguelike',   'Available',   '2018-08-07'),
(9,  8, 'Don''t Starve',  'Survival',    'Unavailable', '2013-04-23'),
(10, 4, 'Transistor',     'Action RPG',  'Available',   '2014-05-20');
