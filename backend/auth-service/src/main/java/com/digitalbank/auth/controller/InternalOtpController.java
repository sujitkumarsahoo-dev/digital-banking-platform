package com.digitalbank.auth.controller;

import com.digitalbank.auth.dto.ApprovalOtpCheck;
import com.digitalbank.auth.dto.ApprovalOtpRequest;
import com.digitalbank.auth.service.ApprovalOtpService;
import com.digitalbank.auth.service.CustomerTokenReader;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** For our own services only. SecurityConfig asks for the scope otp.manage on /internal. */
@RestController
@RequestMapping("/internal/otp")
@RequiredArgsConstructor
@Tag(name = "Internal OTP", description = "Codes that approve a customer's action")
public class InternalOtpController {

    private static final String USER_TOKEN = "X-User-Token";

    private final ApprovalOtpService approvalOtpService;
    private final CustomerTokenReader customerTokenReader;

    @PostMapping("/send")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void send(@RequestHeader(name = USER_TOKEN, required = false) String customerToken,
                     @Valid @RequestBody ApprovalOtpRequest request) {
        approvalOtpService.send(customerTokenReader.customerId(customerToken), request.purpose(), request.context());
    }

    @PostMapping("/verify")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void verify(@RequestHeader(name = USER_TOKEN, required = false) String customerToken,
                       @Valid @RequestBody ApprovalOtpCheck request) {
        approvalOtpService.verify(customerTokenReader.customerId(customerToken),
                request.purpose(), request.context(), request.code());
    }
}