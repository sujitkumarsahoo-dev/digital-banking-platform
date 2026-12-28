-- The original outcome is never changed; who, when and why are in kyc_audit_log
ALTER TABLE kyc_check_results ADD COLUMN overridden_outcome VARCHAR(10);