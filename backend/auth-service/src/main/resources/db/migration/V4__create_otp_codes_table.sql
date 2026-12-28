CREATE TABLE otp_codes (
                           id           BIGSERIAL    PRIMARY KEY,
                           destination  VARCHAR(100) NOT NULL,   -- mobile number or email
                           channel      VARCHAR(10)  NOT NULL,   -- SMS or EMAIL
                           purpose      VARCHAR(20)  NOT NULL,   -- REGISTER, LOGIN, UNLOCK
                           code_hash    VARCHAR(100) NOT NULL,   -- BCrypt hash (60 chars)
                           expires_at   TIMESTAMP    NOT NULL,
                           attempts     INT          NOT NULL DEFAULT 0,
                           used         BOOLEAN      NOT NULL DEFAULT FALSE,
                           created_at   TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_otp_codes_lookup ON otp_codes (destination, purpose, created_at);