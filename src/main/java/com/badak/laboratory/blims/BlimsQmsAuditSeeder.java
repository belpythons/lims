package com.badak.laboratory.blims;

import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Audit internal contoh untuk mencoba QMS &gt; Internal Audit di laptop
 * (profil {@code h2}). Pola sama seperti {@link BlimsContohSeeder}: dua
 * kunci, idempoten, berawalan {@code UJI-}.
 *
 * <p>{@code BlimsQmsAuditController} sengaja mulai kosong ("tidak ada
 * audit/temuan dibuat-buat") karena data audit client tidak boleh dikarang -
 * baris di sini murni contoh demo untuk profil H2.
 */
@Component
@Order(value = 72)
public class BlimsQmsAuditSeeder implements CommandLineRunner {

    private final BlimsService svc;

    @Value("${blims.seed-qms-audit:false}")
    private boolean jalankan;

    @Value("${spring.datasource.url:}")
    private String urlBasisData;

    public BlimsQmsAuditSeeder(BlimsService svc) {
        this.svc = svc;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!this.jalankan) {
            return;
        }
        if (this.urlBasisData == null || !this.urlBasisData.startsWith("jdbc:h2:")) {
            System.out.println("[blims.seed-qms-audit] DILEWATI: basis datanya bukan H2 (" + this.urlBasisData + ").");
            return;
        }
        if (!this.svc.masters("QMS_AUDIT").isEmpty()) {
            return;
        }

        int tahun = LocalDate.now().getYear();
        BlimsMasterItem audit = BlimsMasterItem.builder()
                .module("QMS_AUDIT")
                .code("UJI-AUDIT-01")
                .name("Audit Mutu Internal Tahunan " + tahun)
                .c1(String.valueOf(tahun))
                .c2(LocalDate.now().minusMonths(1).toString())
                .c3("Wet Laboratory")
                .c4("UJI-EMP-03")
                .c5("ISO/IEC 17025:2017")
                .description("Audit internal contoh untuk demo - mencakup seluruh proses pengujian.")
                .status("In Progress")
                .orderNo(tahun * 100 + 1)
                .build();
        audit = this.svc.save(audit);

        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_FINDING").parentId(audit.getId())
                .code("UJI-TEMUAN-01")
                .name("Rekaman kalibrasi belum diarsipkan lengkap")
                .c1("Ketidaksesuaian Minor").c2("7.6").c3("Wet Laboratory")
                .c4("Open").c5(LocalDate.now().plusWeeks(2).toString()).c6("")
                .description("Ditemukan saat audit: 2 dari 10 rekaman kalibrasi belum terarsip.")
                .orderNo(1)
                .build());

        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_FINDING").parentId(audit.getId())
                .code("UJI-TEMUAN-02")
                .name("Prosedur penerimaan sample tidak diikuti konsisten")
                .c1("Ketidaksesuaian Major").c2("7.4").c3("Reception")
                .c4("Closed").c5(LocalDate.now().minusDays(5).toString()).c6("")
                .description("Ditemukan saat audit, tindakan perbaikannya sudah diverifikasi.")
                .orderNo(2)
                .build());

        System.out.println("[blims.seed-qms-audit] 1 audit + 2 temuan dibuat. Semuanya berawalan UJI- dan boleh dihapus kapan saja.");
    }
}
