package com.lims.laboratory;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * Smoke test: Spring context builds and primary JdbcTemplate points to app DataSource.
 */
@SpringBootTest
@ActiveProfiles("test")
class LaboratoryInventoryApplicationTests {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    @Qualifier("dataSource")
    private DataSource appDataSource;

    @Test
    void konteksAplikasiTerbangun() {
        assertNotNull(this.appDataSource);
    }

    /**
     * Penjaga regresi untuk kesalahan yang sudah pernah terjadi: aplikasi ini
     * punya dua DataSource, dan karena "hrJdbcTemplate" (Oracle HR, baca-saja)
     * sudah ada, auto-configuration Spring Boot tidak membuat JdbcTemplate untuk
     * database aplikasi. Siapa pun yang meminta JdbcTemplate menurut tipe lalu
     * diam-diam menerima koneksi ke database HR. Bean @Primary di
     * PlatformIntegrationConfig yang menutup lubang itu - kalau bean tersebut
     * dihapus, uji ini yang jatuh lebih dulu, bukan produksi.
     */
    @Test
    void jdbcTemplateBawaanMenunjukDatabaseAplikasi() {
        assertSame(this.appDataSource, this.jdbcTemplate.getDataSource(),
                "JdbcTemplate menurut tipe harus menunjuk DataSource aplikasi, bukan Oracle HR");
    }
}
