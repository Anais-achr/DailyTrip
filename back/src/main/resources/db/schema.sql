-- =========================================================
-- Script de création des tables pour DailyTrip
-- =========================================================
-- =====================
-- Table price_level
-- =====================
CREATE TABLE IF NOT EXISTS price_level (
 id INTEGER AUTO_INCREMENT PRIMARY KEY,
 label VARCHAR(50)
);
-- =====================
-- Table cuisine
-- =====================
CREATE TABLE IF NOT EXISTS cuisine (
 id INTEGER AUTO_INCREMENT PRIMARY KEY,
name VARCHAR(50) NOT NULL
);
-- =====================
-- Table type_ref
-- (anciennement "type", renommée pour éviter les conflits SQL)
-- =====================
CREATE TABLE IF NOT EXISTS type_ref (
 id INTEGER AUTO_INCREMENT PRIMARY KEY,
name VARCHAR(100) NOT NULL UNIQUE
);
-- =====================
-- Table Place
-- =====================
CREATE TABLE IF NOT EXISTS place (
 id INTEGER AUTO_INCREMENT PRIMARY KEY,
 name VARCHAR(255) NOT NULL,
 latitude NUMERIC(10,8) NOT NULL,
 longitude NUMERIC(11,8) NOT NULL,
address VARCHAR(512),
 open_hours VARCHAR(1000)
);
-- =====================
-- Table Restaurant
-- =====================
CREATE TABLE IF NOT EXISTS restaurant (
 id INTEGER AUTO_INCREMENT PRIMARY KEY,
 awards VARCHAR(500),
 vegan BOOLEAN,
 gluten BOOLEAN,
 vegetarian BOOLEAN,
 avg_rating NUMERIC(3,2),
 id_price_level INTEGER,
 id_place INTEGER NOT NULL UNIQUE,
FOREIGN KEY (id_price_level) REFERENCES price_level(id),
FOREIGN KEY (id_place) REFERENCES place(id)
);
-- =====================
-- Table Activity
-- =====================
CREATE TABLE IF NOT EXISTS activity (
 id INTEGER AUTO_INCREMENT PRIMARY KEY,
 phone VARCHAR(100),
description VARCHAR(4000),
 website VARCHAR(512),
 id_place INTEGER NOT NULL UNIQUE,
FOREIGN KEY (id_place) REFERENCES place(id)
);
-- =====================
-- Table restaurant_cuisine
-- =====================
CREATE TABLE IF NOT EXISTS restaurant_cuisine (
 id_restaurant INTEGER,
 id_cuisine INTEGER,
PRIMARY KEY (id_restaurant, id_cuisine),
FOREIGN KEY (id_restaurant) REFERENCES restaurant(id),
FOREIGN KEY (id_cuisine) REFERENCES cuisine(id)
);
-- =====================
-- Table activity_type
-- =====================
CREATE TABLE IF NOT EXISTS activity_type (
 id_activity INTEGER,
 id_type INTEGER,
PRIMARY KEY (id_activity, id_type),
FOREIGN KEY (id_activity) REFERENCES activity(id),
FOREIGN KEY (id_type) REFERENCES type_ref(id)
);

-- =====================
-- Table program
-- =====================
CREATE TABLE IF NOT EXISTS program (
 id INTEGER AUTO_INCREMENT PRIMARY KEY,
 search_zone VARCHAR(255),
 distance INTEGER,
 jsonProgram TEXT,
 created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);



-- ===================== 
-- Index pour les performances 
-- ===================== 

CREATE INDEX idx_place_location ON place(latitude, longitude);
CREATE INDEX idx_place_name ON place(name);
CREATE INDEX idx_activity_type ON activity_type(id_type);
CREATE INDEX idx_restaurant_cuisine ON restaurant_cuisine(id_cuisine);
CREATE INDEX idx_restaurant_price ON restaurant(id_price_level);
CREATE INDEX idx_restaurant_rating ON restaurant(avg_rating);
