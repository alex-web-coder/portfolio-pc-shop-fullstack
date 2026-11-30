package com.alexwebcoder.pcshop;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Guards against Flyway silently not running, which Boot 4 allows when its starter is missing. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class FlywayMigrationTests {

    @Autowired
    private JdbcClient jdbc;

    @Test
    void appliesAllMigrations() {
        assertThat(jdbc.sql("select version from flyway_schema_history where success order by installed_rank")
                .query(String.class).list())
                .containsExactly("1", "2", "3");
    }

    @Test
    void seedsTheCatalogFromTheMocks() {
        assertThat(jdbc.sql("select count(*) from category").query(Integer.class).single()).isEqualTo(9);
        assertThat(jdbc.sql("select count(*) from product").query(Integer.class).single()).isEqualTo(49);
    }
}
