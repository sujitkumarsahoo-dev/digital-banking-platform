package com.digitalbank.auth.service;

import com.digitalbank.auth.dto.SendOtpRequest;
import com.digitalbank.auth.entity.OtpChannel;
import com.digitalbank.auth.entity.OtpPurpose;
import com.digitalbank.auth.entity.User;
import com.digitalbank.auth.entity.UserStatus;
import com.digitalbank.auth.exception.DuplicateResourceException;
import com.digitalbank.auth.repository.UserRepository;
import com.digitalbank.auth.sender.OtpSender;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class OtpDeliveryService {

    private final OtpService otpService;
    private final UserRepository userRepository;
    private final List<OtpSender> senders;   // Spring injects every OtpSender bean

    public void send(SendOtpRequest request) {
        String destination = request.destination().trim().toLowerCase();
        OtpChannel channel = destination.contains("@") ? OtpChannel.EMAIL : OtpChannel.SMS;
        OtpPurpose purpose = request.purpose();

        if (purpose.isApproval()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This code can't be requested here.");
        }
        if (purpose == OtpPurpose.REGISTER) {
            if (channel != OtpChannel.SMS) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Registration codes are sent to a mobile number.");
            }
            if (userRepository.existsByMobile(destination)) {
                throw new DuplicateResourceException("An account already exists. Please sign in.");
            }
        } else if (findActiveUser(destination).isEmpty()) {
            return;   // unknown account: send nothing, but reply the same way (no user enumeration)
        }

        String code = otpService.issue(destination, channel, purpose);
        senderFor(channel).send(destination, code, purpose);
    }

    private Optional<User> findActiveUser(String destination) {
        Optional<User> user = destination.contains("@")
                ? userRepository.findByEmail(destination)
                : userRepository.findByMobile(destination);
        return user.filter(u -> u.getStatus() == UserStatus.ACTIVE);
    }

    private OtpSender senderFor(OtpChannel channel) {
        return senders.stream()
                .filter(s -> s.channel() == channel)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No sender for " + channel));
    }
}