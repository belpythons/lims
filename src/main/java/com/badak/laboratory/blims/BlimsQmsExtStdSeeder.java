package com.badak.laboratory.blims;

import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Daftar Standar Eksternal contoh untuk mencoba QMS &gt; External Standards
 * di laptop (profil {@code h2}). Pola sama seperti {@link BlimsContohSeeder}:
 * dua kunci, idempoten, berawalan {@code UJI-}.
 */
@Component
@Order(value = 78)
public class BlimsQmsExtStdSeeder implements CommandLineRunner {

    /** {no standar, judul, badan penerbit, edisi} */
    private static final String[][] STANDAR = {
        {"UJI-STD-01", "Standard Test Method for Analysis of Natural Gas by GC", "ASTM International", "D1945-14"},
        {"UJI-STD-02", "General requirements for the competence of testing laboratories", "ISO/IEC", "17025:2017"},
    };

    private final BlimsService svc;

    @Value("${blims.seed-qms-extstd:false}")
    private boolean jalankan;

    @Value("${spring.datasource.url:}")
    private String urlBasisData;

    public BlimsQmsExtStdSeeder(BlimsService svc) {
        this.svc = svc;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!this.jalankan) {
            return;
        }
        if (this.urlBasisData == null || !this.urlBasisData.startsWith("jdbc:h2:")) {
            System.out.println("[blims.seed-qms-extstd] DILEWATI: basis datanya bukan H2 (" + this.urlBasisData + ").");
            return;
        }
        if (!this.svc.masters("QMS_EXTSTD").isEmpty()) {
            return;
        }

        LocalDate hariIni = LocalDate.now();
        for (String[] s : STANDAR) {
            this.svc.save(BlimsMasterItem.builder()
                    .module("QMS_EXTSTD")
                    .code(s[0])
                    .name(s[1])
                    .c1(s[2]).c2(s[3]).c3("Berlaku")
                    .c4(hariIni.minusMonths(1).toString())
                    .c5("Lemari Dokumen QMS").c6("UJI-EMP-03")
                    .description("Standar eksternal contoh untuk demo.")
                    .build());
            System.out.println("[blims.seed-qms-extstd]   + " + s[0] + " " + s[1]);
        }
        System.out.println("[blims.seed-qms-extstd] " + STANDAR.length + " standar dibuat. Semuanya berawalan UJI- dan boleh dihapus kapan saja.");
    }
}
