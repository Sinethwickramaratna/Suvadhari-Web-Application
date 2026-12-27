package com.suvadhari.familyapi.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import com.suvadhari.familyapi.model.Gender;
import com.suvadhari.familyapi.support.ApiTestSupport;

import org.junit.jupiter.api.Test;

/**
 * family_api shares the suvadhari database with admin_api but owns only the "family" schema:
 * its tables, trigger and migration history live there, and admin_api's objects in "public"
 * (simulated by EmbeddedPostgresSupport) are never read or changed.
 */
class SchemaIsolationTest extends ApiTestSupport {

    private List<String> tablesIn(String schema) {
        return jdbc.queryForList("select table_name from information_schema.tables where table_schema = ? order by 1",
                String.class, schema);
    }

    @Test
    void everythingOfThisServiceLivesInTheFamilySchema() {
        assertThat(tablesIn("family")).containsExactlyInAnyOrder("family_groups", "family_members",
                "family_relationships", "family_invitations", "family_audit_events", "notification_outbox",
                "flyway_schema_history");
        // Flyway also records a "schema creation" row (no version) when it creates the schema itself.
        assertThat(jdbc.queryForList("select version from family.flyway_schema_history where success and version is not null",
                String.class)).containsExactly("1", "2", "3");
        assertThat(jdbc.queryForObject("select n.nspname from pg_proc p join pg_namespace n on n.oid = p.pronamespace "
                + "where p.proname = 'family_audit_events_append_only'", String.class)).isEqualTo("family");
        assertThat(jdbc.queryForObject("show search_path", String.class)).isEqualTo("family");
    }

    @Test
    void adminApiObjectsInPublicAreLeftUntouched() throws Exception {
        Patient kasun = patient("Kasun", "Perera", Gender.MALE);
        createGroup(kasun, "Perera family"); // writes through JPA, native SQL and the audit JdbcTemplate

        assertThat(tablesIn("public")).containsExactlyInAnyOrder("flyway_schema_history", "users", "family_groups");
        assertThat(jdbc.queryForList("select description from public.flyway_schema_history", String.class))
                .containsExactly("core schema (admin_api)");
        assertThat(jdbc.queryForObject("select count(*) from public.family_groups", Long.class)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from family.family_groups", Long.class)).isEqualTo(1);
    }
}
