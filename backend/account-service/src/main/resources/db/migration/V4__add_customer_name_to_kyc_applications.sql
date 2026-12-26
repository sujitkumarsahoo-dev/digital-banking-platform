-- Copied from the JWT when the customer submits; empty for applications made before this change
ALTER TABLE kyc_applications ADD COLUMN customer_name VARCHAR(160);