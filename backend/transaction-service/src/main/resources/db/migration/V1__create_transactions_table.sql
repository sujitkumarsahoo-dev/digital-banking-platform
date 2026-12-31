-- The history of every deposit, withdrawal and transfer, including the failed ones.
CREATE TABLE transactions (
                              id                  BIGSERIAL      PRIMARY KEY,
                              reference           VARCHAR(30)    NOT NULL UNIQUE,   -- shown to the customer
                              user_id             BIGINT         NOT NULL,
                              idempotency_key     VARCHAR(64)    NOT NULL,          -- sent by the customer's app
                              type                VARCHAR(12)    NOT NULL,
                              from_account        VARCHAR(12),
                              to_account          VARCHAR(12),
                              amount              NUMERIC(15, 2) NOT NULL,
                              status              VARCHAR(10)    NOT NULL,
                              failure_reason      VARCHAR(255),
                              pan_required        BOOLEAN        NOT NULL DEFAULT FALSE,
                              from_balance_after  NUMERIC(15, 2),
                              to_balance_after    NUMERIC(15, 2),
                              created_at          TIMESTAMPTZ    NOT NULL,
                              updated_at          TIMESTAMPTZ    NOT NULL,
                              CONSTRAINT uq_transactions_user_key UNIQUE (user_id, idempotency_key),
                              CONSTRAINT ck_transactions_amount CHECK (amount > 0)
);

CREATE INDEX idx_transactions_user_created ON transactions (user_id, created_at DESC);