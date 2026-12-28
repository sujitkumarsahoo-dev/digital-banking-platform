CREATE TABLE account_freezes (
                                 id              BIGSERIAL    PRIMARY KEY,
                                 account_id      BIGINT       NOT NULL REFERENCES accounts (id),
                                 reason          VARCHAR(30)  NOT NULL,
                                 note            VARCHAR(500),
                                 frozen_by       BIGINT       NOT NULL,          -- user id from the JWT
                                 frozen_by_name  VARCHAR(160) NOT NULL,
                                 frozen_at       TIMESTAMP    NOT NULL DEFAULT NOW(),
                                 unfrozen_at     TIMESTAMP                       -- empty while the account is frozen
);

CREATE INDEX idx_account_freezes_account ON account_freezes (account_id);

-- Only ever inserted into, never updated or deleted
CREATE TABLE admin_audit_log (
                                 id          BIGSERIAL    PRIMARY KEY,
                                 actor_id    BIGINT       NOT NULL,
                                 actor_name  VARCHAR(160) NOT NULL,
                                 action      VARCHAR(30)  NOT NULL,
                                 target      VARCHAR(50)  NOT NULL,              -- such as an account number
                                 detail      VARCHAR(600),
                                 created_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);