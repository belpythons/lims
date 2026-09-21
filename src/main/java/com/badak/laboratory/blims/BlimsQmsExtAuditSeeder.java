package com.badak.laboratory.blims;

import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Audit eksternal contoh untuk mencoba QMS &gt; External Audit di laptop
 * (profil {@code h2}). Pola sama seperti {@link BlimsContohSeeder}: dua
 * kunci, idempoten, berawalan {@code UJI-}.
 */
@Component
@Order(value = 77)
public class BlimsQmsExtAuditSeeder implements CommandLineRunner {

    private final BlimsService svc;

    @Value("${blims.seed-qms-extaudit:false}")
    private boolean jalankan;

    @Value("${spring.datasource.url:}")
    private String urlBasisData;

    public BlimsQmsExtAuditSeeder(BlimsService svc) {
        this.svc = svc;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!this.jalankan) {
            return;
        }
        if (this.urlBasisData == null || !this.urlBasisData.startsWith("jdbc:h2:")) {
            System.out.println("[blims.seed-qms-extaudit] DILEWATI: basis datanya bukan H2 (" + this.urlBasisData + ").");
            return;
        }
        if (!this.svc.masters("QMS_EXTAUDIT").isEmpty()) {
            return;
        }

        int tahun = LocalDate.now().getYear();
        BlimsMasterItem audit = BlimsMasterItem.builder()
                .module("QMS_EXTAUDIT")
                .code("UJI-EXTAUDIT-01")
                .name("Asesmen Reakreditasi KAN " + tahun)
                .c1(String.valueOf(tahun))
                .c2(LocalDate.now().minusMonths(2).toString())
                .c3("Komite Akreditasi Nasional (KAN)")
                .c4("UJI-Asesor-01")
                .c5("ISO/IEC 17025:2017")
                .c6("Direkomendasikan dengan catatan minor")
                .description("Asesmen eksternal contoh untuk demo.")
                .status("Completed")
                .orderNo(tahun * 100 + 1)
                .build();
        audit = this.svc.save(audit);

        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_EXTFINDING").parentId(audit.getId())
                .code("UJI-EXTTEMUAN-01")
                .name("Rekaman ketertelusuran kalibrasi belum lengkap untuk satu alat")
                .c1("Ketidaksesuaian Minor").c2("6.5").c3("Maintenance & Calibration")
                .c4("Open").c5(LocalDate.now().plusWeeks(3).toString()).c6("")
                .description("Temuan asesmen eksternal, dalam proses tindak lanjut.")
                .orderNo(1)
                .build());

        System.out.println("[blims.seed-qms-extaudit] 1 audit eksternal + 1 temuan dibuat. Semuanya berawalan UJI- dan boleh dihapus kapan saja.");
    }
}
