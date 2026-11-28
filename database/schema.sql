CREATE TABLE IF NOT EXISTS routes (
 route_id INTEGER PRIMARY KEY, origin TEXT NOT NULL COLLATE NOCASE,
 destination TEXT NOT NULL COLLATE NOCASE,
 CHECK(length(trim(origin)) > 0 AND length(trim(destination)) > 0),
 CHECK(lower(trim(origin)) <> lower(trim(destination))), UNIQUE(origin, destination)
);
CREATE TABLE IF NOT EXISTS aircraft (
 aircraft_id INTEGER PRIMARY KEY, registration TEXT NOT NULL UNIQUE,
 model TEXT NOT NULL, capacity INTEGER NOT NULL CHECK(capacity > 0),
 CHECK(length(trim(registration)) > 0 AND length(trim(model)) > 0)
);
CREATE TABLE IF NOT EXISTS flights (
 flight_id INTEGER PRIMARY KEY, flight_number TEXT NOT NULL,
 route_id INTEGER NOT NULL REFERENCES routes(route_id) ON DELETE RESTRICT,
 aircraft_id INTEGER NOT NULL REFERENCES aircraft(aircraft_id) ON DELETE RESTRICT,
 airline TEXT NOT NULL, departure_time TEXT NOT NULL, arrival_time TEXT NOT NULL,
 price REAL NOT NULL CHECK(price >= 0), available_seats INTEGER NOT NULL CHECK(available_seats >= 0),
 status TEXT NOT NULL DEFAULT 'SCHEDULED' CHECK(status IN ('SCHEDULED','CANCELLED','DEPARTED','ARRIVED')),
 CHECK(arrival_time > departure_time), UNIQUE(flight_number, departure_time)
);
CREATE TABLE IF NOT EXISTS users (
 user_id INTEGER PRIMARY KEY AUTOINCREMENT,
 first_name TEXT NOT NULL, last_name TEXT NOT NULL, email TEXT NOT NULL UNIQUE,
 phone TEXT NOT NULL DEFAULT '', username TEXT NOT NULL UNIQUE, password_hash TEXT NOT NULL,
 address TEXT NOT NULL DEFAULT '', role TEXT NOT NULL CHECK(role IN ('CUSTOMER','AGENT','ADMIN')),
 promotion_subscribed INTEGER NOT NULL DEFAULT 0 CHECK(promotion_subscribed IN (0,1)),
 CHECK(role='CUSTOMER' OR promotion_subscribed=0)
);
CREATE TABLE IF NOT EXISTS reservations (
 reservation_id INTEGER PRIMARY KEY,
 customer_id INTEGER NOT NULL REFERENCES users(user_id) ON DELETE RESTRICT,
 flight_id INTEGER NOT NULL REFERENCES flights(flight_id) ON DELETE RESTRICT,
 status TEXT NOT NULL CHECK(status IN ('PENDING','CONFIRMED','CANCELLED')),
 created_at TEXT NOT NULL, confirmation_code TEXT UNIQUE
);
CREATE TABLE IF NOT EXISTS payments (
 payment_id INTEGER PRIMARY KEY,
 reservation_id INTEGER NOT NULL REFERENCES reservations(reservation_id) ON DELETE RESTRICT,
 amount REAL NOT NULL CHECK(amount >= 0),
 status TEXT NOT NULL CHECK(status IN ('PENDING','SUCCEEDED','FAILED','REFUNDED')),
 method TEXT NOT NULL, recorded_at TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS flight_search ON flights(route_id, departure_time, airline);
CREATE TRIGGER IF NOT EXISTS flights_capacity_insert BEFORE INSERT ON flights
WHEN NEW.available_seats > (SELECT capacity FROM aircraft WHERE aircraft_id=NEW.aircraft_id)
BEGIN SELECT RAISE(ABORT, 'Seats exceed aircraft capacity'); END;
CREATE TRIGGER IF NOT EXISTS flights_capacity_update BEFORE UPDATE ON flights
WHEN NEW.available_seats > (SELECT capacity FROM aircraft WHERE aircraft_id=NEW.aircraft_id)
BEGIN SELECT RAISE(ABORT, 'Seats exceed aircraft capacity'); END;
CREATE TRIGGER IF NOT EXISTS aircraft_capacity_update BEFORE UPDATE OF capacity ON aircraft
WHEN EXISTS(SELECT 1 FROM flights WHERE aircraft_id=NEW.aircraft_id AND available_seats > NEW.capacity)
BEGIN SELECT RAISE(ABORT, 'Capacity is below a linked flight seat count'); END;
CREATE TABLE IF NOT EXISTS promotions (
 promotion_id INTEGER PRIMARY KEY AUTOINCREMENT,
 month TEXT NOT NULL UNIQUE, title TEXT NOT NULL, message TEXT NOT NULL
);
CREATE TABLE IF NOT EXISTS promotion_deliveries (
 user_id INTEGER NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
 promotion_id INTEGER NOT NULL REFERENCES promotions(promotion_id) ON DELETE CASCADE,
 delivered_at TEXT NOT NULL, is_read INTEGER NOT NULL DEFAULT 0 CHECK(is_read IN(0,1)),
 PRIMARY KEY(user_id,promotion_id)
);
CREATE TRIGGER IF NOT EXISTS reservation_customer_insert BEFORE INSERT ON reservations
WHEN NOT EXISTS(SELECT 1 FROM users WHERE user_id=NEW.customer_id AND role='CUSTOMER')
BEGIN SELECT RAISE(ABORT, 'Reservation requires a CUSTOMER user'); END;
CREATE TRIGGER IF NOT EXISTS reservation_customer_update BEFORE UPDATE OF customer_id ON reservations
WHEN NOT EXISTS(SELECT 1 FROM users WHERE user_id=NEW.customer_id AND role='CUSTOMER')
BEGIN SELECT RAISE(ABORT, 'Reservation requires a CUSTOMER user'); END;
CREATE TRIGGER IF NOT EXISTS promotion_customer_insert BEFORE INSERT ON promotion_deliveries
WHEN NOT EXISTS(SELECT 1 FROM users WHERE user_id=NEW.user_id AND role='CUSTOMER' AND promotion_subscribed=1)
BEGIN SELECT RAISE(ABORT, 'Promotion recipient must be a subscribed CUSTOMER'); END;
