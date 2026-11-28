package com.uge.dailytrip;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import javax.sql.DataSource;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
public class DbConnectionTest {
    @Autowired
    DataSource dataSource;

    @Test
    void testConnection() throws SQLException {
        try (var connection = dataSource.getConnection()) {
            assertFalse(connection.isClosed());
        }
    }

    @Test
    void testMetaData() throws SQLException {
        try (var connection = dataSource.getConnection()) {
            var metaData = connection.getMetaData();

            assertNotNull(metaData.getDatabaseProductName());
            assertNotNull(metaData.getURL());
        }
    }

    @Test
    void testTransaction() throws SQLException {
        try (var connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            connection.createStatement().execute("SELECT 1");
            connection.rollback();
        }
    }
}
