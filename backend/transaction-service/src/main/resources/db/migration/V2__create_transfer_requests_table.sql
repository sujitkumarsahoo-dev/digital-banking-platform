-- A transfer the customer has started but not confirmed yet. No money has moved.
CREATE TABLE transfer_requests (
                                   id             BIGSERIAL      PRIMARY KEY,
                                   reference      VARCHAR(30)    NOT NULL UNIQUE,    -- the transaction gets the same reference
                                   user_id        BIGINT         NOT NULL,
                                   from_account   VARCHAR(12)    NOT NULL,
                                   to_account     VARCHAR(12)    NOT NULL,
                                   receiver_name  VARCHAR(160)   NOT NULL,           -- partly hidden
                                   amount         NUMERIC(15, 2) NOT NULL,
                                   trusted        BOOLEAN        NOT NULL,           -- false = only the small daily limit
                                   status         VARCHAR(10)    NOT NULL,
                                   created_at     TIMESTAMPTZ    NOT NULL,
                                   expires_at     TIMESTAMPTZ    NOT NULL,
                                   CONSTRAINT ck_transfer_requests_amount CHECK (amount > 0)
);

-- Filled only for transfers
ALTER TABLE transactions ADD COLUMN receiver_name VARCHAR(160);
ALTER TABLE transactions ADD COLUMN new_receiver BOOLEAN NOT NULL DEFAULT FALSE;