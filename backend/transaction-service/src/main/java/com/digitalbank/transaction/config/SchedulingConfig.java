package com.digitalbank.transaction.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on @Scheduled methods, such as the repair job. */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}