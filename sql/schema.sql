-- ============================================================================
-- Employee Management System - MySQL Database Schema & Initial Seed Data
-- Database: employee_management
-- ============================================================================

CREATE DATABASE IF NOT EXISTS employee_management
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE employee_management;

-- ----------------------------------------------------------------------------
-- 1. Admin Table (stores hashed passwords via PBKDF2WithHmacSHA256)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS admin (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 2. Department Table
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS department (
    id INT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(255) DEFAULT '',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 3. Employee Table (all 12 required employee fields + audit timestamps)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS employee (
    id INT AUTO_INCREMENT PRIMARY KEY,
    emp_code VARCHAR(30) NOT NULL UNIQUE,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    phone VARCHAR(20) NOT NULL,
    gender ENUM('Male', 'Female', 'Other') NOT NULL,
    date_of_birth DATE NOT NULL,
    department_id INT NOT NULL,
    designation VARCHAR(100) NOT NULL,
    salary DECIMAL(12, 2) NOT NULL,
    joining_date DATE NOT NULL,
    address VARCHAR(500) NOT NULL,
    status ENUM('Active', 'On Leave', 'Inactive', 'Terminated') NOT NULL DEFAULT 'Active',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_employee_department
        FOREIGN KEY (department_id) REFERENCES department(id)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    INDEX idx_employee_name (full_name),
    INDEX idx_employee_dept (department_id),
    INDEX idx_employee_status (status),
    INDEX idx_employee_created (created_at)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- Seed Default Admin Account
-- Default Username: admin
-- Default Password: Admin@123  (PBKDF2WithHmacSHA256 salted hash)
-- ----------------------------------------------------------------------------
INSERT INTO admin (username, password_hash, full_name, email)
VALUES (
    'admin',
    '65536:NQhQxLMi5P29Mvc8JQRGMA==:x4cr0w8JVHYzHkM8amfi8PVpz7chxz50xqXtFB3jHu0=',
    'System Administrator',
    'admin@ems-portal.local'
)
ON DUPLICATE KEY UPDATE
    full_name = VALUES(full_name);

-- ----------------------------------------------------------------------------
-- Seed Initial Departments
-- ----------------------------------------------------------------------------
INSERT INTO department (code, name, description) VALUES
    ('ENG', 'Engineering', 'Software architecture, product engineering, and QA operations'),
    ('HR', 'Human Resources', 'Talent acquisition, people operations, and employee relations'),
    ('FIN', 'Finance', 'Corporate accounting, payroll management, and financial planning'),
    ('MKT', 'Marketing', 'Brand strategy, digital campaigns, and product marketing'),
    ('OPS', 'Operations', 'Business operations, logistics, and workplace infrastructure')
ON DUPLICATE KEY UPDATE
    description = VALUES(description);

-- ----------------------------------------------------------------------------
-- Seed Initial Sample Employees
-- ----------------------------------------------------------------------------
INSERT INTO employee (
    emp_code, full_name, email, phone, gender, date_of_birth,
    department_id, designation, salary, joining_date, address, status
) VALUES
    (
        'EMP-101', 'Ajay Jagarlamudi', 'ajay5423@company.com', '+91 8977586689',
        'Male', '1993-04-18',
        (SELECT id FROM department WHERE code = 'ENG'),
        'Senior Backend Engineer', 98000.00, '2023-02-15',
        '420 Tech Park Avenue, Austin, TX 78701', 'Active'
    ),
    (
        'EMP-102', 'Priya Ghosh', 'priya8977@company.com', '+91 9848584423',
        'Female', '1995-09-22',
        (SELECT id FROM department WHERE code = 'HR'),
        'HR Business Partner', 76000.00, '2023-06-01',
        '118 Maplewood Drive, Austin, TX 78704', 'Active'
    ),
    (
        'EMP-103', 'Lavanya Nadipalli', 'Lavanya9000@company.com', '+91 9392991952',
        'Female', '1990-11-05',
        (SELECT id FROM department WHERE code = 'FIN'),
        'Financial Controller', 105000.00, '2022-08-10',
        '77 Congress Plaza, Suite 4B, Austin, TX 78702', 'Active'
    ),
    (
        'EMP-104', 'Eswar Sennamsetti', 'eswar3410@company.com', '+91 8977401835',
        'Male', '1996-01-30',
        (SELECT id FROM department WHERE code = 'MKT'),
        'Growth Marketing Lead', 82500.00, '2024-01-08',
        '905 Barton Springs Rd, Austin, TX 78704', 'On Leave'
    ),
    (
        'EMP-105', 'Lokesh Datti', 'lokesh987@company.com', '+91 9059158378',
        'Male', '1991-07-12',
        (SELECT id FROM department WHERE code = 'OPS'),
        'Operations Manager', 88000.00, '2024-05-20',
        '310 Cedar Ridge Lane, Round Rock, TX 78664', 'Active'
    ),
    (
        'EMP-106', 'Krishna Yadav', 'krishna435@company.com', '+91 9701634823',
        'Male', '1994-12-03',
        (SELECT id FROM department WHERE code = 'ENG'),
        'Full Stack Developer', 91000.00, '2025-01-13',
        '512 Lakeview Terrace, Austin, TX 78703', 'Active'
    )
ON DUPLICATE KEY UPDATE
    full_name = VALUES(full_name);
