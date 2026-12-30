-- People a customer sends money to.
CREATE TABLE beneficiaries (
                               id              BIGSERIAL     PRIMARY KEY,
                               user_id         BIGINT        NOT NULL,      -- the customer who saved this payee
                               account_number  VARCHAR(12)   NOT NULL,
                               nickname        VARCHAR(50)   NOT NULL,
                               masked_name     VARCHAR(160)  NOT NULL,      -- such as A*** P****
                               created_at      TIMESTAMPTZ   NOT NULL,      -- the full transfer limit opens some time after this
                               CONSTRAINT uq_beneficiaries_user_account UNIQUE (user_id, account_number)
);