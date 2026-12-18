-- Idempotent schema for the Online Food Ordering System.
-- Executed automatically on startup (spring.sql.init.mode=always).

CREATE TABLE IF NOT EXISTS menu (
  id INT PRIMARY KEY,
  name VARCHAR(120) NOT NULL,
  price DECIMAL(10, 2) NOT NULL
);

CREATE TABLE IF NOT EXISTS orders (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_id VARCHAR(64) NOT NULL,
  items TEXT,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT IGNORE INTO menu (id, name, price) VALUES (1, 'Margherita Pizza', 249.00);
INSERT IGNORE INTO menu (id, name, price) VALUES (2, 'Veg Burger', 129.00);
INSERT IGNORE INTO menu (id, name, price) VALUES (3, 'Pasta Alfredo', 199.00);
