CREATE DATABASE IF NOT EXISTS sbfm_db;
USE sbfm_db;

CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    business_name VARCHAR(120),
    email VARCHAR(120),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS transactions (
    id INT AUTO_INCREMENT PRIMARY KEY,
    description VARCHAR(255) NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    flow_type VARCHAR(20) NOT NULL,
    payment_mode VARCHAR(20) NOT NULL,
    counterparty_name VARCHAR(100),
    counterparty_type VARCHAR(20),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS customers (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    phone VARCHAR(20),
    balance_due DECIMAL(12,2) DEFAULT 0,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS suppliers (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    phone VARCHAR(20),
    balance_due DECIMAL(12,2) DEFAULT 0,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS cash_bank (
    id INT PRIMARY KEY,
    cash_balance DECIMAL(12,2) DEFAULT 0,
    bank_balance DECIMAL(12,2) DEFAULT 0,
    month_profit DECIMAL(12,2) DEFAULT 0,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS reports (
    id INT AUTO_INCREMENT PRIMARY KEY,
    report_type VARCHAR(50),
    generated_on DATETIME,
    file_size INT
);

INSERT INTO users (full_name, business_name, email)
VALUES ('Demo Owner', 'Demo Shop', 'owner@demo.com');

INSERT INTO cash_bank (id, cash_balance, bank_balance, month_profit)
VALUES (1, 25000, 50000, 12000)
ON DUPLICATE KEY UPDATE id = id;

INSERT INTO customers (name, phone, balance_due)
VALUES
('Rahul', '9999911111', 10000),
('Amit', '9999922222', 3000)
ON DUPLICATE KEY UPDATE name = VALUES(name);

INSERT INTO suppliers (name, phone, balance_due)
VALUES
('Power Company', '9999933333', 3200),
('Office Mart', '9999944444', 1500)
ON DUPLICATE KEY UPDATE name = VALUES(name);

INSERT INTO transactions (description, amount, flow_type, payment_mode, counterparty_name, counterparty_type)
VALUES
('Sold goods 50000 to Rahul', 50000, 'income', 'bank', 'Rahul', 'customer'),
('Paid electricity bill 3200 from bank', 3200, 'expense', 'bank', 'Power Company', 'supplier'),
('Received 8000 from Amit', 8000, 'received', 'cash', 'Amit', 'customer');
