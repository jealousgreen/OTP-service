DROP TABLE IF EXISTS auth_tokens;
DROP TABLE IF EXISTS otp_codes;
DROP TABLE IF EXISTS otp_config;
DROP TABLE IF EXISTS users;
DROP TYPE IF EXISTS otp_status;
DROP TYPE IF EXISTS user_role;

CREATE TYPE user_role AS ENUM ('ADMIN', 'USER');
CREATE TYPE otp_status AS ENUM ('ACTIVE', 'EXPIRED', 'USED');

CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    login VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role user_role NOT NULL,
    email VARCHAR(255),
    phone VARCHAR(50),
    telegram_chat_id VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE otp_config (
    id SMALLINT PRIMARY KEY DEFAULT 1,
    code_length INT NOT NULL CHECK (code_length BETWEEN 4 AND 12),
    lifetime_seconds INT NOT NULL CHECK (lifetime_seconds BETWEEN 30 AND 86400),
    CONSTRAINT only_one_config CHECK (id = 1)
);

INSERT INTO otp_config (id, code_length, lifetime_seconds)
VALUES (1, 6, 300);

CREATE TABLE otp_codes (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    operation_id VARCHAR(255) NOT NULL,
    code_hash VARCHAR(255) NOT NULL,
    status otp_status NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT now(),
    expires_at TIMESTAMP NOT NULL,
    used_at TIMESTAMP
);

CREATE INDEX idx_otp_codes_user_operation_status
ON otp_codes(user_id, operation_id, status);

CREATE TABLE auth_tokens (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token VARCHAR(255) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_auth_tokens_token_expires_at
ON auth_tokens(token, expires_at);
