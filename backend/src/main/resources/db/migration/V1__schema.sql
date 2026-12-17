CREATE TABLE users (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, email VARCHAR(254) NOT NULL UNIQUE,
 name VARCHAR(120) NOT NULL, password_hash VARCHAR(100) NOT NULL,
 role VARCHAR(20) NOT NULL
);
CREATE TABLE venues (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(150) NOT NULL, type VARCHAR(24) NOT NULL,
 address VARCHAR(255) NOT NULL, description VARCHAR(4000) NOT NULL,
 capacity INT NOT NULL CHECK (capacity > 0), status VARCHAR(20) NOT NULL,
 image_url VARCHAR(500) NOT NULL, equipment VARCHAR(500) NOT NULL,
 hire_price DECIMAL(12,2) NOT NULL CHECK (hire_price >= 0)
);
CREATE TABLE seats (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, venue_id BIGINT NOT NULL,
 row_label VARCHAR(12) NOT NULL, seat_number INT NOT NULL CHECK (seat_number > 0),
 category VARCHAR(16) NOT NULL, price_override DECIMAL(12,2) NULL CHECK (price_override >= 0),
 UNIQUE (venue_id,row_label,seat_number),
 FOREIGN KEY (venue_id) REFERENCES venues(id)
);
CREATE TABLE events (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, organizer_id BIGINT NOT NULL,
 title VARCHAR(180) NOT NULL, description VARCHAR(4000) NOT NULL, category VARCHAR(24) NOT NULL,
 duration INT NOT NULL CHECK (duration > 0), poster_url VARCHAR(500) NOT NULL, status VARCHAR(16) NOT NULL,
 FOREIGN KEY (organizer_id) REFERENCES users(id), INDEX (status,category)
);
CREATE TABLE sessions (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, event_id BIGINT NOT NULL, venue_id BIGINT NOT NULL,
 starts_at DATETIME(6) NOT NULL, ends_at DATETIME(6) NOT NULL, status VARCHAR(16) NOT NULL,
 standard DECIMAL(12,2) NOT NULL CHECK (standard >= 0), premium DECIMAL(12,2) NOT NULL CHECK (premium >= 0),
 vip DECIMAL(12,2) NOT NULL CHECK (vip >= 0), CHECK (ends_at > starts_at),
 FOREIGN KEY (event_id) REFERENCES events(id), FOREIGN KEY (venue_id) REFERENCES venues(id),
 INDEX (venue_id,status,starts_at,ends_at)
);
CREATE TABLE reservations (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, customer_id BIGINT NOT NULL, session_id BIGINT NOT NULL,
 status VARCHAR(16) NOT NULL, total DECIMAL(12,2) NOT NULL, created_at DATETIME(6) NOT NULL,
 FOREIGN KEY (customer_id) REFERENCES users(id), FOREIGN KEY (session_id) REFERENCES sessions(id),
 INDEX (customer_id,created_at), UNIQUE (id,session_id)
);
CREATE TABLE reservation_seats (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, reservation_id BIGINT NOT NULL, session_id BIGINT NOT NULL, seat_id BIGINT NOT NULL,
 price DECIMAL(12,2) NOT NULL, released_at DATETIME(6),
 active_seat_id BIGINT GENERATED ALWAYS AS (IF(released_at IS NULL, seat_id, NULL)) STORED,
 UNIQUE (session_id,active_seat_id), UNIQUE (reservation_id,seat_id),
 FOREIGN KEY (reservation_id,session_id) REFERENCES reservations(id,session_id), FOREIGN KEY (seat_id) REFERENCES seats(id)
);
CREATE TABLE tickets (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, reservation_seat_id BIGINT NOT NULL UNIQUE,
 code VARCHAR(36) NOT NULL UNIQUE, status VARCHAR(16) NOT NULL,
 FOREIGN KEY (reservation_seat_id) REFERENCES reservation_seats(id)
);
CREATE TABLE notifications (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NOT NULL,
 message VARCHAR(400) NOT NULL, created_at DATETIME(6) NOT NULL, read_at DATETIME(6),
 FOREIGN KEY (user_id) REFERENCES users(id), INDEX (user_id,created_at)
);
