-- ============================================
-- Library Management System - Database Schema
-- ============================================

CREATE DATABASE IF NOT EXISTS library_db;
USE library_db;

-- ─────────────────────────────────────────────
-- USERS TABLE (Authentication)
-- ─────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS users (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(60) NOT NULL,
    role        ENUM('ADMIN', 'LIBRARIAN', 'STUDENT') NOT NULL,
    full_name   VARCHAR(100),
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Accounts are created explicitly with the application's --create-admin command.

-- ─────────────────────────────────────────────
-- BOOKS TABLE
-- ─────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS books (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    title           VARCHAR(200) NOT NULL,
    author          VARCHAR(150) NOT NULL,
    isbn            VARCHAR(20)  UNIQUE,
    category        VARCHAR(80),
    publisher       VARCHAR(150),
    year            INT,
    total_copies    INT NOT NULL DEFAULT 1,
    available_copies INT NOT NULL DEFAULT 1,
    added_at        TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_copies CHECK (total_copies > 0 AND available_copies >= 0 AND available_copies <= total_copies)
);

-- Sample books
INSERT IGNORE INTO books (title, author, isbn, category, publisher, year, total_copies, available_copies) VALUES
('Clean Code',                         'Robert C. Martin',   '9780132350884', 'Technology',  'Prentice Hall',       2008, 3, 3),
('The Great Gatsby',                   'F. Scott Fitzgerald','9780743273565', 'Fiction',     'Scribner',            1925, 2, 2),
('Introduction to Algorithms',         'CLRS',               '9780262033848', 'Technology',  'MIT Press',           2009, 2, 2),
('Design Patterns',                    'Gang of Four',       '9780201633610', 'Technology',  'Addison-Wesley',      1994, 2, 2),
('To Kill a Mockingbird',              'Harper Lee',         '9780446310789', 'Fiction',     'Grand Central',       1960, 3, 3),
('Sapiens',                            'Yuval Noah Harari',  '9780062316097', 'History',     'Harper Perennial',    2011, 2, 2),
('The Pragmatic Programmer',           'Hunt & Thomas',      '9780135957059', 'Technology',  'Addison-Wesley',      2019, 2, 2),
('1984',                               'George Orwell',      '9780451524935', 'Fiction',     'Signet Classic',      1949, 4, 4);

-- ─────────────────────────────────────────────
-- MEMBERS TABLE
-- ─────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS members (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    email       VARCHAR(150) UNIQUE,
    phone       VARCHAR(20),
    address     TEXT,
    joined_at   TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    active      BOOLEAN DEFAULT TRUE
);

-- Sample members
INSERT IGNORE INTO members (name, email, phone, address) VALUES
('Alice Johnson',  'alice@example.com',  '0300-1234567', '12 Main Street, Rawalpindi'),
('Bob Williams',   'bob@example.com',    '0301-2345678', '45 Park Road, Islamabad'),
('Carol Davis',    'carol@example.com',  '0302-3456789', '78 Garden Ave, Lahore'),
('David Martinez', 'david@example.com',  '0303-4567890', '21 River Blvd, Karachi');

-- ─────────────────────────────────────────────
-- TRANSACTIONS TABLE (Issue / Return)
-- ─────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS transactions (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    member_id       INT  NOT NULL,
    book_id         INT  NOT NULL,
    issue_date      DATE NOT NULL,
    due_date        DATE NOT NULL,
    return_date     DATE,
    fine_amount     DECIMAL(8,2) DEFAULT 0.00,
    status          ENUM('ISSUED', 'RETURNED') DEFAULT 'ISSUED',
    issued_by       INT,
    CONSTRAINT chk_transaction_dates CHECK (due_date >= issue_date),
    CONSTRAINT chk_fine_nonnegative CHECK (fine_amount >= 0),
    CONSTRAINT fk_member FOREIGN KEY (member_id) REFERENCES members(id) ON DELETE RESTRICT,
    CONSTRAINT fk_book   FOREIGN KEY (book_id)   REFERENCES books(id)   ON DELETE RESTRICT,
    CONSTRAINT fk_user   FOREIGN KEY (issued_by) REFERENCES users(id)   ON DELETE SET NULL
);

-- ─────────────────────────────────────────────
-- USEFUL VIEWS
-- ─────────────────────────────────────────────
CREATE OR REPLACE VIEW v_active_transactions AS
    SELECT
        t.id,
        m.name   AS member_name,
        m.id     AS member_id,
        b.title  AS book_title,
        b.id     AS book_id,
        t.issue_date,
        t.due_date,
        DATEDIFF(CURDATE(), t.due_date) AS days_overdue
    FROM transactions t
    JOIN members m ON t.member_id = m.id
    JOIN books   b ON t.book_id   = b.id
    WHERE t.status = 'ISSUED';

-- Done
SELECT 'library_db schema installed successfully.' AS status;

SHOW TABLES;

