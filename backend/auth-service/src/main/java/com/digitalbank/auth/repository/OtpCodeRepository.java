package com.digitalbank.auth.repository;

import com.digitalbank.auth.entity.OtpCode;
import com.digitalbank.auth.entity.OtpPurpose;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface OtpCodeRepository extends JpaRepository<OtpCode, Long> {

    /** The newest code for this destination and purpose (used or not). */
    Optional<OtpCode> findFirstByDestinationAndPurposeOrderByCreatedAtDesc(
            String destination, OtpPurpose purpose);

    /** Cancels all open codes, so only the newest one works. */
    @Modifying
    @Query("update OtpCode o set o.used = true " +
            "where o.destination = :destination and o.purpose = :purpose and o.used = false")
    int invalidateOpenCodes(@Param("destination") String destination,
                            @Param("purpose") OtpPurpose purpose);
}