package com.badak.laboratory.blims;

import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Rekaman Validasi/Verifikasi Metode &amp; Estimasi Ketidakpastian contoh
 * untuk mencoba QMS di laptop (profil {@code h2}). Berjalan SESUDAH
 * {@link BlimsGasSeeder} (@Order 62): rekamannya menunjuk ke parameter uji
 * {@code TEST} kode {@code G-N2} yang sudah ada, sesuai javadoc
 * {@code BlimsQmsVvController} ("daftar parameternya BUKAN data karangan").
 *
 * <p>Pola sama seperti {@link BlimsContohSeeder}: dua kunci, idempoten,
 * berawalan {@code UJI-} pada dokumen (bukan pada kode parameter, yang
 * memang harus kode parameter TEST asli supaya muncul di layar).
 */
@Component
@Order(value = 76)
public class BlimsQmsVvSeeder implements CommandLineRunner {

    private static final String KODE_PARAMETER = "G-N2";

    private final BlimsService svc;

    @Value("${blims.seed-qms-vv:false}")
    private boolean jalankan;

    @Value("${spring.datasource.url:}")
    private String urlBasisData;

    public BlimsQmsVvSeeder(BlimsService svc) {
        this.svc = svc;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!this.jalankan) {
            return;
        }
        if (this.urlBasisData == null || !this.urlBasisData.startsWith("jdbc:h2:")) {
            System.out.println("[blims.seed-qms-vv] DILEWATI: basis datanya bukan H2 (" + this.urlBasisData + ").");
            return;
        }
        if (!this.svc.masters("QMS_VV").isEmpty()) {
            return;
        }
        boolean parameterAda = this.svc.masters("TEST").stream()
                .anyMatch(m -> KODE_PARAMETER.equals(m.getCode()));
        if (!parameterAda) {
            System.out.println("[blims.seed-qms-vv] DILEWATI: parameter TEST " + KODE_PARAMETER
                    + " belum ada (jalankan blims.seed-gas dulu).");
            return;
        }

        LocalDate hariIni = LocalDate.now();
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_VV")
                .code(KODE_PARAMETER)
                .name("Verifikasi metode GC untuk " + KODE_PARAMETER + " (contoh demo)")
                .c1("Verifikasi").c2("UJI-DOC-VV-01")
                .c3(hariIni.minusMonths(3).toString()).c4("UJI-EMP-02")
                .c5("Memenuhi").c6("ASTM D1945")
                .description("Rekaman contoh untuk demo Validasi & Verifikasi Metode.")
                .build());

        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_KP")
                .code(KODE_PARAMETER)
                .name("Estimasi ketidakpastian GC untuk " + KODE_PARAMETER + " (contoh demo)")
                .c1(hariIni.minusMonths(3).toString()).c2("UJI-DOC-KP-01")
                .c3("0.02").c4("0.04")
                .c5("2").c6("%")
                .description("Rekaman contoh untuk demo Estimasi Ketidakpastian.")
                .build());

        System.out.println("[blims.seed-qms-vv] 1 rekaman VV + 1 rekaman KP dibuat untuk parameter "
                + KODE_PARAMETER + ". Dokumennya berawalan UJI- dan boleh dihapus kapan saja.");
    }
}
