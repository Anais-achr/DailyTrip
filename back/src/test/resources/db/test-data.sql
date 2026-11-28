-- Nettoyage des tables (ordre inverse des contraintes)
DELETE FROM restaurant_cuisine;
DELETE FROM restaurant;
DELETE FROM activity;
DELETE FROM place;
DELETE FROM cuisine;
DELETE FROM price_level;
DELETE FROM program;

-- Jeux d'essai pour les niveaux de prix et les cuisines
INSERT INTO price_level (id, label) VALUES
    (1, '€'),
    (2, '€€');

INSERT INTO cuisine (id, name) VALUES
    (1, 'French'),
    (2, 'Italian'),
    (3, 'Fusion');

-- Places associées aux restaurants
INSERT INTO place (id, name, latitude, longitude, address, open_hours) VALUES
    (1, 'Bistrot du Coin', 48.8566, 2.3522, '10 Rue de Rivoli, Paris', '10:00-23:00'),
    (2, 'Trattoria Milano', 45.4642, 9.1900, '12 Via Roma, Milan', '11:00-22:00'),
    (3, 'Lisbon Fresh', 38.7223, -9.1393, '5 Rua Augusta, Lisbon', '09:00-21:00');

-- Restaurants correspondant aux places
INSERT INTO restaurant (id, awards, vegan, gluten, vegetarian, avg_rating, id_price_level, id_place) VALUES
    (1, NULL, FALSE, FALSE, FALSE, 4.00, 1, 1),
    (2, NULL, FALSE, FALSE, FALSE, 5.00, 1, 2),
    (3, NULL, FALSE, FALSE, FALSE, 4.00, 1, 3);

-- Association des cuisines
INSERT INTO restaurant_cuisine (id_restaurant, id_cuisine) VALUES
    (1, 1),
    (2, 2),
    (3, 3);

-- Programme exemple
INSERT INTO program (id, search_zone, distance, jsonProgram, created_at) VALUES
    (1, 'Paris', 10, '[]', CURRENT_TIMESTAMP);


