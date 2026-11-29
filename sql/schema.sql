-- PostgreSQL schema for the banking app: customers, employees, accounts, transactions.
-- WARNING: re-running this script drops and recreates every table, which deletes all data.

-- Double quotes are required because the schema name has spaces and capital letters.
CREATE SCHEMA IF NOT EXISTS "Revature Banking App";
SET search_path TO "Revature Banking App";

DROP TABLE IF EXISTS transactions, accounts, employees, customers CASCADE;

CREATE TABLE customers (
    customer_id   SERIAL PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    first_name    VARCHAR(50)  NOT NULL,
    last_name     VARCHAR(50)  NOT NULL,
    email         VARCHAR(100) NOT NULL UNIQUE,
    phone         VARCHAR(20),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE employees (
    employee_id   SERIAL PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    first_name    VARCHAR(50)  NOT NULL,
    last_name     VARCHAR(50)  NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE accounts (
    account_id   SERIAL PRIMARY KEY,
    customer_id  INT           NOT NULL REFERENCES customers (customer_id),
    account_type VARCHAR(10)   NOT NULL CHECK (account_type IN ('CHECKING', 'SAVINGS')),
    balance      NUMERIC(15,2) NOT NULL DEFAULT 0 CHECK (balance >= 0),
    status       VARCHAR(10)   NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'FROZEN', 'CLOSED')),
    opened_at    TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE TABLE transactions (
    transaction_id           SERIAL PRIMARY KEY,
    account_id               INT           NOT NULL REFERENCES accounts (account_id),
    transaction_type         VARCHAR(15)   NOT NULL
        CHECK (transaction_type IN ('DEPOSIT', 'WITHDRAWAL', 'TRANSFER_IN', 'TRANSFER_OUT')),
    amount                   NUMERIC(15,2) NOT NULL CHECK (amount > 0),
    balance_after            NUMERIC(15,2) NOT NULL CHECK (balance_after >= 0),
    -- The other side of a transfer; NULL for deposits and withdrawals.
    related_account_id       INT REFERENCES accounts (account_id),
    -- Set when an employee performed it (wire transfer); NULL when the customer did.
    initiated_by_employee_id INT REFERENCES employees (employee_id),
    description              VARCHAR(255),
    created_at               TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX idx_accounts_customer ON accounts (customer_id);
-- Transaction history is always read per account, newest first, often filtered by date.
CREATE INDEX idx_transactions_account_date ON transactions (account_id, created_at DESC);
