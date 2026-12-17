package com.stayflow.stayflow;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DatabaseFixConfig implements CommandLineRunner {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Override
    public void run(String... args) {
        dropEmailUniqueIndex("properties");
        dropEmailUniqueIndex("users");
        try {
            jdbcTemplate.update(
                "UPDATE users u JOIN properties p ON u.property_id = p.id SET u.property_type = p.property_type WHERE u.property_type IS NULL"
            );
        } catch (Exception ignored) {}
    }

    private void dropEmailUniqueIndex(String tableName) {
        try {
            List<String> indexes = jdbcTemplate.queryForList(
                "SELECT DISTINCT INDEX_NAME FROM INFORMATION_SCHEMA.STATISTICS " +
                "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = 'email' AND NON_UNIQUE = 0 AND INDEX_NAME != 'PRIMARY'",
                String.class, tableName
            );
            for (String idx : indexes) {
                jdbcTemplate.execute("ALTER TABLE " + tableName + " DROP INDEX `" + idx + "`");
                System.out.println("Updated " + tableName + " index for multi-property email support: " + idx);
            }
        } catch (Exception ignored) {}
    }
}