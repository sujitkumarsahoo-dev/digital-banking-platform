-- Only ever inserted into, never updated or deleted
CREATE TABLE kyc_audit_log (
                               id          BIGSERIAL    PRIMARY KEY,
                               kyc_id      BIGINT       NOT NULL REFERENCES kyc_applications (id),
                               actor_id    BIGINT       NOT NULL,          -- user id from the JWT
                               actor_name  VARCHAR(160) NOT NULL,
                               action      VARCHAR(30)  NOT NULL,
                               comment     VARCHAR(500),
                               created_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_kyc_audit_log_kyc ON kyc_audit_log (kyc_id);