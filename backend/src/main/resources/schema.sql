CREATE TABLE IF NOT EXISTS menu (
    id INT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    price INT NOT NULL
);
INSERT IGNORE INTO menu (id,name,price) VALUES
    (1,'Margherita Pizza',249), (2,'Veg Burger',129), (3,'Pasta Alfredo',199);
CREATE TABLE IF NOT EXISTS food_orders (
    order_id VARCHAR(45) PRIMARY KEY,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS order_items (
    order_id VARCHAR(45) NOT NULL,
    menu_id INT NOT NULL,
    price INT NOT NULL,
    FOREIGN KEY (order_id) REFERENCES food_orders(order_id),
    FOREIGN KEY (menu_id) REFERENCES menu(id)
);
