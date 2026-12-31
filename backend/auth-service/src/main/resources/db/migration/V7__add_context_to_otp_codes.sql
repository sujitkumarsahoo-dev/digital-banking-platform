-- What this code approves, such as a payee's account number. Empty for login, sign-up and unlock.
ALTER TABLE otp_codes ADD COLUMN context VARCHAR(100);