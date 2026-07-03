CREATE TABLE app_user (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    email NVARCHAR(255) NOT NULL,
    password_hash NVARCHAR(255) NOT NULL,
    name NVARCHAR(255) NOT NULL,
    phone NVARCHAR(50) NULL,
    created_at DATETIME2 NOT NULL,
    CONSTRAINT uq_app_user_email UNIQUE (email)
);

CREATE TABLE service (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    name NVARCHAR(255) NOT NULL,
    duration_min INT NOT NULL,
    price_cents INT NOT NULL,
    active BIT NOT NULL DEFAULT 1
);

CREATE TABLE business_hours (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    weekday INT NOT NULL,
    start_time NVARCHAR(5) NOT NULL,
    end_time NVARCHAR(5) NOT NULL
);

CREATE TABLE blocked_date (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    date DATE NOT NULL,
    reason NVARCHAR(255) NULL,
    CONSTRAINT uq_blocked_date_date UNIQUE (date)
);

CREATE TABLE appointment (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    user_id BIGINT NOT NULL,
    service_id BIGINT NOT NULL,
    start_at DATETIME2 NOT NULL,
    end_at DATETIME2 NOT NULL,
    status NVARCHAR(20) NOT NULL,
    created_at DATETIME2 NOT NULL,
    CONSTRAINT fk_appointment_user FOREIGN KEY (user_id) REFERENCES app_user (id),
    CONSTRAINT fk_appointment_service FOREIGN KEY (service_id) REFERENCES service (id)
);

CREATE INDEX idx_appointment_start_at ON appointment (start_at);
