-- Drop existing tables if recreating
DROP TABLE IF EXISTS transaction_logs CASCADE;
DROP TABLE IF EXISTS loan_repayments CASCADE;
DROP TABLE IF EXISTS loans CASCADE;
DROP TABLE IF EXISTS users CASCADE;

-- Users table
CREATE TABLE users (
                       id BIGSERIAL PRIMARY KEY,
                       email VARCHAR(255) NOT NULL UNIQUE,
                       password VARCHAR(255) NOT NULL,
                       first_name VARCHAR(100) NOT NULL,
                       last_name VARCHAR(100) NOT NULL,
                       phone_number VARCHAR(20) NOT NULL UNIQUE,
                       national_id VARCHAR(50) UNIQUE,
                       role VARCHAR(50) NOT NULL,
                       status VARCHAR(50) NOT NULL,
                       address TEXT,
                       credit_limit DECIMAL(15, 2),
                       credit_score DECIMAL(5, 2),
                       created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                       updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_phone ON users(phone_number);
CREATE INDEX idx_users_role ON users(role);

-- Loans table
CREATE TABLE loans (
                       id BIGSERIAL PRIMARY KEY,
                       loan_number VARCHAR(50) NOT NULL UNIQUE,
                       customer_id BIGINT NOT NULL REFERENCES users(id),
                       principal_amount DECIMAL(15, 2) NOT NULL,
                       interest_rate DECIMAL(5, 2) NOT NULL,
                       tenure_months INTEGER NOT NULL,
                       total_amount DECIMAL(15, 2),
                       monthly_installment DECIMAL(15, 2),
                       outstanding_balance DECIMAL(15, 2),
                       paid_amount DECIMAL(15, 2) DEFAULT 0,
                       status VARCHAR(50) NOT NULL,
                       initiated_by BIGINT REFERENCES users(id),
                       initiated_at TIMESTAMP,
                       approved_by BIGINT REFERENCES users(id),
                       approved_at TIMESTAMP,
                       disbursed_at TIMESTAMP,
                       due_date TIMESTAMP,
                       purpose TEXT,
                       rejection_reason TEXT,
                       mpesa_transaction_id VARCHAR(100),
                       created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                       updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_loans_customer ON loans(customer_id);
CREATE INDEX idx_loans_status ON loans(status);
CREATE INDEX idx_loans_loan_number ON loans(loan_number);
CREATE INDEX idx_loans_due_date ON loans(due_date);

-- Loan Repayments table (WITH ALL REQUIRED COLUMNS)
CREATE TABLE loan_repayments (
                                 id BIGSERIAL PRIMARY KEY,
                                 loan_id BIGINT NOT NULL REFERENCES loans(id),
                                 amount DECIMAL(15, 2) NOT NULL,
                                 principal_paid DECIMAL(15, 2),
                                 interest_paid DECIMAL(15, 2),
                                 penalty_paid DECIMAL(15, 2),
                                 payment_date TIMESTAMP NOT NULL,
                                 payment_method VARCHAR(50) NOT NULL,
                                 transaction_reference VARCHAR(100),
                                 remarks TEXT,
                                 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                 updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_repayments_loan ON loan_repayments(loan_id);
CREATE INDEX idx_repayments_date ON loan_repayments(payment_date);

-- Transaction Logs table
CREATE TABLE transaction_logs (
                                  id BIGSERIAL PRIMARY KEY,
                                  transaction_type VARCHAR(100) NOT NULL,
                                  entity_type VARCHAR(100) NOT NULL,
                                  entity_id BIGINT NOT NULL,
                                  amount DECIMAL(15, 2),
                                  user_id BIGINT REFERENCES users(id),
                                  description TEXT,
                                  status VARCHAR(100),
                                  metadata TEXT,
                                  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_logs_entity ON transaction_logs(entity_type, entity_id);
CREATE INDEX idx_logs_user ON transaction_logs(user_id);
CREATE INDEX idx_logs_created ON transaction_logs(created_at);

-- Insert default admin user (password: Admin@123)
INSERT INTO users (email, password, first_name, last_name, phone_number, national_id, role, status, credit_limit, credit_score)
VALUES (
           'admin@loanapp.com',
           '$2a$10$Thg9FwDXhE7OcLLbbfAfJeO06Jq3EliEeu.pIbF4Wn2dFxWDqdSrm',
           'System',
           'Administrator',
           '254700000000',
           'ADMIN001',
           'ADMIN',
           'ACTIVE',
           0,
           0
       );

-- Insert sample loan officer (password: Officer@123)
INSERT INTO users (email, password, first_name, last_name, phone_number, national_id, role, status, credit_limit, credit_score)
VALUES (
           'officer@loanapp.com',
           '$2a$10$38THovzQ80eF7z/EN3W/vOKiouUiSaFM8wc.FLOEfn6NK6/afMGgm',
           'John',
           'Officer',
           '254700000001',
           'OFFICER001',
           'LOAN_OFFICER',
           'ACTIVE',
           0,
           0
       );

-- Insert sample approver (password: Approver@123)
INSERT INTO users (email, password, first_name, last_name, phone_number, national_id, role, status, credit_limit, credit_score)
VALUES (
           'approver@loanapp.com',
           '$2a$10$xarHXCtIzMugdIAkJ5hTfuHYqKZayp09HjVF1umxYPEONE6StJsXC',
           'Jane',
           'Approver',
           '254700000002',
           'APPROVER001',
           'APPROVER',
           'ACTIVE',
           0,
           0
       );