package com.digitalbank.transaction.util;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class RupeesTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            500        | ₹500
            50000      | ₹50,000
            200000     | ₹2,00,000
            12345678.5 | ₹1,23,45,678.50
            """)
    void writesAmountsTheIndianWay(BigDecimal amount, String expected) {
        assertThat(Rupees.format(amount)).isEqualTo(expected);
    }
}