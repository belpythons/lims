/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Properties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
// Tahap 2b: entity + repository platform ikut di-scan. Component scan platform
// diatur terpisah di config/PlatformIntegrationConfig (dengan pengecualian kelas
// yang bentrok) — jangan digabung ke sini.
@EntityScan(basePackages = {"com.badak.laboratory", "com.badaklng.platform"})
@EnableJpaRepositories(basePackages = {"com.badak.laboratory", "com.badaklng.platform"})
public class LaboratoryInventoryApplication {
    public static void main(String[] args) {
        System.setProperty("oracle.jdbc.timezoneAsRegion", "false");
        migrateXlimsToBlimsTables();
        SpringApplication.run(LaboratoryInventoryApplication.class, args);
    }

    /*
     * One-time, idempotent physical rename of the xlims_* tables to blims_*, run via a
     * plain JDBC connection BEFORE Spring/Hibernate starts. This has to happen before
     * SpringApplication.run(): with spring.jpa.hibernate.ddl-auto=update, Hibernate would
     * otherwise see the renamed @Table(name="blims_...") entities and auto-create empty
     * blims_* tables during context startup, orphaning the real data still sitting under
     * the old xlims_* names. Opening and closing our own connection here first is safe
     * because it happens strictly before Spring's own DataSource/HikariCP ever connects
     * (sequential, not concurrent, so no H2 file-lock conflict). Safe to run on every
     * boot/redeploy: each rename is guarded by IF EXISTS, so once done it's a no-op.
     */
    private static void migrateXlimsToBlimsTables() {
        Properties props = new Properties();
        try (InputStream in = LaboratoryInventoryApplication.class.getResourceAsStream("/application.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (Exception e) {
            System.out.println("[BlimsMigration] could not read application.properties, skipping: " + e.getMessage());
            return;
        }
        String url = props.getProperty("spring.datasource.url");
        String user = props.getProperty("spring.datasource.username", "sa");
        String pass = props.getProperty("spring.datasource.password", "");
        if (url == null) {
            System.out.println("[BlimsMigration] no spring.datasource.url configured, skipping");
            return;
        }
        try {
            Class.forName("org.h2.Driver");
        } catch (ClassNotFoundException e) {
            System.out.println("[BlimsMigration] H2 driver not found, skipping: " + e.getMessage());
            return;
        }
        String[][] renames = {
            {"xlims_master_item", "blims_master_item"},
            {"xlims_runsheet", "blims_runsheet"},
            {"xlims_sample", "blims_sample"},
            {"xlims_sample_test", "blims_sample_test"},
        };
        try (Connection conn = DriverManager.getConnection(url, user, pass);
             Statement st = conn.createStatement()) {
            for (String[] pair : renames) {
                migrateOneTable(st, pair[0], pair[1]);
            }
            try {
                st.execute("ALTER INDEX IF EXISTS idx_xlims_master_module RENAME TO idx_blims_master_module");
                System.out.println("[BlimsMigration] index idx_xlims_master_module -> idx_blims_master_module OK (or already done)");
            } catch (Exception e) {
                System.out.println("[BlimsMigration] index rename skipped: " + e.getMessage());
            }
        } catch (Exception e) {
            System.out.println("[BlimsMigration] migration connection failed, app will continue with existing schema: " + e.getMessage());
        }
    }

    private static void migrateOneTable(Statement st, String oldName, String newName) {
        try {
            long before = countIfExists(st, oldName);
            long already = countIfExists(st, newName);
            if (before < 0 && already >= 0) {
                System.out.println("[BlimsMigration] " + newName + " already migrated (" + already + " rows), skipping");
                return;
            }
            if (before < 0) {
                System.out.println("[BlimsMigration] " + oldName + " not found (fresh DB?), skipping");
                return;
            }
            System.out.println("[BlimsMigration] renaming " + oldName + " -> " + newName + " (" + before + " rows before)");
            st.execute("ALTER TABLE IF EXISTS " + oldName + " RENAME TO " + newName);
            long after = countIfExists(st, newName);
            System.out.println("[BlimsMigration] done: " + newName + " now has " + after + " rows (expected " + before + ")");
        } catch (Exception e) {
            System.out.println("[BlimsMigration] rename of " + oldName + " failed: " + e.getMessage());
        }
    }

    private static long countIfExists(Statement st, String table) {
        try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + table)) {
            return rs.next() ? rs.getLong(1) : -1;
        } catch (Exception e) {
            return -1;
        }
    }
}

