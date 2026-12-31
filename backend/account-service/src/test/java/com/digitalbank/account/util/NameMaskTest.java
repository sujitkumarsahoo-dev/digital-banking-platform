package com.digitalbank.account.util;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class NameMaskTest {

    @ParameterizedTest
    @CsvSource({
            "Amit Patel, A*** P****",
            "Riya K Sharma, R*** K S*****",
            "Neha, N***"
    })
    void showsOnlyTheFirstLetters(String name, String expected) {
        assertThat(NameMask.mask(name)).isEqualTo(expected);
    }
}