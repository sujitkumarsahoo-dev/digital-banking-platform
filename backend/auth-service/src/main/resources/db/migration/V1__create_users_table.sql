CREATE TABLE users (
                       id                  BIGSERIAL PRIMARY KEY,
                       first_name          VARCHAR(50)  NOT NULL,
                       middle_name         VARCHAR(50),
                       last_name           VARCHAR(50)  NOT NULL,
                       email               VARCHAR(100) NOT NULL UNIQUE,
                       mobile              VARCHAR(10)  NOT NULL UNIQUE,
                       password_hash       VARCHAR(100) NOT NULL,
                       role                VARCHAR(20)  NOT NULL DEFAULT 'CUSTOMER',
                       status              VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
                       email_verified      BOOLEAN      NOT NULL DEFAULT FALSE,
                       mobile_verified     BOOLEAN      NOT NULL DEFAULT FALSE,
                       created_at          TIMESTAMP    NOT NULL DEFAULT NOW(),
                       updated_at          TIMESTAMP    NOT NULL DEFAULT NOW()
);