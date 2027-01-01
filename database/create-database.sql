-- Creates the database of the OSGi version and its own user. Run it once as root.
-- The user has no rights on any other database, such as the one of the Spring Boot version.
-- The backslashes matter: in a GRANT, "_" stands for any character.
CREATE DATABASE IF NOT EXISTS hotel_booking_osgi CHARACTER SET utf8mb4;
CREATE USER IF NOT EXISTS 'hotel_osgi'@'%' IDENTIFIED BY 'hotel_osgi_dev';
GRANT ALL PRIVILEGES ON `hotel\_booking\_osgi`.* TO 'hotel_osgi'@'%';
