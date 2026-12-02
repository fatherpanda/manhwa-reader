
package com.fnthero.manhwa.config;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
public class SqliteConfig {
  @Autowired
  private DataSource dataSource;

//  @Bean
//  public CommandLineRunner initDatabase() {
//    return (args) -> {
//      JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
//      jdbcTemplate.execute("PRAGMA journal_mode=WAL;");
//      System.out.println("SQLite WAL 모드 활성화 완료.");
//    };
//  }
}
