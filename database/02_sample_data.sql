-- =====================================================================
--  E-COMMERCE WEB APPLICATION
--  File 2 of 3 : sample data for testing
--  All names, emails and phone numbers are fake.
-- =====================================================================

USE ecommerce_db;

-- ---------------------------------------------------------------------
-- USERS  (password hashes are PBKDF2, made by PasswordUtil.java)
--   admin@shop.com  / admin123     -> ADMIN
--   ali@example.com / customer123  -> CUSTOMER
--   sara@example.com/ customer123  -> CUSTOMER
-- ---------------------------------------------------------------------
INSERT INTO users (full_name, email, password_hash, phone, role) VALUES
('Admin', 'admin@shop.com',
 'pbkdf2$65536$20/oSjwRs6g17QrMfAySbg==$uV9UI+kzPH7fjV46zhoahuLX0TSGOXyrPcZqBA+x7nk=', '0300-1111111', 'ADMIN'),
('Ali Hassan', 'ali@example.com',
 'pbkdf2$65536$IjQJd+exFmIAple9S17snA==$hWcoHMDNgcLzkv0wxABTwkNuZxNKRnFZzIFXDWyxPpg=', '0301-2222222', 'CUSTOMER'),
('Sara Ahmed', 'sara@example.com',
 'pbkdf2$65536$IjQJd+exFmIAple9S17snA==$hWcoHMDNgcLzkv0wxABTwkNuZxNKRnFZzIFXDWyxPpg=', '0302-3333333', 'CUSTOMER');

-- ---------------------------------------------------------------------
-- CATEGORIES
-- ---------------------------------------------------------------------
INSERT INTO categories (name, description) VALUES
('Electronics',    'Phones accessories, audio and smart gadgets'),
('Fashion',        'Clothes, shoes and bags'),
('Home & Kitchen', 'Useful things for your home'),
('Books',          'Programming and self-improvement books'),
('Sports',         'Fitness and outdoor items');

-- ---------------------------------------------------------------------
-- PRODUCTS (category looked up by name, so IDs never matter)
-- ---------------------------------------------------------------------
INSERT INTO products (category_id, name, description, price, stock, image_url)
SELECT c.category_id, v.name, v.description, v.price, v.stock, v.image_url
FROM (
    SELECT 'Electronics' AS cat, 'Wireless Bluetooth Earbuds' AS name,
           'Bluetooth 5.3 earbuds with charging case, 24 hours battery and clear calls.' AS description,
           4499.00 AS price, 40 AS stock, 'images/products/p1.svg' AS image_url
    UNION ALL SELECT 'Electronics', 'Smart Fitness Watch',
           'Heart rate, steps and sleep tracking. Water resistant, 7 days battery.', 7999.00, 25, 'images/products/p2.svg'
    UNION ALL SELECT 'Electronics', 'Power Bank 20000mAh',
           'Fast charging power bank with two USB ports and a USB-C port.', 3999.00, 60, 'images/products/p3.svg'
    UNION ALL SELECT 'Electronics', 'Mechanical Keyboard',
           'RGB backlit mechanical keyboard with blue switches. Great for coding and gaming.', 6499.00, 4, 'images/products/p4.svg'
    UNION ALL SELECT 'Fashion', 'Classic Cotton T-Shirt',
           '100% cotton, soft and breathable. Available in all sizes.', 1299.00, 120, 'images/products/p5.svg'
    UNION ALL SELECT 'Fashion', 'Running Shoes',
           'Light running shoes with soft sole for daily walks and running.', 5999.00, 30, 'images/products/p6.svg'
    UNION ALL SELECT 'Fashion', 'Leather Wallet',
           'Slim wallet made of real leather with 6 card slots.', 1899.00, 75, 'images/products/p7.svg'
    UNION ALL SELECT 'Home & Kitchen', 'Non-Stick Frying Pan',
           '28 cm non-stick frying pan, works on gas and electric stoves.', 2799.00, 35, 'images/products/p8.svg'
    UNION ALL SELECT 'Home & Kitchen', 'Electric Kettle 1.8L',
           'Boils water in 3 minutes. Auto shut-off for safety.', 3299.00, 3, 'images/products/p9.svg'
    UNION ALL SELECT 'Home & Kitchen', 'LED Desk Lamp',
           'Eye-care desk lamp with 3 light colors and USB charging.', 2499.00, 50, 'images/products/p10.svg'
    UNION ALL SELECT 'Books', 'Java Programming for Beginners',
           'Learn Java step by step with examples and practice questions.', 1599.00, 45, 'images/products/p11.svg'
    UNION ALL SELECT 'Books', 'Data Structures Made Easy',
           'Arrays, linked lists, trees and graphs explained in simple words.', 1799.00, 40, 'images/products/p12.svg'
    UNION ALL SELECT 'Books', 'Clean Coding Habits',
           'Write code that is easy to read and easy to change.', 1499.00, 0, 'images/products/p13.svg'
    UNION ALL SELECT 'Sports', 'Yoga Mat 6mm',
           'Non-slip yoga mat with carry strap.', 1999.00, 55, 'images/products/p14.svg'
    UNION ALL SELECT 'Sports', 'Adjustable Dumbbells (Pair)',
           'Pair of adjustable dumbbells from 2 kg to 10 kg each.', 8999.00, 12, 'images/products/p15.svg'
    UNION ALL SELECT 'Sports', 'Cricket Bat (Hard Ball)',
           'Full size hard ball cricket bat made of English willow.', 9499.00, 8, 'images/products/p16.svg'
) AS v
INNER JOIN categories c ON c.name = v.cat;

-- ---------------------------------------------------------------------
-- SAMPLE ORDERS (so "My Orders" and the dashboard are not empty)
-- The insert trigger adds "PENDING" to the history automatically.
-- ---------------------------------------------------------------------
INSERT INTO orders (user_id, subtotal, shipping_fee, total_amount,
                    shipping_name, shipping_phone, shipping_address, city)
SELECT u.user_id, 12498.00, 0.00, 12498.00, 'Ali Hassan', '0301-2222222', 'House 12, Street 5, Model Town', 'Lahore'
FROM users u WHERE u.email = 'ali@example.com';
SET @order1 = LAST_INSERT_ID();

INSERT INTO order_items (order_id, product_id, product_name, unit_price, quantity)
SELECT @order1, product_id, name, price, 1 FROM products WHERE name = 'Smart Fitness Watch'
UNION ALL
SELECT @order1, product_id, name, price, 1 FROM products WHERE name = 'Wireless Bluetooth Earbuds';

INSERT INTO orders (user_id, subtotal, shipping_fee, total_amount,
                    shipping_name, shipping_phone, shipping_address, city)
SELECT u.user_id, 3398.00, 250.00, 3648.00, 'Ali Hassan', '0301-2222222', 'House 12, Street 5, Model Town', 'Lahore'
FROM users u WHERE u.email = 'ali@example.com';
SET @order2 = LAST_INSERT_ID();

INSERT INTO order_items (order_id, product_id, product_name, unit_price, quantity)
SELECT @order2, product_id, name, price, 1 FROM products WHERE name = 'Java Programming for Beginners'
UNION ALL
SELECT @order2, product_id, name, price, 1 FROM products WHERE name = 'Data Structures Made Easy';

INSERT INTO orders (user_id, subtotal, shipping_fee, total_amount,
                    shipping_name, shipping_phone, shipping_address, city)
SELECT u.user_id, 5999.00, 0.00, 5999.00, 'Sara Ahmed', '0302-3333333', 'Flat 4B, Gulberg Heights', 'Karachi'
FROM users u WHERE u.email = 'sara@example.com';
SET @order3 = LAST_INSERT_ID();

INSERT INTO order_items (order_id, product_id, product_name, unit_price, quantity)
SELECT @order3, product_id, name, price, 1 FROM products WHERE name = 'Running Shoes';

-- move the orders forward; the update trigger saves each step in the history
SET @status_note = 'Order confirmed by store';
UPDATE orders SET status = 'CONFIRMED' WHERE order_id IN (@order1, @order2);
SET @status_note = 'Handed over to courier';
UPDATE orders SET status = 'SHIPPED'   WHERE order_id IN (@order1, @order2);
SET @status_note = 'Delivered to customer';
UPDATE orders SET status = 'DELIVERED' WHERE order_id = @order1;
SET @status_note = NULL;

-- give the history realistic dates for the demo
UPDATE orders SET order_date = NOW() - INTERVAL 12 DAY WHERE order_id = @order1;
UPDATE orders SET order_date = NOW() - INTERVAL 3 DAY  WHERE order_id = @order2;
UPDATE order_status_history h
JOIN orders o ON o.order_id = h.order_id
SET h.changed_at = CASE h.status
        WHEN 'PENDING'   THEN o.order_date
        WHEN 'CONFIRMED' THEN o.order_date + INTERVAL 5 HOUR
        WHEN 'SHIPPED'   THEN o.order_date + INTERVAL 1 DAY
        WHEN 'DELIVERED' THEN o.order_date + INTERVAL 4 DAY
        ELSE h.changed_at
    END
WHERE o.order_id IN (@order1, @order2);
