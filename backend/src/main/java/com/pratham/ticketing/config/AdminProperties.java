package com.pratham.ticketing.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Credentials of the admin account created on startup. Leave blank to skip. */
@ConfigurationProperties("app.admin")
public record AdminProperties(String email, String password) {
}
