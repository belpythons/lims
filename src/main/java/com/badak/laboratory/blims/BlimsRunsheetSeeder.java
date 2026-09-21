package com.badak.laboratory.blims;

import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeder data dummy runsheet pengujian instrumen (/laboratory/runsheets).
 *
 * <p>Menerapkan proteksi ganda: hanya berjalan jika blims.seed-runsheet=true
 * dan basis data berawalan jdbc:h2:.
 */
@Component
@Order(value = 78)
public class BlimsRunsheetSeeder implements CommandLineRunner {

    private final BlimsService svc;

    @Value("${blims.seed-runsheet:false}")
    private boolean jalankan;

    @Value("${spring.datasource.url:}")
    private String urlBasisData;

    public BlimsRunsheetSeeder(BlimsService svc) {
        this.svc = svc;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!this.jalankan) {
            return;
        }
        if (this.urlBasisData == null || !this.urlBasisData.startsWith("jdbc:h2:")) {
            System.out.println("[blims.seed-runsheet] DILEWATI: basis datanya bukan H2 (" + this.urlBasisData + ").");
            return;
        }
        if (!this.svc.runsheets().isEmpty()) {
            return;
        }

        LocalDate now = LocalDate.now();

        // 1. Runsheet GC Komposisi Gas
        this.svc.save(BlimsRunsheet.builder()
                .runCode("RUN-2026-001")
                .analyst("Ahmad Fauzi")
                .instrument("Analytical GC 001")
                .testCode("G-COMP")
                .dateCreated(now.minusDays(2))
                .runsheetType("Instrument")
                .status("Completed")
                .build());

        // 2. Runsheet pH Measurement Air Limbah & Demin
        this.svc.save(BlimsRunsheet.builder()
                .runCode("RUN-2026-002")
                .analyst("Dewi Anggraini")
                .instrument("pH Meter 3")
                .testCode("PH")
                .dateCreated(now.minusDays(1))
                .runsheetType("Manual")
                .status("In Progress")
                .build());

        // 3. Runsheet Total Sulfur Gas Alam
        this.svc.save(BlimsRunsheet.builder()
                .runCode("RUN-2026-003")
                .analyst("Ahmad Fauzi")
                .instrument("Analytical GC 001")
                .testCode("G-SULFUR")
                .dateCreated(now)
                .runsheetType("Template")
                .status("Completed")
                .build());

        // 4. Runsheet Gravimetric / TSS Air Pendingin
        this.svc.save(BlimsRunsheet.builder()
                .runCode("RUN-2026-004")
                .analyst("Dewi Anggraini")
                .instrument("Balance #1")
                .testCode("WEIGH")
                .dateCreated(now)
                .runsheetType("Manual")
                .status("Not Started")
                .build());

        System.out.println("[blims.seed-runsheet] Berhasil membuat 4 data runsheet instrumen pengujian.");
    }
}
