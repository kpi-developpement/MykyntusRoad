package com.mykyntus.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.List;

/**
 * Hibernate ("ddl-auto: update") creates CHECK constraints listing the enum values when a table is
 * first created, but never updates them. New enum values (roles, sections, field types...) would then
 * be rejected by PostgreSQL. This removes those constraints at startup (the enums are validated in Java).
 */
@Slf4j
@Component
@Order(0)
@RequiredArgsConstructor
public class SchemaPatcher implements ApplicationRunner {

    private static final List<String> ENUM_CHECKS = List.of(
            "app_user:app_user_role_check",
            "app_field:app_field_section_check",
            "app_field:app_field_type_check",
            "source_column:source_column_source_check",
            "import_batch:import_batch_source_check",
            "dossier_event:dossier_event_type_check",
            "dossier_event:dossier_event_section_check",
            "dossier_worker:dossier_worker_team_check");

    private final DataSource dataSource;
    private final JdbcTemplate jdbc;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        // the planification role was removed: its accounts become J pilots
        int moved = jdbc.update("UPDATE app_user SET role = 'PILOTE_J' WHERE role = ?", com.mykyntus.entity.Role.LEGACY_PLANIFICATION);
        if (moved > 0) {
            log.info("{} planification account(s) converted to PILOTE_J", moved);
        }
        try (Connection connection = dataSource.getConnection()) {
            if (!"PostgreSQL".equalsIgnoreCase(connection.getMetaData().getDatabaseProductName())) {
                return;
            }
        }
        dropSingleEpsUnique();
        // imports look a dossier up by its EPS whatever its case: upper(id_externe) must be indexed
        jdbc.execute("CREATE INDEX IF NOT EXISTS idx_dossier_eps_upper ON dossier (upper(id_externe))");
        for (String entry : ENUM_CHECKS) {
            String[] parts = entry.split(":");
            jdbc.execute("ALTER TABLE IF EXISTS " + parts[0] + " DROP CONSTRAINT IF EXISTS " + parts[1]);
        }
        log.info("Enum check constraints removed (enums are validated by the application)");
    }

    /**
     * A dossier used to be identified by its EPS alone (unique id_externe). It is now EPS + date (the same EPS
     * on another date is a new version): the old one-column unique constraint / index is removed.
     */
    private void dropSingleEpsUnique() {
        List<String> constraints = jdbc.queryForList("""
                SELECT con.conname FROM pg_constraint con
                JOIN pg_class rel ON rel.oid = con.conrelid
                JOIN pg_attribute att ON att.attrelid = rel.oid AND att.attnum = con.conkey[1]
                WHERE rel.relname = 'dossier' AND con.contype = 'u'
                  AND array_length(con.conkey, 1) = 1 AND att.attname = 'id_externe'""", String.class);
        for (String name : constraints) {
            jdbc.execute("ALTER TABLE dossier DROP CONSTRAINT IF EXISTS \"" + name.replace("\"", "") + "\"");
            log.info("Unique constraint {} on dossier.id_externe removed (dossier = EPS + date)", name);
        }
        List<String> indexes = jdbc.queryForList("""
                SELECT ic.relname FROM pg_index ix
                JOIN pg_class ic ON ic.oid = ix.indexrelid
                JOIN pg_class rel ON rel.oid = ix.indrelid
                JOIN pg_attribute att ON att.attrelid = rel.oid AND att.attnum = ix.indkey[0]
                WHERE rel.relname = 'dossier' AND ix.indisunique AND NOT ix.indisprimary
                  AND ix.indnatts = 1 AND att.attname = 'id_externe'""", String.class);
        for (String name : indexes) {
            jdbc.execute("DROP INDEX IF EXISTS \"" + name.replace("\"", "") + "\"");
            log.info("Unique index {} on dossier.id_externe removed (dossier = EPS + date)", name);
        }
    }
}
