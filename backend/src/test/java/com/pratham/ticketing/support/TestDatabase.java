package com.pratham.ticketing.support;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Integration tests run against a real PostgreSQL 16 started in Docker by Testcontainers, so nothing has to be
 * installed. Set TEST_DB_URL (plus TEST_DB_USERNAME / TEST_DB_PASSWORD) to use an existing database instead.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestDatabase {

    @Bean
    @ServiceConnection
    @ConditionalOnExpression("'${TEST_DB_URL:}'.isEmpty()")
    PostgreSQLContainer<?> postgres() {
        return new PostgreSQLContainer<>("postgres:16-alpine");
    }
}
