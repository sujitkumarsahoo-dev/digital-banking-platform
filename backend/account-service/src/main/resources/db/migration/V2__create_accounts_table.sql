CREATE SEQUENCE account_number_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE accounts (
                          id              BIGSERIAL      PRIMARY KEY,
                          account_number  VARCHAR(12)    NOT NULL UNIQUE,
                          user_id         BIGINT         NOT NULL,
                          type            VARCHAR(10)    NOT NULL,
                          balance         NUMERIC(15, 2) NOT NULL DEFAULT 0,
                          status          VARCHAR(10)    NOT NULL,
                          version         BIGINT         NOT NULL DEFAULT 0,
                          created_at      TIMESTAMP      NOT NULL DEFAULT NOW(),
                          updated_at      TIMESTAMP      NOT NULL DEFAULT NOW(),
                          CONSTRAINT uq_accounts_user_type UNIQUE (user_id, type),
                          CONSTRAINT ck_accounts_balance_not_negative CHECK (balance >= 0)
);
