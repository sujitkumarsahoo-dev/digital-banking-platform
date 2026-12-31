package com.digitalbank.auth.service;

import com.digitalbank.auth.entity.OtpChannel;
import com.digitalbank.auth.entity.OtpPurpose;
import com.digitalbank.auth.entity.User;
import com.digitalbank.auth.entity.UserStatus;
import com.digitalbank.auth.repository.UserRepository;
import com.digitalbank.auth.sender.OtpSender;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Codes that approve something a logged-in customer is doing, such as adding a payee. */
@Service
@RequiredArgsConstructor
public class ApprovalOtpService {

    private final OtpService otpService;
    private final UserRepository userRepository;
    private final List<OtpSender> senders;

    /** Always to the mobile number we have on file, never to one from the request. */
    public void send(Long customerId, OtpPurpose purpose, String context) {
        checkPurpose(purpose);
        String mobile = mobileOf(customerId);
        String code = otpService.issue(mobile, OtpChannel.SMS, purpose, context);
        smsSender().send(mobile, code, purpose);
    }

    public void verify(Long customerId, OtpPurpose purpose, String context, String code) {
        checkPurpose(purpose);
        otpService.verify(mobileOf(customerId), purpose, context, code);
    }

    // ---------- private helpers ----------

    /** Login, sign-up and unlock codes have their own public API. */
    private void checkPurpose(OtpPurpose purpose) {
        if (!purpose.isApproval()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This purpose can't be used here.");
        }
    }

    private String mobileOf(Long customerId) {
        return userRepository.findById(customerId)
                .filter(user -> user.getStatus() == UserStatus.ACTIVE)
                .map(User::getMobile)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "This customer can't use the service."));
    }

    private OtpSender smsSender() {
        return senders.stream()
                .filter(sender -> sender.channel() == OtpChannel.SMS)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No SMS sender"));
    }
}