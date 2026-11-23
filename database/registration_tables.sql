-- Module 3: Registration & Attendance (Khushi)
-- Tables used by RegistrationDAO. Add these to the common schema.sql.

USE event_management;

-- One row per participant per event
CREATE TABLE IF NOT EXISTS Registrations (
    registration_id   INT AUTO_INCREMENT PRIMARY KEY,
    user_id           INT NOT NULL,
    event_id          INT NOT NULL,
    registration_date DATE NOT NULL,
    status            VARCHAR(20) NOT NULL DEFAULT 'REGISTERED'  -- REGISTERED or CANCELLED
);

-- One attendance record per registration
CREATE TABLE IF NOT EXISTS Attendance (
    attendance_id   INT AUTO_INCREMENT PRIMARY KEY,
    registration_id INT NOT NULL UNIQUE,
    status          VARCHAR(10) NOT NULL                          -- PRESENT or ABSENT
);
