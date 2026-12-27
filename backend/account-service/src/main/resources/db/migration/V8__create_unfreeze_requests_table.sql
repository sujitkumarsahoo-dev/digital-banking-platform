CREATE TABLE unfreeze_requests (
                                   id                 BIGSERIAL    PRIMARY KEY,
                                   account_id         BIGINT       NOT NULL REFERENCES accounts (id),
                                   reason             VARCHAR(500) NOT NULL,
                                   status             VARCHAR(10)  NOT NULL,
                                   requested_by       BIGINT       NOT NULL,
                                   requested_by_name  VARCHAR(160) NOT NULL,
                                   requested_at       TIMESTAMP    NOT NULL DEFAULT NOW(),
                                   decided_by         BIGINT,
                                   decided_by_name    VARCHAR(160),
                                   decision_note      VARCHAR(500),
                                   decided_at         TIMESTAMP,
                                   version            BIGINT       NOT NULL DEFAULT 0
);

-- Only one open request per account; decided ones don't count
CREATE UNIQUE INDEX uq_unfreeze_requests_pending ON unfreeze_requests (account_id) WHERE status = 'PENDING';