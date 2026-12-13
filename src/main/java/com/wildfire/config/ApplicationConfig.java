package com.wildfire.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Shared application configuration.
 * Enables scheduling for lightweight token-revocation cleanup.
 */
@Configuration
@EnableScheduling
public class ApplicationConfig {
}
