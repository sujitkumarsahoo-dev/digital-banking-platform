-- One row per customer, overwritten by each new code and deleted after the KYC is submitted
CREATE TABLE aadhaar_verifications (
                                       user_id       BIGINT       PRIMARY KEY,
                                       aadhaar_hash  VARCHAR(100) NOT NULL,          -- never the number itself
                                       code_hash     VARCHAR(100) NOT NULL,
                                       attempts      INT          NOT NULL DEFAULT 0,
                                       sent_at       TIMESTAMP    NOT NULL,
                                       verified_at   TIMESTAMP
);