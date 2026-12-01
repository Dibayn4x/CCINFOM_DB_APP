-- Developer table (Banzon)
-- Run this after schema.sql, because it needs the users table.
USE cogs;

-- steam_id: links a developer to a user account (optional, one user per developer)
CREATE TABLE IF NOT EXISTS developers (
  developer_id   INT          PRIMARY KEY,
  developer_name VARCHAR(100) NOT NULL,
  steam_id       INT          NULL UNIQUE,
  CONSTRAINT fk_developer_user
    FOREIGN KEY (steam_id) REFERENCES users (steam_id)
    ON DELETE RESTRICT ON UPDATE CASCADE
);

-- 10 sample developers
-- 9 and 10 have no games, so they can be used to test delete
INSERT IGNORE INTO developers (developer_id, developer_name, steam_id) VALUES
(1,  'ConcernedApe',       1004),
(2,  'Team Cherry',        1005),
(3,  'Maddy Makes Games',  1003),
(4,  'Supergiant Games',   NULL),
(5,  'Re-Logic',           NULL),
(6,  'Mega Crit',          NULL),
(7,  'Motion Twin',        NULL),
(8,  'Klei Entertainment', NULL),
(9,  'Toby Fox',           NULL),
(10, 'Mojang Studios',     NULL);

-- Note for the games table:
-- developer_id should be written like this so a developer with games can't be deleted
--   developer_id INT NOT NULL,
--   FOREIGN KEY (developer_id) REFERENCES developers (developer_id)
--     ON DELETE RESTRICT ON UPDATE CASCADE
