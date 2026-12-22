package com.suvadhari.familyapi.support;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * One real PostgreSQL server (embedded binaries, no Docker) for the whole test run. Flyway applies
 * the real migrations, and Hibernate validates the entities against the resulting schema.
 *
 * <p>Like production, the database is shared with admin_api: before the application starts,
 * {@code public} already holds admin_api-like objects, including a Flyway history and a decoy
 * {@code family_groups} table with unrelated columns. family_api must work entirely in its own
 * {@code family} schema and leave them alone (see SchemaIsolationTest).
 */
public abstract class EmbeddedPostgresSupport {

    private static final EmbeddedPostgres POSTGRES = start();

    private static EmbeddedPostgres start() {
        try {
            EmbeddedPostgres pg = EmbeddedPostgres.builder().start();
            simulateAdminApiObjects(pg);
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    pg.close();
                } catch (IOException ignored) {
                    // shutting down anyway
                }
            }));
            return pg;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not start embedded PostgreSQL", e);
        }
    }

    private static void simulateAdminApiObjects(EmbeddedPostgres pg) {
        try (Connection c = pg.getPostgresDatabase().getConnection(); Statement s = c.createStatement()) {
            s.execute("CREATE TABLE public.flyway_schema_history (installed_rank INT PRIMARY KEY, version VARCHAR(50), "
                    + "description VARCHAR(200) NOT NULL)");
            s.execute("INSERT INTO public.flyway_schema_history VALUES (1, '1', 'core schema (admin_api)')");
            s.execute("CREATE TABLE public.users (user_id UUID PRIMARY KEY, first_name VARCHAR(100) NOT NULL)");
            s.execute("CREATE TABLE public.family_groups (legacy_id INT PRIMARY KEY, note TEXT)");
        } catch (SQLException e) {
            throw new IllegalStateException("Could not prepare the shared database", e);
        }
    }

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> POSTGRES.getJdbcUrl("postgres", "postgres"));
        registry.add("spring.datasource.username", () -> "postgres");
        registry.add("spring.datasource.password", () -> "");
    }
}
