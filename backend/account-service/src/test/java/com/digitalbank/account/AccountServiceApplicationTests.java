package com.digitalbank.account;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@Disabled("Starts the full app and needs PostgreSQL + env variables. "
        + "Replace with a Testcontainers integration test once Docker is back (see roadmap notes).")
class AccountServiceApplicationTests {

    @Test
    void contextLoads() {
    }
}