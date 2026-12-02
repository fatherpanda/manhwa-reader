package com.fnthero.manhwa.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
@Slf4j
public class DatabaseMigrationConfig {

    @Bean
    public CommandLineRunner migrateDatabase(JdbcTemplate jdbcTemplate) {
        return args -> {
            log.info("Checking database schema for BookTag...");
            try {
                // H2/SQLite compatible SQL to add columns if not exists
                // In H2, we can use IF NOT EXISTS for columns
                log.info("Attempting to add missing columns to BOOK_TAG...");
                jdbcTemplate.execute("ALTER TABLE BOOK_TAG ADD COLUMN IF NOT EXISTS GROUP_IDX INT DEFAULT 0");
                jdbcTemplate.execute("ALTER TABLE BOOK_TAG ADD COLUMN IF NOT EXISTS VERSION INT DEFAULT 0");
                log.info("Database migration for BOOK_TAG completed successfully.");
            } catch (Exception e) {
                log.warn("Database migration notice (it might be already updated or use different DB): "
                        + e.getMessage());
            }
        };
    }
}
