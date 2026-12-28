CREATE TABLE kyc_check_results (
                                   id          BIGSERIAL    PRIMARY KEY,
                                   kyc_id      BIGINT       NOT NULL REFERENCES kyc_applications (id),
                                   check_name  VARCHAR(30)  NOT NULL,
                                   outcome     VARCHAR(10)  NOT NULL,
                                   detail      VARCHAR(200) NOT NULL,
                                   created_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);