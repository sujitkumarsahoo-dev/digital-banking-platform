-- After the deadline a PENDING transaction can't move money any more
ALTER TABLE transactions ADD COLUMN deadline TIMESTAMPTZ;
UPDATE transactions SET deadline = created_at + INTERVAL '5 minutes';
ALTER TABLE transactions ALTER COLUMN deadline SET NOT NULL;

-- Where we send the result when the customer didn't get it on the screen
ALTER TABLE transactions ADD COLUMN customer_email VARCHAR(255);

-- Small and fast: it holds only the few rows that the repair job looks for
CREATE INDEX idx_transactions_pending ON transactions (created_at) WHERE status = 'PENDING';