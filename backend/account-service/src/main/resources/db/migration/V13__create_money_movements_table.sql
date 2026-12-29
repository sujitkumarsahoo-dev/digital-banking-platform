-- One row for every time money really moved. Only inserted into, never updated.
CREATE TABLE money_movements (
                                 id                  BIGSERIAL      PRIMARY KEY,
                                 idempotency_key     VARCHAR(64)    NOT NULL,
                                 type                VARCHAR(12)    NOT NULL,
                                 user_id             BIGINT         NOT NULL,                 -- the customer who asked for it
                                 from_account_id     BIGINT         REFERENCES accounts (id), -- empty for a deposit
                                 to_account_id       BIGINT         REFERENCES accounts (id), -- empty for a withdrawal
                                 amount              NUMERIC(15, 2) NOT NULL,
                                 from_balance_after  NUMERIC(15, 2),
                                 to_balance_after    NUMERIC(15, 2),
                                 created_at          TIMESTAMP      NOT NULL DEFAULT NOW(),
                                 CONSTRAINT uq_money_movements_key UNIQUE (idempotency_key),
                                 CONSTRAINT ck_money_movements_amount CHECK (amount > 0),
                                 CONSTRAINT ck_money_movements_accounts CHECK (
                                     (type = 'DEPOSIT'    AND from_account_id IS NULL     AND to_account_id IS NOT NULL) OR
                                     (type = 'WITHDRAWAL' AND from_account_id IS NOT NULL AND to_account_id IS NULL) OR
                                     (type = 'TRANSFER'   AND from_account_id IS NOT NULL AND to_account_id IS NOT NULL
                                         AND from_account_id <> to_account_id)
                                     )
);

CREATE INDEX idx_money_movements_from ON money_movements (from_account_id);
CREATE INDEX idx_money_movements_to ON money_movements (to_account_id);