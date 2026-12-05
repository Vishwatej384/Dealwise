INSERT INTO deals (title, description, price, discount, image_url, category)
SELECT 'Wireless Headphones', 'Sample catalog item', '₹2,499', '30% off', 'images/headphones.jpg', 'Electronics'
WHERE NOT EXISTS (SELECT 1 FROM demo_seed WHERE id=1);
INSERT INTO deals (title, description, price, discount, image_url, category)
SELECT 'Smartwatch Series 6', 'Sample catalog item', '₹8,999', '25% off', 'images/smartwatch.jpg', 'Electronics'
WHERE NOT EXISTS (SELECT 1 FROM demo_seed WHERE id=1);
INSERT INTO deals (title, description, price, discount, image_url, category)
SELECT 'RGB Gaming Keyboard', 'Sample catalog item', '₹1,799', '40% off', 'images/keyboard.jpg', 'Accessories'
WHERE NOT EXISTS (SELECT 1 FROM demo_seed WHERE id=1);
INSERT INTO demo_seed (id) SELECT 1 WHERE NOT EXISTS (SELECT 1 FROM demo_seed WHERE id=1);
