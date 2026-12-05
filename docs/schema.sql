-- Bank Management System: database schema
--
-- The application creates this database and these tables by itself the first
-- time it starts (see DatabaseManager.java). This file documents the schema
-- and can be used to create it by hand:
--
--     mysql -u root -p < docs/schema.sql

CREATE DATABASE IF NOT EXISTS bank_db;
USE bank_db;

-- Login accounts. user_type is CUSTOMER or ADMIN.
-- password holds a PBKDF2 hash in the form pbkdf2$iterations$salt$hash.
CREATE TABLE IF NOT EXISTS users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100),
    phone VARCHAR(15),
    user_type VARCHAR(20) DEFAULT 'CUSTOMER',
    created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Bank accounts. One user can own several accounts.
-- account_number is "ACC" followed by 12 digits.
CREATE TABLE IF NOT EXISTS accounts (
    account_number VARCHAR(20) PRIMARY KEY,
    user_id INT,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(100),
    phone VARCHAR(15),
    balance DECIMAL(15,2) DEFAULT 0,
    account_type VARCHAR(20),
    created_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- One row per movement of money.
-- transaction_type is INITIAL_DEPOSIT, DEPOSIT, WITHDRAW, TRANSFER_OUT or TRANSFER_IN.
-- balance_after is the account balance right after the transaction.
CREATE TABLE IF NOT EXISTS transactions (
    transaction_id INT AUTO_INCREMENT PRIMARY KEY,
    account_number VARCHAR(20),
    transaction_type VARCHAR(20),
    amount DECIMAL(15,2),
    balance_after DECIMAL(15,2),
    transaction_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (account_number) REFERENCES accounts(account_number) ON DELETE CASCADE
);
