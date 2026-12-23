package com.digitalbank.auth.controller;

import com.digitalbank.auth.dto.*;
import com.digitalbank.auth.exception.InvalidRefreshTokenException;
import com.digitalbank.auth.service.LoginResult;
import com.digitalbank.auth.service.OtpDeliveryService;
import com.digitalbank.auth.service.UserService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "Sign-up, sign-in and session endpoints")
public class AuthController {

    private static final String REFRESH_COOKIE = "refresh_token";

    private final UserService userService;
    private final OtpDeliveryService otpDeliveryService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterResponse register(@Valid @RequestBody RegisterRequest request) {
        return userService.register(request);
    }

    @PostMapping("/register/verify-mobile")
    public Map<String, String> verifyMobile(@Valid @RequestBody OtpCodeRequest request) {
        userService.verifyMobileForRegistration(request);
        return Map.of("message", "Mobile verified. Please complete your details within 15 minutes.");
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return withRefreshCookie(userService.login(request));
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    public RegisterResponse me(@AuthenticationPrincipal Jwt jwt) {
        return userService.getProfile(Long.valueOf(jwt.getSubject()));
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new InvalidRefreshTokenException();
        }
        return withRefreshCookie(userService.refresh(refreshToken));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            userService.logout(refreshToken);
        }
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, buildCookie("", Duration.ZERO).toString())
                .build();
    }

    @PostMapping("/otp/send")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Map<String, String> sendOtp(@Valid @RequestBody SendOtpRequest request) {
        otpDeliveryService.send(request);
        return Map.of("message", "If the details are valid, a code has been sent.");
    }

    @PostMapping("/login/otp")
    public ResponseEntity<LoginResponse> loginWithOtp(@Valid @RequestBody OtpCodeRequest request) {
        return withRefreshCookie(userService.loginWithOtp(request));
    }

    @PostMapping("/unlock")
    public Map<String, String> unlock(@Valid @RequestBody OtpCodeRequest request) {
        userService.unlock(request);
        return Map.of("message", "Your account is unlocked. You can sign in now.");
    }

    // ---------- private helpers ----------

    private ResponseEntity<LoginResponse> withRefreshCookie(LoginResult result) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE,
                        buildCookie(result.refreshToken(), Duration.ofDays(1)).toString())
                .body(result.response());
    }

    /** One place for cookie settings, so setting and clearing always use the same path. */
    private ResponseCookie buildCookie(String value, Duration maxAge) {
        return ResponseCookie.from(REFRESH_COOKIE, value)
                .httpOnly(true)
                .secure(false)           // true in production (HTTPS)
                .sameSite("Strict")
                .path("/api/v1/auth")
                .maxAge(maxAge)          // ZERO = browser deletes the cookie
                .build();
    }
}