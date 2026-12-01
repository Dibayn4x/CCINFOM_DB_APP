CREATE DATABASE IF NOT EXISTS cogs;
USE cogs;

CREATE TABLE IF NOT EXISTS users (
  steam_id INT PRIMARY KEY,
  username VARCHAR(50) NOT NULL
);

-- 10 starter records (requirement: at least 10 per table)
INSERT INTO users (steam_id, username) VALUES
(1001, 'PixelPaladin'), (1002, 'NightOwlGamer'), (1003, 'CelesteClimber'),
(1004, 'FarmerJo'),     (1005, 'KnightOfHollow'), (1006, 'SpeedrunSam'),
(1007, 'CozyCat'),      (1008, 'BossRushBea'),    (1009, 'LootGoblin'),
(1010, 'QuestMaster');
