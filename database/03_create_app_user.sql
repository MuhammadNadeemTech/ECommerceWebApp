-- =====================================================================
--  E-COMMERCE WEB APPLICATION
--  File 3 of 3 : database user for the Java application
--
--  Why? The app should NOT connect as "root".
--  This user can only read and change data (principle of least privilege).
--  If you change the password, also change it in
--  src/main/resources/db.properties
-- =====================================================================

CREATE USER IF NOT EXISTS 'shop_app'@'localhost' IDENTIFIED BY 'Shop@12345';

GRANT SELECT, INSERT, UPDATE, DELETE ON ecommerce_db.* TO 'shop_app'@'localhost';

FLUSH PRIVILEGES;
