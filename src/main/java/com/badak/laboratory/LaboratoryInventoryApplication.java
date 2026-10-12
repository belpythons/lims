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
// yang bentrok) - jangan digabung ke sini.
@EntityScan(basePackages = {"com.badak.laboratory", "com.badaklng.platform"})
@EnableJpaRepositories(basePackages = {"com.badak.laboratory", "com.badaklng.platform"})
public class LaboratoryInventoryApplication {
    public static void main(String[] args) {
        System.setProperty("oracle.jdbc.timezoneAsRegion", "false");
        /* wita-12okt: server berzona UTC, padahal semua jam di aplikasi (riwayat Stock Out,
           transaksi, log) dibaca pengguna sebagai WITA. app.timezone sudah lama tertulis di
           application.properties tetapi tidak pernah diterapkan - sekarang dipasang sebagai
           zona bawaan JVM sebelum Spring hidup. Ganti lewat env BLIMS_TZ atau -Dapp.timezone.
           Aman untuk Oracle karena timezoneAsRegion=false (yang dikirim offset, bukan nama region). */
        String zona = System.getenv("BLIMS_TZ");
        if (zona == null || zona.trim().isEmpty()) zona = System.getProperty("app.timezone", "Asia/Makassar");
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone(java.time.ZoneId.of(zona.trim())));
        System.out.println("[BlimsTimezone] zona waktu aplikasi: " + java.util.TimeZone.getDefault().getID());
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
        String url = resolvePlaceholders(props.getProperty("spring.datasource.url"));
        String user = resolvePlaceholders(props.getProperty("spring.datasource.username", "sa"));
        String pass = resolvePlaceholders(props.getProperty("spring.datasource.password", ""));
        if (url == null) {
            System.out.println("[BlimsMigration] no spring.datasource.url configured, skipping");
            return;
        }
        /* Migrasi ini peninggalan MASA H2: ia mengganti nama tabel xlims_* jadi
           blims_* lewat JDBC polos, sebelum Spring hidup. Sejak 26 Agu 2026
           basis data B-LIMS adalah Oracle XE dan driver H2 tidak lagi ikut di
           war, jadi untuk URL selain H2 ia berhenti di sini -- dengan kalimat,
           bukan lewat ClassNotFoundException yang terbaca seperti kerusakan.

           Tidak dihapus: kalau suatu saat ada berkas H2 lama yang perlu dibuka
           lagi untuk membaca sesuatu, penggantian nama tabelnya masih dibutuhkan
           dan sudah teruji. */
        if (!url.startsWith("jdbc:h2:")) {
            System.out.println("[BlimsMigration] basis data bukan H2 (" 
                    + url.replaceAll("(?i)password=[^;&]*", "password=***")
                    + "), migrasi nama tabel xlims_* dilewati -- memang hanya untuk H2.");
            return;
        }
        // IFEXISTS=TRUE: rename tabel lama hanya masuk akal pada database yang SUDAH ada.
        // Tanpa ini koneksi di bawah MEMBUAT file database baru memakai sandi apa pun
        // yang terbaca di sini -- dan pada lingkungan yang benar-benar baru itu bikin
        // aplikasi gagal boot: databasenya terlanjur dibuat dengan sandi hasil bacaan
        // mentah, lalu HikariCP menyambung dengan sandi hasil resolve dan ditolak
        // ("Wrong user name or password [28000]"). Migrasi ini tidak pernah boleh
        // membuat database; itu tugas Hibernate ddl-auto sesudah Spring hidup.
        if (url.startsWith("jdbc:h2:file:") && !url.toUpperCase().contains("IFEXISTS")) {
            url = url + ";IFEXISTS=TRUE";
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


    /**
     * Mengganti placeholder gaya Spring "${NAMA:bawaan}" dengan nilai sebenarnya.
     *
     * Properties.load() TIDAK menyentuh placeholder, sehingga tanpa ini
     * spring.datasource.password terbaca sebagai teks harfiah
     * "${BLIMS_DB_PASSWORD:}" -- bukan sandi kosong. Akibatnya migrasi gagal
     * autentikasi diam-diam di database yang sudah ada, dan pada database baru
     * malah membuat database ber-sandi aneh yang tidak bisa dibuka Spring.
     *
     * Sumber nilai: environment variable dulu, lalu system property, lalu bawaan
     * setelah tanda titik dua -- urutan yang sama dengan Spring.
     */
    static String resolvePlaceholders(String value) {
        if (value == null || value.indexOf("${") < 0) {
            return value;
        }
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < value.length()) {
            int mulai = value.indexOf("${", i);
            if (mulai < 0) {
                out.append(value.substring(i));
                break;
            }
            int akhir = value.indexOf('}', mulai);
            if (akhir < 0) {
                out.append(value.substring(i));
                break;
            }
            out.append(value, i, mulai);
            String isi = value.substring(mulai + 2, akhir);
            int pisah = isi.indexOf(':');
            String nama = pisah < 0 ? isi : isi.substring(0, pisah);
            String bawaan = pisah < 0 ? "" : isi.substring(pisah + 1);
            String nilai = System.getenv(nama);
            if (nilai == null) {
                nilai = System.getProperty(nama, bawaan);
            }
            out.append(nilai);
            i = akhir + 1;
        }
        return out.toString();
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

