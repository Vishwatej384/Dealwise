CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(100) NOT NULL,
    email VARCHAR(254) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS deals (
    id INT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(160) NOT NULL,
    description VARCHAR(500) NOT NULL,
    price VARCHAR(40) NOT NULL,
    discount VARCHAR(40) NOT NULL,
    image_url VARCHAR(500) NOT NULL,
    category VARCHAR(80) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS demo_seed (
    id INT PRIMARY KEY
);

CREATE TABLE IF NOT EXISTS storefront_orders (
    id VARCHAR(36) PRIMARY KEY,
    user_id INT NOT NULL,
    total_paise BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS storefront_order_items (
    order_id VARCHAR(36) NOT NULL,
    deal_id INT NOT NULL,
    title VARCHAR(160) NOT NULL,
    quantity INT NOT NULL,
    unit_paise BIGINT NOT NULL,
    PRIMARY KEY (order_id, deal_id),
    FOREIGN KEY (order_id) REFERENCES storefront_orders(id)
);
