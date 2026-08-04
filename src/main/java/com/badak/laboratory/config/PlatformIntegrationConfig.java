package com.badak.laboratory.config;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;

import com.badaklng.platform.auth.PasswordEncoderConfig;
import com.badaklng.platform.controller.GlobalExceptionHandler;
import com.badaklng.platform.controller.HomeController;

/**
 * Tahap 2b — mengaktifkan pustaka com.badaklng:platform di dalam aplikasi ini.
 *
 * Yang diambil dari platform: layar admin (/admin/user, /admin/role, /admin/page,
 * /admin/menu, /admin/parameter, /admin/cat, /admin/log, /admin/error, /admin/job,
 * /admin/scheduler, /admin/mail), tabel app_* beserta service-nya, dan
 * PageAccessGuard untuk hak akses berbasis database.
 *
 * Tiga kelas platform SENGAJA tidak di-scan karena bentrok dengan perilaku
 * aplikasi yang sudah berjalan — dan perilaku/desain tidak boleh berubah:
 *
 * - {@link HomeController}: memetakan "/" dan "/login", keduanya sudah dimiliki
 *   AuthController aplikasi ini. Dua pemetaan URL yang sama = gagal boot.
 * - {@link PasswordEncoderConfig}: mendeklarasikan bean bernama "passwordEncoder",
 *   nama yang sama dengan bean di SecurityConfig aplikasi. Boot 2.7 menolak
 *   penimpaan definisi bean secara default.
 * - {@link GlobalExceptionHandler}: menangkap semua Exception dan merender halaman
 *   error milik platform — mengubah perilaku error aplikasi yang sudah ada.
 *
 * Autentikasi TIDAK berubah: login tetap lewat DaoAuthenticationProvider +
 * LdapAuthenticationProvider milik aplikasi (didaftarkan eksplisit di
 * SecurityConfig, sehingga provider bawaan platform yang ikut ter-scan tidak
 * pernah dipakai oleh AuthenticationManager).
 */
@Configuration
@ComponentScan(
        basePackages = "com.badaklng.platform",
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = { HomeController.class, PasswordEncoderConfig.class, GlobalExceptionHandler.class }))
public class PlatformIntegrationConfig {

    /**
     * JdbcTemplate utama, terikat ke database aplikasi (H2 "dataSource").
     *
     * WAJIB ADA. Aplikasi ini punya DUA DataSource: "dataSource" (@Primary, H2
     * berisi data aplikasi) dan "hrDataSource" (Oracle HR, HANYA BACA). Karena
     * HrDataSourceConfig sudah mendeklarasikan bean JdbcTemplate bernama
     * "hrJdbcTemplate", auto-configuration Spring Boot
     * (@ConditionalOnMissingBean(JdbcOperations)) mundur dan TIDAK membuat
     * JdbcTemplate untuk database aplikasi. Akibatnya, siapa pun yang meminta
     * JdbcTemplate menurut tipe akan menerima koneksi ke Oracle HR — bukan ke
     * database aplikasi.
     *
     * Itu bukan bahaya teoretis: {@code com.badaklng.platform.scheduler.AppJobRunner}
     * menyuntik JdbcTemplate menurut tipe lalu menjalankan
     * {@code jdbcTemplate.execute(job.getJobSyntax())} — SQL bebas dari tabel
     * app_job. Tanpa bean ini, SQL tersebut akan dijalankan pada database HR.
     *
     * Konsumen HR di aplikasi (BlimsHrService, HrEmployeeService) memakai
     * @Qualifier("hrJdbcTemplate") secara eksplisit, jadi bean ini tidak
     * mengubah sambungan mereka.
     */
    @Bean
    @Primary
    public JdbcTemplate jdbcTemplate(@Qualifier("dataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }
}
