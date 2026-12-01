USE cogs;

-- Transaction Record (header). Needs the users table only.
CREATE TABLE IF NOT EXISTS transactions (
  transaction_id INT AUTO_INCREMENT PRIMARY KEY,
  steam_id INT NOT NULL,
  purchase_date DATE NOT NULL,
  payment_method VARCHAR(30) NOT NULL,
  transaction_status ENUM('Pending','Completed','Cancelled') NOT NULL DEFAULT 'Pending',
  FOREIGN KEY (steam_id) REFERENCES users(steam_id)
);

-- Assumes users 1001-1010 exist (schema.sql). Explicit ids so re-running is safe.
INSERT IGNORE INTO transactions (transaction_id, steam_id, purchase_date, payment_method, transaction_status) VALUES
(1,1001,'2025-01-05','Credit Card','Completed'),
(2,1002,'2025-01-18','GCash','Completed'),
(3,1003,'2025-02-02','PayPal','Pending'),
(4,1004,'2025-02-14','GCash','Completed'),
(5,1005,'2025-03-01','Credit Card','Cancelled'),
(6,1006,'2025-03-09','PayPal','Completed'),
(7,1007,'2025-03-21','GCash','Pending'),
(8,1008,'2025-04-04','Credit Card','Completed'),
(9,1009,'2025-04-17','PayPal','Cancelled'),
(10,1010,'2025-05-01','GCash','Completed');

-- When Transaction Detail is created, give it:
--   FOREIGN KEY (transaction_id) REFERENCES transactions(transaction_id) ON DELETE CASCADE
-- so deleting a cancelled header also removes its detail rows.
