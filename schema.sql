-- =============================================================================
-- Event Management System (EMS) - Unified Database Schema
-- Database: event_management
-- Supported Modules:
--   1. User Management (Harshika)
--   2. Event Management (Member 2)
--   3. Registration & Attendance (Khushi)
-- Target Server: MySQL 8.0+
-- =============================================================================

CREATE DATABASE IF NOT EXISTS event_management;
USE event_management;

-- -----------------------------------------------------------------------------
-- 1. Table: users (Module 1)
-- Stores user accounts, authentication credentials, and user roles.
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    user_id     INT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    email       VARCHAR(100) NOT NULL UNIQUE,
    password    VARCHAR(255) NOT NULL,
    role        VARCHAR(20)  NOT NULL,
    CONSTRAINT chk_user_role CHECK (role IN ('ADMIN', 'ORGANISER', 'PARTICIPANT'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- -----------------------------------------------------------------------------
-- 2. Table: Categories (Module 2)
-- Lookup table for categorizing events.
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS Categories (
    category_id   INT AUTO_INCREMENT PRIMARY KEY,
    category_name VARCHAR(100) NOT NULL UNIQUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- -----------------------------------------------------------------------------
-- 3. Table: Events (Module 2)
-- Stores college events, workshops, fests, capacity, and scheduling.
-- organizer_id references users(user_id)
-- category_id references Categories(category_id)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS Events (
    event_id      INT AUTO_INCREMENT PRIMARY KEY,
    organizer_id  INT NOT NULL,
    category_id   INT NOT NULL,
    event_name    VARCHAR(150) NOT NULL,
    description   TEXT NOT NULL,
    event_date    DATE NOT NULL,
    venue         VARCHAR(150) NOT NULL,
    capacity      INT NOT NULL,
    status        VARCHAR(20) NOT NULL DEFAULT 'UPCOMING',
    CONSTRAINT chk_event_capacity CHECK (capacity > 0),
    CONSTRAINT chk_event_status CHECK (status IN ('UPCOMING', 'ONGOING', 'COMPLETED', 'CANCELLED')),
    CONSTRAINT fk_events_organizer 
        FOREIGN KEY (organizer_id) REFERENCES users (user_id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_events_category 
        FOREIGN KEY (category_id) REFERENCES Categories (category_id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- -----------------------------------------------------------------------------
-- 4. Table: Registrations (Module 3)
-- Stores event registrations for participants.
-- user_id references users(user_id)
-- event_id references Events(event_id)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS Registrations (
    registration_id   INT AUTO_INCREMENT PRIMARY KEY,
    user_id           INT NOT NULL,
    event_id          INT NOT NULL,
    registration_date DATE NOT NULL,
    status            VARCHAR(20) NOT NULL DEFAULT 'REGISTERED',
    CONSTRAINT chk_registration_status CHECK (status IN ('REGISTERED', 'CANCELLED')),
    CONSTRAINT uk_user_event UNIQUE (user_id, event_id),
    CONSTRAINT fk_registrations_user 
        FOREIGN KEY (user_id) REFERENCES users (user_id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_registrations_event 
        FOREIGN KEY (event_id) REFERENCES Events (event_id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- -----------------------------------------------------------------------------
-- 5. Table: Attendance (Module 3)
-- Tracks attendance per registration record.
-- registration_id references Registrations(registration_id)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS Attendance (
    attendance_id   INT AUTO_INCREMENT PRIMARY KEY,
    registration_id INT NOT NULL UNIQUE,
    status          VARCHAR(10) NOT NULL,
    CONSTRAINT chk_attendance_status CHECK (status IN ('PRESENT', 'ABSENT')),
    CONSTRAINT fk_attendance_registration 
        FOREIGN KEY (registration_id) REFERENCES Registrations (registration_id)
        ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- -----------------------------------------------------------------------------
-- Default Event Categories (Seed Data)
-- -----------------------------------------------------------------------------
INSERT IGNORE INTO Categories (category_id, category_name) VALUES
    (1, 'Technical Workshop'),
    (2, 'Cultural Fest'),
    (3, 'Coding Hackathon'),
    (4, 'Guest Lecture'),
    (5, 'Sports & Esports'),
    (6, 'Seminar & Conference');
