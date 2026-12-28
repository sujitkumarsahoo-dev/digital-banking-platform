CREATE TABLE kyc_applications (
                                  id              BIGSERIAL    PRIMARY KEY,
                                  user_id         BIGINT       NOT NULL,          -- from the JWT; no foreign key (users live in auth_db)
                                  date_of_birth   DATE         NOT NULL,
                                  father_name     VARCHAR(100) NOT NULL,
                                  mother_name     VARCHAR(100) NOT NULL,
                                  address_line    VARCHAR(200) NOT NULL,
                                  pincode         VARCHAR(6)   NOT NULL,
                                  city            VARCHAR(60)  NOT NULL,
                                  state           VARCHAR(60)  NOT NULL,
                                  aadhaar_last4   VARCHAR(4)   NOT NULL,          -- never the full number
                                  pan             VARCHAR(10),                    -- optional
                                  marital_status  VARCHAR(10)  NOT NULL,
                                  pep             BOOLEAN      NOT NULL,
                                  income_source   VARCHAR(20)  NOT NULL,
                                  status          VARCHAR(20)  NOT NULL,
                                  created_at      TIMESTAMP    NOT NULL DEFAULT NOW(),
                                  updated_at      TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_kyc_applications_user ON kyc_applications (user_id);