-- The receiver sees the transfer in their own history too
ALTER TABLE transfer_requests ADD COLUMN receiver_user_id BIGINT;
ALTER TABLE transfer_requests ADD COLUMN sender_name VARCHAR(160);

ALTER TABLE transactions ADD COLUMN receiver_user_id BIGINT;
ALTER TABLE transactions ADD COLUMN sender_name VARCHAR(160);

CREATE INDEX idx_transactions_receiver_created ON transactions (receiver_user_id, created_at DESC);