CREATE DATABASE IF NOT EXISTS hotel_booking CHARACTER SET utf8mb4;
USE hotel_booking;
CREATE TABLE IF NOT EXISTS hotels (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(255) NOT NULL,
  location VARCHAR(255) NOT NULL,
  description VARCHAR(2000),
  star_rating INT NOT NULL,
  image_url VARCHAR(500),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS hotel_amenities (
  hotel_id BIGINT NOT NULL,
  amenity VARCHAR(255) NOT NULL,
  FOREIGN KEY (hotel_id) REFERENCES hotels (id) ON DELETE CASCADE
);
CREATE TABLE IF NOT EXISTS room_categories (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  hotel_id BIGINT NOT NULL,
  name VARCHAR(255) NOT NULL,
  description VARCHAR(1000),
  price_per_night DECIMAL(10,2) NOT NULL,
  total_rooms INT NOT NULL,
  max_guests INT NOT NULL DEFAULT 2,
  version BIGINT,
  FOREIGN KEY (hotel_id) REFERENCES hotels (id) ON DELETE CASCADE
);
CREATE TABLE IF NOT EXISTS bookings (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  reference VARCHAR(20) NOT NULL UNIQUE,
  room_category_id BIGINT NOT NULL,
  guest_name VARCHAR(100) NOT NULL,
  guest_email VARCHAR(255) NOT NULL,
  check_in DATE NOT NULL,
  check_out DATE NOT NULL,
  nights INT NOT NULL,
  total_amount DECIMAL(10,2) NOT NULL,
  status VARCHAR(20) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (room_category_id) REFERENCES room_categories (id),
  INDEX idx_booking_category_dates (room_category_id, status, check_in, check_out),
  INDEX idx_booking_reference (reference)
);
