-- Life Link database setup (MySQL).
-- Run this once. It DELETES and recreates the project tables with the sample data.

CREATE DATABASE IF NOT EXISTS lifelink_db CHARACTER SET utf8mb4;
USE lifelink_db;

DROP TABLE IF EXISTS notifications;
DROP TABLE IF EXISTS matches;
DROP TABLE IF EXISTS donors;
DROP TABLE IF EXISTS recipients;

CREATE TABLE donors (
    seq         INT AUTO_INCREMENT UNIQUE,
    id          VARCHAR(20) PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    age         INT NOT NULL,
    gender      VARCHAR(10) NOT NULL,
    blood       VARCHAR(3) NOT NULL,
    organ       VARCHAR(30) NOT NULL,
    medical     VARCHAR(30) NOT NULL,
    id_proof    VARCHAR(12) NOT NULL,
    phone       VARCHAR(10) NOT NULL,
    location    VARCHAR(100) NOT NULL,
    status      VARCHAR(20) NOT NULL DEFAULT 'Available'
);

CREATE TABLE recipients (
    seq         INT AUTO_INCREMENT UNIQUE,
    id          VARCHAR(20) PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    age         INT NOT NULL,
    gender      VARCHAR(10) NOT NULL,
    blood       VARCHAR(3) NOT NULL,
    organ       VARCHAR(30) NOT NULL,
    cond_level  VARCHAR(20) NOT NULL,
    phone       VARCHAR(10) NOT NULL,
    location    VARCHAR(100) NOT NULL
);

CREATE TABLE matches (
    seq              INT AUTO_INCREMENT UNIQUE,
    id               VARCHAR(20) PRIMARY KEY,
    donor_id         VARCHAR(20) NOT NULL,
    recipient_id     VARCHAR(20) NOT NULL,
    donor_name       VARCHAR(100) NOT NULL,
    recipient_name   VARCHAR(100) NOT NULL,
    organ            VARCHAR(30) NOT NULL,
    blood            VARCHAR(3) NOT NULL,
    match_percent    INT NOT NULL,
    match_status     VARCHAR(30) NOT NULL,
    match_reasons    TEXT NOT NULL,
    readiness        VARCHAR(100) NOT NULL,
    admin_status     VARCHAR(50) NOT NULL,
    hospital_status  VARCHAR(30) NOT NULL,
    hospital_comments TEXT NOT NULL,
    document_request TEXT NOT NULL,
    match_date       VARCHAR(30) NOT NULL
);

CREATE TABLE notifications (
    id       INT AUTO_INCREMENT PRIMARY KEY,
    message  TEXT NOT NULL,
    created  VARCHAR(40) NOT NULL
);

-- Sample data (same as the original script.js)
INSERT INTO donors (id, name, age, gender, blood, organ, medical, id_proof, phone, location, status) VALUES
('D101', 'Rahul Sharma', 28, 'Male',   'O+', 'Kidney', 'Fit', '111122223333', '9876543210', 'Delhi',       'Available'),
('D102', 'Priya Verma',  34, 'Female', 'A+', 'Heart',  'Fit', '111122223334', '9876543211', 'Maharashtra', 'Available'),
('D103', 'Arjun Singh',  41, 'Male',   'B+', 'Liver',  'Fit', '111122223335', '9876543212', 'Punjab',      'Available');

INSERT INTO recipients (id, name, age, gender, blood, organ, cond_level, phone, location) VALUES
('R201', 'Ananya Kapoor', 22, 'Female', 'O+', 'Kidney', 'Critical', '9876500001', 'Delhi'),
('R202', 'Rohan Khanna',  45, 'Male',   'A+', 'Heart',  'High',     '9876500002', 'Gujarat'),
('R203', 'Simran Kaur',   30, 'Female', 'B+', 'Liver',  'Medium',   '9876500003', 'Punjab');
