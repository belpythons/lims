package com.badak.laboratory;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import com.badaklng.platform.security.PageAccessGuard;

/**
 * Uji asap: konteks Spring benar-benar bisa dibangun, dan dua kabel yang paling
 * gampang salah tetap tersambung ke tempat yang benar.
 *
 * Dijalankan dengan profil "test" (H2 di memori), jadi tidak pernah menyentuh
 * data/laboratory_db milik produksi.
 */
@SpringBootTest
@ActiveProfiles("test")
class LaboratoryInventoryApplicationTests {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    @Qualifier("dataSource")
    private DataSource appDataSource;

    @Autowired
    private PageAccessGuard pageAccessGuard;

    @Test
    void konteksAplikasiTerbangun() {
        assertNotNull(this.pageAccessGuard,
                "PageAccessGuard dari com.badaklng:platform harus ikut ter-scan");
    }

    /**
     * Penjaga regresi untuk kesalahan yang sudah pernah terjadi: aplikasi ini
     * punya dua DataSource, dan karena "hrJdbcTemplate" (Oracle HR, baca-saja)
     * sudah ada, auto-configuration Spring Boot tidak membuat JdbcTemplate untuk
     * database aplikasi. Siapa pun yang meminta JdbcTemplate menurut tipe lalu
     * diam-diam menerima koneksi ke database HR. Bean @Primary di
     * PlatformIntegrationConfig yang menutup lubang itu — kalau bean tersebut
     * dihapus, uji ini yang jatuh lebih dulu, bukan produksi.
     */
    @Test
    void jdbcTemplateBawaanMenunjukDatabaseAplikasi() {
        assertSame(this.appDataSource, this.jdbcTemplate.getDataSource(),
                "JdbcTemplate menurut tipe harus menunjuk DataSource aplikasi, bukan Oracle HR");
    }
}
