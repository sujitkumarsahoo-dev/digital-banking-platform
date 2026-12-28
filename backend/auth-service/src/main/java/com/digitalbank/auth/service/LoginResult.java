package com.digitalbank.auth.service;

import com.digitalbank.auth.dto.LoginResponse;

public record LoginResult(LoginResponse response, String refreshToken) {}