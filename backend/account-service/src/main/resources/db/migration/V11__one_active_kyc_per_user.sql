-- Stops two simultaneous submissions; an expired application doesn't block a new one
CREATE UNIQUE INDEX uq_kyc_applications_active_user ON kyc_applications (user_id) WHERE status <> 'EXPIRED';