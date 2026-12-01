-- =====================================================================
--  E-COMMERCE WEB APPLICATION - DATABASE SCHEMA
--  File 1 of 3 : database, tables, constraints, view, triggers
--  DBMS        : MySQL 8.0+  (also works on MariaDB 10.5+)
--  Run order   : 01_schema.sql -> 02_sample_data.sql -> 03_create_app_user.sql
-- =====================================================================

CREATE DATABASE IF NOT EXISTS ecommerce_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE ecommerce_db;

-- drop old objects (child tables first, because of foreign keys)
DROP VIEW  IF EXISTS vw_product_sales;
DROP TABLE IF EXISTS order_status_history;
DROP TABLE IF EXISTS order_items;
DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS cart_items;
DROP TABLE IF EXISTS products;
DROP TABLE IF EXISTS categories;
DROP TABLE IF EXISTS users;

-- ---------------------------------------------------------------------
-- USERS : customers and admins
-- Passwords are stored as PBKDF2 hashes (made in Java), never plain text.
-- ---------------------------------------------------------------------
CREATE TABLE users (
    user_id       INT AUTO_INCREMENT PRIMARY KEY,
    full_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(120) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    phone         VARCHAR(15)  NULL,
    role          ENUM('CUSTOMER', 'ADMIN') NOT NULL DEFAULT 'CUSTOMER',
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_users_email UNIQUE (email)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- CATEGORIES : e.g. Electronics, Books
-- ---------------------------------------------------------------------
CREATE TABLE categories (
    category_id INT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(60)  NOT NULL,
    description VARCHAR(255) NULL,

    CONSTRAINT uq_categories_name UNIQUE (name)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- PRODUCTS : Category (1) ---- (M) Product
-- A product is never hard-deleted once it is in an order;
-- the admin hides it instead (is_active = 0).
-- ---------------------------------------------------------------------
CREATE TABLE products (
    product_id  INT AUTO_INCREMENT PRIMARY KEY,
    category_id INT           NOT NULL,
    name        VARCHAR(150)  NOT NULL,
    description TEXT          NULL,
    price       DECIMAL(10,2) NOT NULL,
    stock       INT           NOT NULL DEFAULT 0,
    image_url   VARCHAR(255)  NULL,
    is_active   TINYINT(1)    NOT NULL DEFAULT 1,
    created_at  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_products_category FOREIGN KEY (category_id)
        REFERENCES categories (category_id),
    CONSTRAINT ck_products_price CHECK (price > 0),
    CONSTRAINT ck_products_stock CHECK (stock >= 0),
    INDEX idx_products_name (name)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- CART_ITEMS : the shopping cart is saved in the database,
-- so it is still there after logout / on another device.
-- User (1) ---- (M) CartItem (M) ---- (1) Product
-- ---------------------------------------------------------------------
CREATE TABLE cart_items (
    cart_item_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id      INT NOT NULL,
    product_id   INT NOT NULL,
    quantity     INT NOT NULL,
    added_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_cart_user FOREIGN KEY (user_id)
        REFERENCES users (user_id) ON DELETE CASCADE,
    CONSTRAINT fk_cart_product FOREIGN KEY (product_id)
        REFERENCES products (product_id) ON DELETE CASCADE,
    CONSTRAINT uq_cart_user_product UNIQUE (user_id, product_id),   -- one row per product
    CONSTRAINT ck_cart_quantity CHECK (quantity BETWEEN 1 AND 10)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- ORDERS : User (1) ---- (M) Order
-- Shipping details are copied into the order, so old orders do not
-- change if the user edits his profile later.
-- ---------------------------------------------------------------------
CREATE TABLE orders (
    order_id         INT AUTO_INCREMENT PRIMARY KEY,
    user_id          INT           NOT NULL,
    status           ENUM('PENDING', 'CONFIRMED', 'SHIPPED', 'DELIVERED', 'CANCELLED')
                                   NOT NULL DEFAULT 'PENDING',
    subtotal         DECIMAL(12,2) NOT NULL,
    shipping_fee     DECIMAL(10,2) NOT NULL DEFAULT 0,
    total_amount     DECIMAL(12,2) NOT NULL,
    payment_method   VARCHAR(30)   NOT NULL DEFAULT 'Cash on Delivery',
    shipping_name    VARCHAR(100)  NOT NULL,
    shipping_phone   VARCHAR(15)   NOT NULL,
    shipping_address VARCHAR(255)  NOT NULL,
    city             VARCHAR(60)   NOT NULL,
    order_date       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES users (user_id),
    CONSTRAINT ck_orders_amounts CHECK (subtotal >= 0 AND shipping_fee >= 0
                                        AND total_amount = subtotal + shipping_fee),
    INDEX idx_orders_status (status)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- ORDER_ITEMS : Order (1) ---- (M) OrderItem
-- product_name and unit_price are copied at checkout time,
-- so a later price change does not change old orders.
-- line_total is a GENERATED column (calculated by MySQL).
-- ---------------------------------------------------------------------
CREATE TABLE order_items (
    order_item_id INT AUTO_INCREMENT PRIMARY KEY,
    order_id      INT           NOT NULL,
    product_id    INT           NOT NULL,
    product_name  VARCHAR(150)  NOT NULL,
    unit_price    DECIMAL(10,2) NOT NULL,
    quantity      INT           NOT NULL,
    line_total    DECIMAL(12,2) AS (unit_price * quantity) STORED,

    CONSTRAINT fk_items_order FOREIGN KEY (order_id)
        REFERENCES orders (order_id) ON DELETE CASCADE,
    CONSTRAINT fk_items_product FOREIGN KEY (product_id)
        REFERENCES products (product_id),
    CONSTRAINT ck_items_quantity CHECK (quantity > 0),
    CONSTRAINT ck_items_price CHECK (unit_price > 0)
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- ORDER_STATUS_HISTORY : used for ORDER TRACKING
-- Every status change gets one row (filled by the triggers below).
-- ---------------------------------------------------------------------
CREATE TABLE order_status_history (
    history_id INT AUTO_INCREMENT PRIMARY KEY,
    order_id   INT          NOT NULL,
    status     VARCHAR(20)  NOT NULL,
    note       VARCHAR(200) NULL,
    changed_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_history_order FOREIGN KEY (order_id)
        REFERENCES orders (order_id) ON DELETE CASCADE
) ENGINE = InnoDB;

-- =====================================================================
-- TRIGGERS : write the tracking history automatically
-- =====================================================================
DELIMITER $$

-- a new order always starts with "PENDING"
CREATE TRIGGER trg_orders_after_insert
AFTER INSERT ON orders
FOR EACH ROW
BEGIN
    INSERT INTO order_status_history (order_id, status, note)
    VALUES (NEW.order_id, NEW.status, 'Order placed');
END$$

-- every time the status changes, save the new status
CREATE TRIGGER trg_orders_after_update
AFTER UPDATE ON orders
FOR EACH ROW
BEGIN
    IF NEW.status <> OLD.status THEN
        INSERT INTO order_status_history (order_id, status, note)
        VALUES (NEW.order_id, NEW.status, @status_note);   -- note set by the app (optional)
    END IF;
END$$

DELIMITER ;

-- =====================================================================
-- VIEW : best-selling products (cancelled orders are not counted)
-- Used on the admin dashboard.
-- =====================================================================
CREATE VIEW vw_product_sales AS
SELECT
    p.product_id,
    p.name,
    COALESCE(SUM(CASE WHEN o.status <> 'CANCELLED' THEN oi.quantity   ELSE 0 END), 0) AS units_sold,
    COALESCE(SUM(CASE WHEN o.status <> 'CANCELLED' THEN oi.line_total ELSE 0 END), 0) AS revenue
FROM products p
LEFT JOIN order_items oi ON oi.product_id = p.product_id
LEFT JOIN orders o       ON o.order_id = oi.order_id
GROUP BY p.product_id, p.name;
