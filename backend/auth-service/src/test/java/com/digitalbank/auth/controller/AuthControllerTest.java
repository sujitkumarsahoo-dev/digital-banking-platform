package com.digitalbank.auth.controller;

import com.digitalbank.auth.config.JwtConfig;
import com.digitalbank.auth.config.SecurityConfig;
import com.digitalbank.auth.dto.LoginResponse;
import com.digitalbank.auth.exception.AccountLockedException;
import com.digitalbank.auth.exception.InvalidCredentialsException;
import com.digitalbank.auth.service.LoginResult;
import com.digitalbank.auth.service.OtpDeliveryService;
import com.digitalbank.auth.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AuthController.class,
        properties = "app.jwt.secret=test-secret-that-is-definitely-longer-than-32-bytes")
@Import({SecurityConfig.class, JwtConfig.class})
class AuthControllerTest {

    private static final String BASE = "/api/v1/auth";

    @Autowired MockMvc mockMvc;

    @MockitoBean UserService userService;
    @MockitoBean OtpDeliveryService otpDeliveryService;

    // ---------- validation (the service is never reached) ----------

    @Test
    void register_withInvalidMobile_returns400WithFieldError() throws Exception {
        String body = """
                { "firstName": "Riya", "lastName": "Sharma", "email": "riya@example.com",
                  "mobile": "12345", "password": "Test@1234" }
                """;

        mockMvc.perform(post(BASE + "/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.mobile").exists());

        verify(userService, never()).register(any());
    }

    @Test
    void register_withWeakPassword_returns400() throws Exception {
        String body = """
                { "firstName": "Riya", "lastName": "Sharma", "email": "riya@example.com",
                  "mobile": "8899001122", "password": "password" }
                """;

        mockMvc.perform(post(BASE + "/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void anyEndpoint_withBrokenJson_returns400() throws Exception {
        mockMvc.perform(post(BASE + "/login").contentType(MediaType.APPLICATION_JSON).content("{ \"identifier\": oops }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Request body is not valid JSON."));
    }

    @Test
    void sendOtp_withInvalidDestination_returns400() throws Exception {
        mockMvc.perform(post(BASE + "/otp/send").contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"destination\": \"12345\", \"purpose\": \"LOGIN\" }"))
                .andExpect(status().isBadRequest());

        verify(otpDeliveryService, never()).send(any());
    }

    // ---------- login and the refresh cookie ----------

    @Test
    void login_success_returnsTokenAndHttpOnlyCookie() throws Exception {
        when(userService.login(any())).thenReturn(
                new LoginResult(new LoginResponse("access-token", "Bearer", 900), "refresh-token"));

        mockMvc.perform(post(BASE + "/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"identifier\": \"amit.patel@example.com\", \"password\": \"Test@1234\" }"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access-token"))
                .andExpect(header().string("Set-Cookie", containsString("refresh_token=refresh-token")))
                .andExpect(header().string("Set-Cookie", containsString("HttpOnly")))
                .andExpect(header().string("Set-Cookie", containsString("SameSite=Strict")));
    }

    @Test
    void login_wrongPassword_returns401WithOneMessage() throws Exception {
        when(userService.login(any())).thenThrow(new InvalidCredentialsException());

        mockMvc.perform(post(BASE + "/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"identifier\": \"amit.patel@example.com\", \"password\": \"Wrong@123\" }"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid mobile/email or password."));
    }

    @Test
    void login_lockedAccount_returns423() throws Exception {
        when(userService.login(any())).thenThrow(new AccountLockedException());

        mockMvc.perform(post(BASE + "/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"identifier\": \"amit.patel@example.com\", \"password\": \"Test@1234\" }"))
                .andExpect(status().isLocked());
    }

    @Test
    void refresh_withoutCookie_returns401() throws Exception {
        mockMvc.perform(post(BASE + "/refresh"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logout_returns204AndDeletesCookie() throws Exception {
        mockMvc.perform(post(BASE + "/logout"))
                .andExpect(status().isNoContent())
                .andExpect(header().string("Set-Cookie", containsString("Max-Age=0")));
    }

    @Test
    void sendOtp_validRequest_returns202() throws Exception {
        mockMvc.perform(post(BASE + "/otp/send").contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"destination\": \"amit.patel@example.com\", \"purpose\": \"LOGIN\" }"))
                .andExpect(status().isAccepted());

        verify(otpDeliveryService).send(any());
    }

    // ---------- security on /me ----------

    @Test
    void me_withoutToken_returns401() throws Exception {
        mockMvc.perform(get(BASE + "/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void me_withToken_usesTheIdFromTheToken() throws Exception {
        mockMvc.perform(get(BASE + "/me").with(jwt().jwt(token -> token.subject("1"))))
                .andExpect(status().isOk());

        verify(userService).getProfile(1L);   // the id comes from the token, never from the URL (no IDOR)
    }
}