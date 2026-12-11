-- Reference only: the app creates all of this automatically on first run.
CREATE DATABASE IF NOT EXISTS hospital_pro CHARACTER SET utf8mb4;
USE hospital_pro;

CREATE TABLE IF NOT EXISTS users (
  id INT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(50) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,            -- PBKDF2-HMAC-SHA256, never plain text
  full_name VARCHAR(100) NOT NULL,
  role VARCHAR(20) NOT NULL DEFAULT 'STAFF',      -- ADMIN | STAFF
  failed_attempts INT NOT NULL DEFAULT 0,
  locked_until TIMESTAMP NULL DEFAULT NULL,
  must_change INT NOT NULL DEFAULT 0,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP);

CREATE TABLE IF NOT EXISTS patients (
  id INT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(100) NOT NULL, age INT NOT NULL,
  gender VARCHAR(10) NOT NULL, phone VARCHAR(20), blood_group VARCHAR(5),
  disease VARCHAR(150), address VARCHAR(255),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, INDEX idx_patient_name (name));

CREATE TABLE IF NOT EXISTS doctors (
  id INT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(100) NOT NULL, specialization VARCHAR(100) NOT NULL,
  phone VARCHAR(20), email VARCHAR(100), fee DECIMAL(10,2) NOT NULL DEFAULT 0, available_days VARCHAR(60),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, INDEX idx_doctor_name (name));

CREATE TABLE IF NOT EXISTS appointments (
  id INT AUTO_INCREMENT PRIMARY KEY, patient_id INT NOT NULL, doctor_id INT NOT NULL,
  appt_date DATE NOT NULL, appt_time TIME NOT NULL, status VARCHAR(15) NOT NULL DEFAULT 'Scheduled',
  notes VARCHAR(255), created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_appt_date (appt_date, doctor_id),
  CONSTRAINT fk_appt_patient FOREIGN KEY (patient_id) REFERENCES patients(id),
  CONSTRAINT fk_appt_doctor  FOREIGN KEY (doctor_id)  REFERENCES doctors(id));

CREATE TABLE IF NOT EXISTS invoices (
  id INT AUTO_INCREMENT PRIMARY KEY, patient_id INT NOT NULL, appointment_id INT NULL,
  description VARCHAR(200) NOT NULL, amount DECIMAL(10,2) NOT NULL, status VARCHAR(10) NOT NULL DEFAULT 'Unpaid',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, paid_at TIMESTAMP NULL DEFAULT NULL,
  CONSTRAINT fk_inv_patient FOREIGN KEY (patient_id) REFERENCES patients(id),
  CONSTRAINT fk_inv_appt FOREIGN KEY (appointment_id) REFERENCES appointments(id) ON DELETE SET NULL);

CREATE TABLE IF NOT EXISTS audit_log (
  id BIGINT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(50), action VARCHAR(40), details VARCHAR(255),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP);
