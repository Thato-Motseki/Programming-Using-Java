-- ============================================================
-- UbuntuSure Insurance Management System
-- Submission Database Script
-- Target: MySQL 8.0.16+ or MariaDB 10.4+ (XAMPP)
-- Database: ThatoMotseki2437516
--
-- DEMONSTRATION LOGIN ACCOUNTS
-- Username: admin                 Password: UbuntuSure@123
-- Username: insurance.officer     Password: UbuntuSure@123
-- Username: claims.officer        Password: UbuntuSure@123

CREATE DATABASE IF NOT EXISTS ThatoMotseki2437516
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE ThatoMotseki2437516;

-- 1. ACCESS CONTROL
CREATE TABLE IF NOT EXISTS ROLE (
    role_ID INT UNSIGNED NOT NULL AUTO_INCREMENT,
    roleName VARCHAR(50) NOT NULL,
    description VARCHAR(255) NULL,
    PRIMARY KEY (role_ID),
    CONSTRAINT uq_role_name UNIQUE (roleName)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS USER (
    user_ID INT UNSIGNED NOT NULL AUTO_INCREMENT,
    role_ID INT UNSIGNED NOT NULL,
    firstname VARCHAR(100) NOT NULL,
    surname VARCHAR(100) NOT NULL,
    username VARCHAR(80) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    email VARCHAR(254) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_ID),
    CONSTRAINT uq_user_username UNIQUE (username),
    CONSTRAINT uq_user_email UNIQUE (email),
    CONSTRAINT fk_user_role FOREIGN KEY (role_ID)
        REFERENCES ROLE(role_ID)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- 2. CUSTOMERS
CREATE TABLE IF NOT EXISTS CUSTOMER (
    customer_ID INT UNSIGNED NOT NULL AUTO_INCREMENT,
    registered_by_user_ID INT UNSIGNED NOT NULL,
    firstname VARCHAR(100) NOT NULL,
    surname VARCHAR(100) NOT NULL,
    national_ID VARCHAR(50) NOT NULL,
    DOB DATE NOT NULL,
    gender VARCHAR(30) NULL,
    phone_number VARCHAR(30) NOT NULL,
    email VARCHAR(254) NOT NULL,
    address VARCHAR(255) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (customer_ID),
    CONSTRAINT uq_customer_national_id UNIQUE (national_ID),
    CONSTRAINT fk_customer_registered_by FOREIGN KEY (registered_by_user_ID)
        REFERENCES USER(user_ID)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- 3. GENERAL POLICY AND PRODUCT-SPECIFIC POLICY TABLES
CREATE TABLE IF NOT EXISTS INSURANCE_POLICY (
    policy_ID INT UNSIGNED NOT NULL AUTO_INCREMENT,
    customer_ID INT UNSIGNED NOT NULL,
    created_by_user_ID INT UNSIGNED NOT NULL,
    policy_number VARCHAR(40) NOT NULL,
    policy_type ENUM('MOTOR','PROPERTY','LIFE','HEALTH') NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    coverage_amount DECIMAL(12,2) NOT NULL,
    annual_premium DECIMAL(12,2) NOT NULL,
    status ENUM('ACTIVE','EXPIRED','CANCELLED') NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (policy_ID),
    CONSTRAINT uq_policy_number UNIQUE (policy_number),
    CONSTRAINT chk_policy_coverage CHECK (coverage_amount > 0),
    CONSTRAINT chk_policy_premium CHECK (annual_premium >= 0),
    CONSTRAINT chk_policy_dates CHECK (end_date >= start_date),
    CONSTRAINT fk_policy_customer FOREIGN KEY (customer_ID)
        REFERENCES CUSTOMER(customer_ID)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_policy_created_by FOREIGN KEY (created_by_user_ID)
        REFERENCES USER(user_ID)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    INDEX idx_policy_customer (customer_ID),
    INDEX idx_policy_status (status),
    INDEX idx_policy_type (policy_type)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS MOTOR_POLICY (
    policy_ID INT UNSIGNED NOT NULL,
    vehicle_registration VARCHAR(30) NOT NULL,
    make VARCHAR(80) NOT NULL,
    model VARCHAR(80) NOT NULL,
    vehicle_year SMALLINT UNSIGNED NOT NULL,
    vehicle_value DECIMAL(12,2) NOT NULL,
    vehicle_type ENUM('MOTORCYCLE','PRIVATE_CAR','MINIBUS','TRUCK') NOT NULL,
    cover_type ENUM('THIRD_PARTY','COMPREHENSIVE') NOT NULL,
    PRIMARY KEY (policy_ID),
    CONSTRAINT uq_motor_vehicle_registration UNIQUE (vehicle_registration),
    CONSTRAINT chk_motor_vehicle_value CHECK (vehicle_value > 0),
    CONSTRAINT chk_motor_year CHECK (vehicle_year BETWEEN 1900 AND 2100),
    CONSTRAINT fk_motor_policy_parent FOREIGN KEY (policy_ID)
        REFERENCES INSURANCE_POLICY(policy_ID)
        ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS PROPERTY_POLICY (
    policy_ID INT UNSIGNED NOT NULL,
    property_address VARCHAR(255) NOT NULL,
    property_type ENUM('RESIDENTIAL','COMMERCIAL') NOT NULL,
    property_value DECIMAL(12,2) NOT NULL,
    contents_value DECIMAL(12,2) NOT NULL DEFAULT 0,
    contents_covered BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (policy_ID),
    CONSTRAINT chk_property_value CHECK (property_value > 0),
    CONSTRAINT chk_contents_value CHECK (contents_value >= 0),
    CONSTRAINT chk_contents_cover_value
        CHECK (contents_covered = TRUE OR contents_value = 0),
    CONSTRAINT fk_property_policy_parent FOREIGN KEY (policy_ID)
        REFERENCES INSURANCE_POLICY(policy_ID)
        ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS LIFE_POLICY (
    policy_ID INT UNSIGNED NOT NULL,
    occupation VARCHAR(100) NOT NULL,
    beneficiary_name VARCHAR(200) NOT NULL,
    beneficiary_contact VARCHAR(50) NOT NULL,
    PRIMARY KEY (policy_ID),
    CONSTRAINT fk_life_policy_parent FOREIGN KEY (policy_ID)
        REFERENCES INSURANCE_POLICY(policy_ID)
        ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS HEALTH_POLICY (
    policy_ID INT UNSIGNED NOT NULL,
    health_plan ENUM('BASIC','STANDARD','PREMIUM') NOT NULL,
    number_of_dependants INT UNSIGNED NOT NULL DEFAULT 0,
    PRIMARY KEY (policy_ID),
    CONSTRAINT fk_health_policy_parent FOREIGN KEY (policy_ID)
        REFERENCES INSURANCE_POLICY(policy_ID)
        ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB;

-- 4. CLAIMS, ASSESSMENTS AND PAYMENTS
CREATE TABLE IF NOT EXISTS CLAIM (
    claim_ID INT UNSIGNED NOT NULL AUTO_INCREMENT,
    policy_id INT UNSIGNED NOT NULL,
    submitted_by_user_id INT UNSIGNED NOT NULL,
    claim_number VARCHAR(40) NOT NULL,
    date_submitted DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    claim_amount DECIMAL(12,2) NOT NULL,
    description TEXT NOT NULL,
    status ENUM('SUBMITTED','UNDER_REVIEW','APPROVED','REJECTED','PAID')
        NOT NULL DEFAULT 'SUBMITTED',
    beneficiary_name VARCHAR(200) NULL,
    beneficiary_contact VARCHAR(50) NULL,
    PRIMARY KEY (claim_ID),
    CONSTRAINT uq_claim_number UNIQUE (claim_number),
    CONSTRAINT chk_claim_amount CHECK (claim_amount > 0),
    CONSTRAINT fk_claim_policy FOREIGN KEY (policy_id)
        REFERENCES INSURANCE_POLICY(policy_ID)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_claim_submitted_by FOREIGN KEY (submitted_by_user_id)
        REFERENCES USER(user_ID)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    INDEX idx_claim_policy (policy_id),
    INDEX idx_claim_status (status),
    INDEX idx_claim_date (date_submitted)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS CLAIM_ASSESSMENT (
    assessment_ID INT UNSIGNED NOT NULL AUTO_INCREMENT,
    claim_ID INT UNSIGNED NOT NULL,
    assessed_by_user_id INT UNSIGNED NOT NULL,
    assessment_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    decision ENUM('APPROVED','REJECTED') NOT NULL,
    approved_amount DECIMAL(12,2) NULL,
    assessment_notes TEXT NULL,
    rejection_reason TEXT NULL,
    PRIMARY KEY (assessment_ID),
    CONSTRAINT chk_assessment_decision_fields CHECK (
        (decision = 'APPROVED'
            AND approved_amount IS NOT NULL
            AND approved_amount > 0
            AND rejection_reason IS NULL)
        OR
        (decision = 'REJECTED'
            AND approved_amount IS NULL
            AND rejection_reason IS NOT NULL
            AND CHAR_LENGTH(TRIM(rejection_reason)) > 0)
    ),
    CONSTRAINT fk_assessment_claim FOREIGN KEY (claim_ID)
        REFERENCES CLAIM(claim_ID)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_assessment_user FOREIGN KEY (assessed_by_user_id)
        REFERENCES USER(user_ID)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    INDEX idx_assessment_claim_date (claim_ID, assessment_date)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS CLAIM_PAYMENT (
    payment_ID INT UNSIGNED NOT NULL AUTO_INCREMENT,
    claim_ID INT UNSIGNED NOT NULL,
    processed_by_user_ID INT UNSIGNED NOT NULL,
    payment_reference VARCHAR(100) NOT NULL,
    payment_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    payment_status ENUM('PENDING','COMPLETED','FAILED') NOT NULL DEFAULT 'PENDING',
    payment_amount DECIMAL(12,2) NOT NULL,
    PRIMARY KEY (payment_ID),
    CONSTRAINT uq_payment_reference UNIQUE (payment_reference),
    CONSTRAINT uq_claim_payment UNIQUE (claim_ID),
    CONSTRAINT chk_payment_amount CHECK (payment_amount > 0),
    CONSTRAINT fk_payment_claim FOREIGN KEY (claim_ID)
        REFERENCES CLAIM(claim_ID)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_payment_user FOREIGN KEY (processed_by_user_ID)
        REFERENCES USER(user_ID)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    INDEX idx_payment_status (payment_status)
) ENGINE=InnoDB;

-- 5. NOTIFICATIONS AND AUDIT HISTORY
CREATE TABLE IF NOT EXISTS EMAIL_NOTIFICATION (
    notification_ID INT UNSIGNED NOT NULL AUTO_INCREMENT,
    customer_ID INT UNSIGNED NOT NULL,
    policy_ID INT UNSIGNED NULL,
    claim_ID INT UNSIGNED NULL,
    notification_type VARCHAR(50) NOT NULL,
    recipient_email VARCHAR(254) NOT NULL,
    sent_at DATETIME NULL,
    delivery_status ENUM('PENDING','SENT','FAILED') NOT NULL DEFAULT 'PENDING',
    error_message TEXT NULL,
    PRIMARY KEY (notification_ID),
    CONSTRAINT fk_notification_customer FOREIGN KEY (customer_ID)
        REFERENCES CUSTOMER(customer_ID)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_notification_policy FOREIGN KEY (policy_ID)
        REFERENCES INSURANCE_POLICY(policy_ID)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_notification_claim FOREIGN KEY (claim_ID)
        REFERENCES CLAIM(claim_ID)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    INDEX idx_notification_status (delivery_status),
    INDEX idx_notification_customer (customer_ID)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS POLICY_STATUS_HISTORY (
    history_ID INT UNSIGNED NOT NULL AUTO_INCREMENT,
    policy_ID INT UNSIGNED NOT NULL,
    changed_by_user_ID INT UNSIGNED NOT NULL,
    previous_status VARCHAR(30) NULL,
    new_status VARCHAR(30) NOT NULL,
    changed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reason TEXT NULL,
    PRIMARY KEY (history_ID),
    CONSTRAINT fk_policy_history_policy FOREIGN KEY (policy_ID)
        REFERENCES INSURANCE_POLICY(policy_ID)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_policy_history_user FOREIGN KEY (changed_by_user_ID)
        REFERENCES USER(user_ID)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    INDEX idx_policy_history_policy_date (policy_ID, changed_at)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS CLAIM_STATUS_HISTORY (
    history_ID INT UNSIGNED NOT NULL AUTO_INCREMENT,
    claim_ID INT UNSIGNED NOT NULL,
    changed_by_user_ID INT UNSIGNED NOT NULL,
    previous_status VARCHAR(30) NULL,
    new_status VARCHAR(30) NOT NULL,
    changed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reason TEXT NULL,
    PRIMARY KEY (history_ID),
    CONSTRAINT fk_claim_history_claim FOREIGN KEY (claim_ID)
        REFERENCES CLAIM(claim_ID)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_claim_history_user FOREIGN KEY (changed_by_user_ID)
        REFERENCES USER(user_ID)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    INDEX idx_claim_history_claim_date (claim_ID, changed_at)
) ENGINE=InnoDB;

-- ============================================================
-- 6. DEMONSTRATION DATA
-- Password for all three demo accounts: UbuntuSure@123
-- The BCrypt hashes use the $2a$ prefix supported by jBCrypt.
-- ============================================================

INSERT INTO ROLE (role_ID, roleName, description) VALUES
(1, 'Insurance Officer', 'Registers customers and manages insurance policies.'),
(2, 'Claims Officer', 'Reviews, assesses and processes claims.'),
(3, 'Administrator', 'Manages system users and configuration.')
ON DUPLICATE KEY UPDATE description = VALUES(description);

INSERT INTO USER
(user_ID, role_ID, firstname, surname, username, password_hash, email, is_active)
VALUES
(1, 3, 'System', 'Administrator', 'admin',
 '$2a$10$1EGyLBKYXLMnSrCTP2zqVe8JoObJ5LbZmgamyowTeIO2xeGX8r1zy',
 'admin@ubuntusure.test', TRUE),
(2, 1, 'Mpho', 'Mokoena', 'insurance.officer',
 '$2a$10$1EGyLBKYXLMnSrCTP2zqVe8JoObJ5LbZmgamyowTeIO2xeGX8r1zy',
 'insurance.officer@ubuntusure.test', TRUE),
(3, 2, 'Lerato', 'Molefe', 'claims.officer',
 '$2a$10$1EGyLBKYXLMnSrCTP2zqVe8JoObJ5LbZmgamyowTeIO2xeGX8r1zy',
 'claims.officer@ubuntusure.test', TRUE)
ON DUPLICATE KEY UPDATE
 role_ID = VALUES(role_ID),
 firstname = VALUES(firstname),
 surname = VALUES(surname),
 password_hash = VALUES(password_hash),
 is_active = VALUES(is_active);

INSERT INTO CUSTOMER
(customer_ID, registered_by_user_ID, firstname, surname, national_ID, DOB,
 gender, phone_number, email, address)
VALUES
(1, 2, 'Thabo', 'Molefe', 'DEMO-CUST-001', '1988-04-12',
 'Male', '+26650100001', 'thabo.molefe@gmail.com', 'Maseru, Lesotho'),
(2, 2, 'Palesa', 'Khumalo', 'DEMO-CUST-002', '1992-09-23',
 'Female', '+26650100002', 'palesa.khumalo@gmail.com', 'Maputsoe, Lesotho'),
(3, 2, 'Kabelo', 'Ndlovu', 'DEMO-CUST-003', '1979-01-17',
 'Male', '+26771100003', 'kabelo.ndlovu@gmail.com', 'Gaborone, Botswana'),
(4, 2, 'Amara', 'Dlamini', 'DEMO-CUST-004', '1995-06-08',
 'Female', '+26876100004', 'amara.dlamini@example.test', 'Mbabane, Eswatini'),
(5, 2, 'Neo', 'Rantao', 'DEMO-CUST-005', '1985-11-30',
 'Male', '+26650100005', 'neo.rantao@example.test', 'Leribe, Lesotho')
ON DUPLICATE KEY UPDATE
 registered_by_user_ID = VALUES(registered_by_user_ID),
 firstname = VALUES(firstname),
 surname = VALUES(surname),
 phone_number = VALUES(phone_number),
 email = VALUES(email),
 address = VALUES(address);

INSERT INTO INSURANCE_POLICY
(policy_ID, customer_ID, created_by_user_ID, policy_number, policy_type,
 start_date, end_date, coverage_amount, annual_premium, status)
VALUES
(1, 1, 2, 'UB-MOT-0001', 'MOTOR', '2026-01-01', '2026-12-31', 250000.00, 12500.00, 'ACTIVE'),
(2, 2, 2, 'UB-MOT-0002', 'MOTOR', '2026-02-01', '2027-01-31', 180000.00, 9000.00, 'ACTIVE'),
(3, 2, 2, 'UB-PRO-0001', 'PROPERTY', '2026-01-01', '2026-12-31', 500000.00, 10000.00, 'ACTIVE'),
(4, 3, 2, 'UB-PRO-0002', 'PROPERTY', '2026-03-01', '2027-02-28', 850000.00, 17000.00, 'ACTIVE'),
(5, 1, 2, 'UB-LIF-0001', 'LIFE', '2026-01-01', '2026-12-31', 500000.00, 7500.00, 'ACTIVE'),
(6, 4, 2, 'UB-LIF-0002', 'LIFE', '2026-02-01', '2027-01-31', 750000.00, 15000.00, 'ACTIVE'),
(7, 5, 2, 'UB-HLT-0001', 'HEALTH', '2026-01-01', '2026-12-31', 500000.00, 20000.00, 'ACTIVE'),
(8, 3, 2, 'UB-HLT-0002', 'HEALTH', '2026-03-01', '2027-02-28', 350000.00, 14000.00, 'ACTIVE')
ON DUPLICATE KEY UPDATE
 customer_ID = VALUES(customer_ID),
 created_by_user_ID = VALUES(created_by_user_ID),
 policy_type = VALUES(policy_type),
 coverage_amount = VALUES(coverage_amount),
 annual_premium = VALUES(annual_premium),
 status = VALUES(status);

INSERT INTO MOTOR_POLICY
(policy_ID, vehicle_registration, make, model, vehicle_year, vehicle_value, vehicle_type, cover_type)
VALUES
(1, 'LS-DEMO-001', 'Toyota', 'Corolla', 2022, 250000.00, 'PRIVATE_CAR', 'COMPREHENSIVE'),
(2, 'LS-DEMO-002', 'Honda', 'Fit', 2020, 180000.00, 'PRIVATE_CAR', 'COMPREHENSIVE')
ON DUPLICATE KEY UPDATE vehicle_value = VALUES(vehicle_value), cover_type = VALUES(cover_type);

INSERT INTO PROPERTY_POLICY
(policy_ID, property_address, property_type, property_value, contents_value, contents_covered)
VALUES
(3, 'Maseru, Lesotho', 'RESIDENTIAL', 500000.00, 50000.00, TRUE),
(4, 'Gaborone, Botswana', 'COMMERCIAL', 850000.00, 0.00, FALSE)
ON DUPLICATE KEY UPDATE property_value = VALUES(property_value), contents_value = VALUES(contents_value);

INSERT INTO LIFE_POLICY
(policy_ID, occupation, beneficiary_name, beneficiary_contact)
VALUES
(5, 'Teacher', 'Naledi Molefe', '+26650100991'),
(6, 'Business Owner', 'Sibusiso Dlamini', '+26876100992')
ON DUPLICATE KEY UPDATE occupation = VALUES(occupation), beneficiary_name = VALUES(beneficiary_name);

INSERT INTO HEALTH_POLICY
(policy_ID, health_plan, number_of_dependants)
VALUES
(7, 'PREMIUM', 2),
(8, 'STANDARD', 1)
ON DUPLICATE KEY UPDATE health_plan = VALUES(health_plan), number_of_dependants = VALUES(number_of_dependants);

INSERT INTO CLAIM
(claim_ID, policy_id, submitted_by_user_id, claim_number, date_submitted,
 claim_amount, description, status)
VALUES
(1, 1, 2, 'CLM-DEMO-0001', '2026-10-01 09:30:00', 45000.00,
 'Demonstration motor accident claim awaiting payment.', 'APPROVED'),
(2, 3, 2, 'CLM-DEMO-0002', '2026-10-02 10:15:00', 30000.00,
 'Demonstration property claim that was rejected.', 'REJECTED'),
(3, 7, 2, 'CLM-DEMO-0003', '2026-10-03 11:00:00', 25000.00,
 'Demonstration health claim already paid.', 'PAID'),
(4, 2, 2, 'CLM-DEMO-0004', '2026-10-04 14:20:00', 12000.00,
 'Demonstration motor claim submitted for review.', 'UNDER_REVIEW'),
(5, 5, 2, 'CLM-DEMO-0005', '2026-10-05 08:45:00', 60000.00,
 'Demonstration life claim awaiting assessment.', 'SUBMITTED')
ON DUPLICATE KEY UPDATE
 policy_id = VALUES(policy_id),
 claim_amount = VALUES(claim_amount),
 description = VALUES(description),
 status = VALUES(status);

INSERT INTO CLAIM_ASSESSMENT
(assessment_ID, claim_ID, assessed_by_user_id, assessment_date,
 decision, approved_amount, assessment_notes, rejection_reason)
VALUES
(1, 1, 3, '2026-10-01 13:00:00', 'APPROVED', 40000.00,
 'Approved amount is within the applicable product limit.', NULL),
(2, 2, 3, '2026-10-02 15:30:00', 'REJECTED', NULL,
 'Supporting evidence was reviewed.', 'Required supporting documents were not provided.'),
(3, 3, 3, '2026-10-03 13:15:00', 'APPROVED', 20000.00,
 'Approved health benefit amount.', NULL)
ON DUPLICATE KEY UPDATE
 decision = VALUES(decision),
 approved_amount = VALUES(approved_amount),
 assessment_notes = VALUES(assessment_notes),
 rejection_reason = VALUES(rejection_reason);

INSERT INTO CLAIM_PAYMENT
(payment_ID, claim_ID, processed_by_user_ID, payment_reference,
 payment_date, payment_status, payment_amount)
VALUES
(1, 3, 3, 'PAY-DEMO-0001', '2026-10-03 16:00:00', 'COMPLETED', 20000.00)
ON DUPLICATE KEY UPDATE
 payment_status = VALUES(payment_status),
 payment_amount = VALUES(payment_amount);

INSERT INTO EMAIL_NOTIFICATION
(notification_ID, customer_ID, policy_ID, claim_ID, notification_type,
 recipient_email, sent_at, delivery_status, error_message)
VALUES
(1, 1, NULL, NULL, 'CUSTOMER_REGISTRATION', 'thabo.molefe@example.test',
 '2026-10-01 08:00:00', 'SENT', NULL),
(2, 2, 3, NULL, 'POLICY_ASSIGNED', 'palesa.khumalo@example.test',
 '2026-10-01 08:10:00', 'SENT', NULL),
(3, 1, 1, 1, 'CLAIM_STATUS_CHANGED', 'thabo.molefe@example.test',
 '2026-10-01 13:05:00', 'SENT', NULL)
ON DUPLICATE KEY UPDATE
 delivery_status = VALUES(delivery_status),
 error_message = VALUES(error_message);

INSERT INTO POLICY_STATUS_HISTORY
(history_ID, policy_ID, changed_by_user_ID, previous_status, new_status, changed_at, reason)
VALUES
(1, 1, 2, NULL, 'ACTIVE', '2026-01-01 08:00:00', 'Policy created.'),
(2, 3, 2, NULL, 'ACTIVE', '2026-01-01 08:15:00', 'Policy created.'),
(3, 7, 2, NULL, 'ACTIVE', '2026-01-01 08:30:00', 'Policy created.')
ON DUPLICATE KEY UPDATE new_status = VALUES(new_status), reason = VALUES(reason);

INSERT INTO CLAIM_STATUS_HISTORY
(history_ID, claim_ID, changed_by_user_ID, previous_status, new_status, changed_at, reason)
VALUES
(1, 1, 2, NULL, 'SUBMITTED', '2026-10-01 09:30:00', 'Claim submitted.'),
(2, 1, 3, 'SUBMITTED', 'APPROVED', '2026-10-01 13:00:00', 'Claim assessed and approved.'),
(3, 2, 2, NULL, 'SUBMITTED', '2026-10-02 10:15:00', 'Claim submitted.'),
(4, 2, 3, 'SUBMITTED', 'REJECTED', '2026-10-02 15:30:00', 'Claim rejected after assessment.'),
(5, 3, 2, NULL, 'SUBMITTED', '2026-10-03 11:00:00', 'Claim submitted.'),
(6, 3, 3, 'SUBMITTED', 'APPROVED', '2026-10-03 13:15:00', 'Claim assessed and approved.'),
(7, 3, 3, 'APPROVED', 'PAID', '2026-10-03 16:00:00', 'Payment completed.')
ON DUPLICATE KEY UPDATE new_status = VALUES(new_status), reason = VALUES(reason);

-- Keep AUTO_INCREMENT counters above the demonstration IDs.
ALTER TABLE ROLE AUTO_INCREMENT = 4;
ALTER TABLE USER AUTO_INCREMENT = 4;
ALTER TABLE CUSTOMER AUTO_INCREMENT = 6;
ALTER TABLE INSURANCE_POLICY AUTO_INCREMENT = 9;
ALTER TABLE CLAIM AUTO_INCREMENT = 6;
ALTER TABLE CLAIM_ASSESSMENT AUTO_INCREMENT = 4;
ALTER TABLE CLAIM_PAYMENT AUTO_INCREMENT = 2;
ALTER TABLE EMAIL_NOTIFICATION AUTO_INCREMENT = 4;
ALTER TABLE POLICY_STATUS_HISTORY AUTO_INCREMENT = 4;
ALTER TABLE CLAIM_STATUS_HISTORY AUTO_INCREMENT = 8;

-- 7. QUICK VERIFICATION QUERIES
SELECT role_ID, roleName FROM ROLE ORDER BY role_ID;
SELECT user_ID, username, is_active FROM USER ORDER BY user_ID;
SELECT policy_ID, policy_number, policy_type, status FROM INSURANCE_POLICY ORDER BY policy_ID;
SELECT claim_ID, claim_number, status, claim_amount FROM CLAIM ORDER BY claim_ID;
SELECT payment_ID, payment_reference, payment_status, payment_amount FROM CLAIM_PAYMENT;
