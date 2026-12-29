CREATE TABLE pincode_master (
                                pincode    VARCHAR(6)   PRIMARY KEY,
                                city       VARCHAR(60)  NOT NULL,
                                state      VARCHAR(60)  NOT NULL,
                                area_type  VARCHAR(5)   NOT NULL,
                                CONSTRAINT ck_pincode_master_area CHECK (area_type IN ('RURAL', 'URBAN'))
);

-- Decides the minimum balance. Set when the account is opened.
ALTER TABLE accounts ADD COLUMN area_type VARCHAR(5) NOT NULL DEFAULT 'RURAL';
ALTER TABLE accounts ADD CONSTRAINT ck_accounts_area CHECK (area_type IN ('RURAL', 'URBAN'));