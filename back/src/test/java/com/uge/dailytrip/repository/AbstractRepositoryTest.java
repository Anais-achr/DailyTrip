package com.uge.dailytrip.repository;

import org.h2.jdbcx.JdbcDataSource;
import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;

import java.sql.Connection;

abstract class AbstractRepositoryTest {

    protected DSLContext dsl;
    private Connection connection;

    @BeforeEach
    void setUpDatabase() throws Exception {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:testdb;MODE=MySQL;DB_CLOSE_DELAY=-1");
        dataSource.setUser("sa");
        dataSource.setPassword("");

        connection = dataSource.getConnection();
        dsl = DSL.using(connection, SQLDialect.H2);

        try (var statement = connection.createStatement()) {
            statement.execute("DROP ALL OBJECTS");
        }

        ScriptUtils.executeSqlScript(connection, new ClassPathResource("db/schema.sql"));
        ScriptUtils.executeSqlScript(connection, new ClassPathResource("db/test-data.sql"));
    }

    @AfterEach
    void tearDownDatabase() throws Exception {
        if (connection != null && !connection.isClosed()) {
            connection.close();
        }
    }
}

