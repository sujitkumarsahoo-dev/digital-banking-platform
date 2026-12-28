package com.digitalbank.account.exception;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    private int statusFor(String sqlState) {
        SQLException cause = new SQLException("database error", sqlState);
        return handler.handleDataIntegrity(new DataIntegrityViolationException("failed", cause)).getStatus();
    }

    @Test
    void duplicateRow_returns409() {
        assertThat(statusFor("23505")).isEqualTo(409);
    }

    @Test
    void otherDatabaseRule_returns500() {
        assertThat(statusFor("23502")).isEqualTo(500);        // a required column was empty
    }
}