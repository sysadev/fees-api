-- Drop existing tables (from any prior ORM-driven schema) and recreate cleanly
DROP TABLE IF EXISTS anomalies CASCADE;
DROP TABLE IF EXISTS payments CASCADE;
DROP TABLE IF EXISTS invoices CASCADE;
DROP TABLE IF EXISTS students CASCADE;

-- Also drop old Postgres enums if they exist
DROP TYPE IF EXISTS anomaly_type CASCADE;
DROP TYPE IF EXISTS payment_method CASCADE;
DROP TYPE IF EXISTS invoice_status CASCADE;

-- Students
CREATE TABLE students (
    id            VARCHAR(50)  PRIMARY KEY,
    student_number VARCHAR(50) NOT NULL UNIQUE,
    name          VARCHAR(255) NOT NULL,
    email         VARCHAR(255) NOT NULL UNIQUE,
    program       VARCHAR(255) NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- Invoices
CREATE TABLE invoices (
    id             VARCHAR(50)    PRIMARY KEY,
    invoice_number VARCHAR(50)    NOT NULL UNIQUE,
    student_id     VARCHAR(50)    NOT NULL REFERENCES students(id),
    line_items     TEXT           NOT NULL DEFAULT '[]',
    total_amount   NUMERIC(20, 4) NOT NULL DEFAULT 0,
    paid_amount    NUMERIC(20, 4) NOT NULL DEFAULT 0,
    status         VARCHAR(20)    NOT NULL DEFAULT 'ISSUED',
    due_date       DATE           NOT NULL,
    issued_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_at     TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_invoices_student_id ON invoices(student_id);
CREATE INDEX idx_invoices_status     ON invoices(status);
CREATE INDEX idx_invoices_issued_at  ON invoices(issued_at);

-- Payments
CREATE TABLE payments (
    id              VARCHAR(50)    PRIMARY KEY,
    invoice_id      VARCHAR(50)    NOT NULL REFERENCES invoices(id),
    student_id      VARCHAR(50)    NOT NULL REFERENCES students(id),
    amount          NUMERIC(20, 4) NOT NULL,
    reference       VARCHAR(255)   NOT NULL UNIQUE,
    idempotency_key VARCHAR(255)   NOT NULL UNIQUE,
    method          VARCHAR(20)    NOT NULL,
    checksum        VARCHAR(64)    NOT NULL,
    paid_at         TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_payments_invoice_id ON payments(invoice_id);
CREATE INDEX idx_payments_student_id ON payments(student_id);
CREATE INDEX idx_payments_paid_at    ON payments(paid_at);

-- Anomalies
CREATE TABLE anomalies (
    id          VARCHAR(50) PRIMARY KEY,
    type        VARCHAR(30) NOT NULL,
    student_id  VARCHAR(50),
    invoice_id  VARCHAR(50),
    description TEXT        NOT NULL,
    explanation TEXT        NOT NULL,
    detected_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_anomalies_detected_at ON anomalies(detected_at);
