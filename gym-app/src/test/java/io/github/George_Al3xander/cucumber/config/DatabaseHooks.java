package io.github.George_Al3xander.cucumber.config;

import io.cucumber.java.Before;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

public class DatabaseHooks {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Before
    public void cleanDatabase() {
        jdbcTemplate.execute("SET REFERENTIAL_INTEGRITY FALSE");

        jdbcTemplate.queryForList(
                """
                        SELECT TABLE_NAME
                        FROM INFORMATION_SCHEMA.TABLES
                        WHERE TABLE_SCHEMA = 'PUBLIC'
                          AND TABLE_TYPE = 'BASE TABLE'
                          AND UPPER(TABLE_NAME) <> 'FLYWAY_SCHEMA_HISTORY'
                        """
        ).forEach(row -> {
            String tableName = (String) row.get("TABLE_NAME");

            jdbcTemplate.execute(
                    "TRUNCATE TABLE \"" + tableName + "\""
            );
        });

        jdbcTemplate.execute("SET REFERENTIAL_INTEGRITY TRUE");
    }
}
