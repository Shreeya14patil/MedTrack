-- Create Database
CREATE DATABASE IF NOT EXISTS medtrack;
USE medtrack;

-- Drop tables if they exist (ordered by dependency)
DROP TABLE IF EXISTS reports;
DROP TABLE IF EXISTS prescriptions;
DROP TABLE IF EXISTS hospital_status;
DROP TABLE IF EXISTS users;

-- 1. Users Table (Handles both Admins and Patients)
CREATE TABLE users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL, -- 'ADMIN' or 'PATIENT'
    name VARCHAR(100) NOT NULL,
    age INT,
    phone VARCHAR(15),
    village VARCHAR(100),
    disease VARCHAR(100),
    last_visit_date DATE
);

-- 2. Hospital Status Table
CREATE TABLE hospital_status (
    id INT AUTO_INCREMENT PRIMARY KEY,
    status VARCHAR(20) NOT NULL, -- 'OPEN' or 'CLOSED'
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- 3. Prescriptions Table
CREATE TABLE prescriptions (
    id INT AUTO_INCREMENT PRIMARY KEY,
    patient_id INT NOT NULL,
    medicine_name VARCHAR(100) NOT NULL,
    start_date DATE NOT NULL,
    duration_days INT NOT NULL,
    dosage VARCHAR(50),
    instructions VARCHAR(255),
    file_path VARCHAR(255),
    FOREIGN KEY (patient_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 4. Reports Table
CREATE TABLE reports (
    id INT AUTO_INCREMENT PRIMARY KEY,
    patient_id INT NOT NULL,
    title VARCHAR(100) NOT NULL,
    file_path VARCHAR(255) NOT NULL,
    upload_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (patient_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Seed Initial Data
-- Admin User
INSERT INTO users (username, password, role, name) 
VALUES ('admin', 'admin123', 'ADMIN', 'System Administrator');

-- Patient Users
INSERT INTO users (username, password, role, name, age, phone, village, disease, last_visit_date) 
VALUES 
('patient1', 'patient123', 'PATIENT', 'Rahul Kumar', 28, '9876543210', 'Rampur', 'Malaria', '2026-07-20'),
('patient2', 'patient123', 'PATIENT', 'Sunita Devi', 42, '9123456789', 'Sultanpur', 'Diabetes', '2026-07-18'),
('patient3', 'patient123', 'PATIENT', 'Amit Singh', 35, '8877665544', 'Rampur', 'Hypertension', '2026-07-15');

-- Hospital Status Default
INSERT INTO hospital_status (status) VALUES ('OPEN');

-- Initial Mock Prescriptions
INSERT INTO prescriptions (patient_id, medicine_name, start_date, duration_days, dosage, instructions, file_path)
VALUES 
(2, 'Paracetamol 500mg', '2026-07-20', 7, '1-0-1', 'After meals', NULL),
(2, 'Artesunate', '2026-07-20', 3, '1-1-1', 'Before meals', NULL),
(3, 'Metformin 500mg', '2026-07-18', 30, '0-1-0', 'With lunch', NULL);

-- Initial Mock Reports
INSERT INTO reports (patient_id, title, file_path, upload_date)
VALUES 
(2, 'Blood Test Report', 'mock_blood_test.pdf', '2026-07-20 10:30:00');
