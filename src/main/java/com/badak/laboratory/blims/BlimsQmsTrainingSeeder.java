package com.badak.laboratory.blims;

import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Training record contoh untuk mencoba QMS &gt; Training di laptop (profil
 * {@code h2}). Pola sama seperti {@link BlimsContohSeeder}: dua kunci,
 * idempoten, berawalan {@code UJI-}.
 */
@Component
@Order(value = 74)
public class BlimsQmsTrainingSeeder implements CommandLineRunner {

    /** {no.pek, course title, nama, topic, priority, departemen, seksi, jabatan} */
    private static final String[][] TRAINING = {
        {"UJI-PEK-01", "ISO/IEC 17025:2017 Awareness",      "Ahmad Fauzi",    "Quality Management",  "2", "Laboratory", "Wet Lab", "Analyst"},
        {"UJI-PEK-02", "GC-MS Operation & Maintenance",     "Dewi Anggraini", "Instrumentation",      "1", "Laboratory", "Gas Lab", "Analyst"},
        {"UJI-PEK-03", "Internal Auditor Training",         "Rudi Hartono",   "Quality Management",   "1", "Laboratory", "QA",      "Supervisor"},
    };

    private final BlimsService svc;

    @Value("${blims.seed-qms-training:false}")
    private boolean jalankan;

    @Value("${spring.datasource.url:}")
    private String urlBasisData;

    public BlimsQmsTrainingSeeder(BlimsService svc) {
        this.svc = svc;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!this.jalankan) {
            return;
        }
        if (this.urlBasisData == null || !this.urlBasisData.startsWith("jdbc:h2:")) {
            System.out.println("[blims.seed-qms-training] DILEWATI: basis datanya bukan H2 (" + this.urlBasisData + ").");
            return;
        }
        if (!this.svc.masters("QMS_TRAINING").isEmpty()) {
            return;
        }

        String rencana = LocalDate.now().plusMonths(1).toString();
        for (String[] t : TRAINING) {
            this.svc.save(BlimsMasterItem.builder()
                    .module("QMS_TRAINING")
                    .code(t[0])
                    .name(t[1])
                    .c1(t[2]).c2(t[3]).c3(rencana).c4(t[4]).c5(t[5]).c6(t[6])
                    .description(t[7])
                    .status("Planned")
                    .build());
            System.out.println("[blims.seed-qms-training]   + " + t[0] + " " + t[1] + " (" + t[2] + ")");
        }
        System.out.println("[blims.seed-qms-training] " + TRAINING.length + " training dibuat. Semuanya berawalan UJI- dan boleh dihapus kapan saja.");
    }
}
