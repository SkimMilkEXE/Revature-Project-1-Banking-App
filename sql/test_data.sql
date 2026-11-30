-- Made-up test data for local development. Run after schema.sql.
-- WARNING: this empties every table first, so it deletes any data already there.

SET search_path TO "Revature Banking App";

-- RESTART IDENTITY resets the ids to 1, which the foreign key values below depend on.
TRUNCATE transactions, accounts, employees, customers RESTART IDENTITY CASCADE;

-- Local development passwords (made up): customers use Customer123!, employees use Employee123!.
-- Hashes come from PasswordHasher (PBKDF2-SHA256); each user has its own salt.
INSERT INTO customers (username, password_hash, first_name, last_name, email, phone) VALUES
    ('jdoe',    'pbkdf2-sha256$600000$uNyRM8u9Kf7c5DhSK1fBsw$-7p6TzrG-E4imWnhjEtcKYoS4v6rQMdbem0d2iuPNqw', 'John',  'Doe',    'jdoe@example.com',    '555-0101'),  -- id 1
    ('asmith',  'pbkdf2-sha256$600000$VMTg8Y3u0p6rpVACzKiJ-w$r8Ih07x8zqa-H4cMgmqzTfaoFL2WBeihBwfG3Ms1bhY', 'Alice', 'Smith',  'asmith@example.com',  '555-0102'),  -- id 2
    ('bwong',   'pbkdf2-sha256$600000$9AvSq6IOWfvNao0jHg5LAw$pP_JZp6kAw112i_R0B2Gl2kp8MLzjKQ8eOo-bCs0nUU', 'Ben',   'Wong',   'bwong@example.com',   NULL),        -- id 3
    ('cgarcia', 'pbkdf2-sha256$600000$KvW2G5t1bhCC-ij3quWXkQ$x5RiFfe_nbcdW0WCf7OOh3i95pAsJg4XUssrxYo5gZg', 'Carla', 'Garcia', 'cgarcia@example.com', '555-0104'),  -- id 4
    ('dpatel',  'pbkdf2-sha256$600000$ouspexlM9w52fy9YRSvbsA$PbzhschEnmDDUOA3zIRB_NsE991iC3f7FJ1UFo9nHT0', 'Dev',   'Patel',  'dpatel@example.com',  '555-0105');  -- id 5

INSERT INTO employees (username, password_hash, first_name, last_name) VALUES
    ('mlee',  'pbkdf2-sha256$600000$TBeSe8pPgfwyetYZ3UFmMw$YqRTcmcmjn4ABt6oI3unboKH4_CB54rZqvP0OqCBluE', 'Maria', 'Lee'),   -- id 1
    ('rkhan', 'pbkdf2-sha256$600000$tc5aHhQZFrsPAU_H5lRk6A$yHUYDRZWwKfBmhQnzB_OAmGANLeX2F7Q6Ifie-XsaUs', 'Raj',   'Khan');  -- id 2

-- Each balance equals the last balance_after of that account's transactions below.
INSERT INTO accounts (customer_id, account_type, balance, status, opened_at) VALUES
    (1, 'CHECKING', 1100.00, 'ACTIVE', '2026-10-25'),  -- id 1: jdoe
    (1, 'SAVINGS',  1500.00, 'ACTIVE', '2026-10-25'),  -- id 2: jdoe
    (2, 'CHECKING',  989.75, 'ACTIVE', '2026-10-26'),  -- id 3: asmith
    (3, 'CHECKING',  200.00, 'FROZEN', '2026-10-27'),  -- id 4: bwong, frozen after a large wire
    (4, 'SAVINGS',     0.00, 'CLOSED', '2026-09-30'),  -- id 5: cgarcia, emptied and closed
    (5, 'CHECKING', 5100.00, 'ACTIVE', '2026-10-28');  -- id 6: dpatel

INSERT INTO transactions
    (account_id, transaction_type, amount, balance_after, related_account_id, initiated_by_employee_id, description, created_at)
VALUES
    -- jdoe checking
    (1, 'DEPOSIT',      2000.00, 2000.00, NULL, NULL, 'Paycheck',               '2026-11-01 09:00'),
    (1, 'WITHDRAWAL',    150.00, 1850.00, NULL, NULL, 'ATM withdrawal',         '2026-11-05 18:30'),
    (1, 'TRANSFER_OUT',  500.00, 1350.00, 2,    NULL, 'To savings',             '2026-11-10 12:00'),
    (1, 'TRANSFER_OUT',  250.00, 1100.00, 3,    NULL, 'Rent split to Alice',    '2026-11-15 08:15'),
    -- jdoe savings
    (2, 'DEPOSIT',      1000.00, 1000.00, NULL, NULL, 'Opening deposit',        '2026-11-01 09:05'),
    (2, 'TRANSFER_IN',   500.00, 1500.00, 1,    NULL, 'From checking',          '2026-11-10 12:00'),
    -- asmith checking
    (3, 'DEPOSIT',       800.00,  800.00, NULL, NULL, 'Opening deposit',        '2026-11-02 10:00'),
    (3, 'TRANSFER_IN',   250.00, 1050.00, 1,    NULL, 'Rent split from John',   '2026-11-15 08:15'),
    (3, 'WITHDRAWAL',     60.25,  989.75, NULL, NULL, 'Groceries',              '2026-11-18 17:45'),
    -- bwong checking, with an employee wire transfer to dpatel
    (4, 'DEPOSIT',      5000.00, 5000.00, NULL, NULL, 'Opening deposit',        '2026-11-03 11:00'),
    (4, 'TRANSFER_OUT', 4800.00,  200.00, 6,    1,    'Wire transfer by phone', '2026-11-20 14:00'),
    -- cgarcia savings, closed
    (5, 'DEPOSIT',       100.00,  100.00, NULL, NULL, 'Opening deposit',        '2026-10-01 09:00'),
    (5, 'WITHDRAWAL',    100.00,    0.00, NULL, NULL, 'Closing withdrawal',     '2026-10-15 09:00'),
    -- dpatel checking
    (6, 'DEPOSIT',       300.00,  300.00, NULL, NULL, 'Opening deposit',        '2026-11-04 13:00'),
    (6, 'TRANSFER_IN',  4800.00, 5100.00, 4,    1,    'Wire transfer received', '2026-11-20 14:00');
