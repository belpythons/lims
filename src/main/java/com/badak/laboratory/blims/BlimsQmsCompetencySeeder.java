package com.badak.laboratory.blims;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Competency matrix contoh untuk mencoba QMS &gt; Competency di laptop
 * (profil {@code h2}). Berjalan SESUDAH {@link BlimsMpsSeeder} (@Order 70):
 * penilaian di sini menunjuk ke personel {@code MPS_PERSON}, sesuai javadoc
 * {@code BlimsQmsCompetencyController} ("personel TIDAK diduplikasi").
 *
 * <p>Pola sama seperti {@link BlimsContohSeeder}: dua kunci, idempoten,
 * berawalan {@code UJI-}.
 */
@Component
@Order(value = 75)
public class BlimsQmsCompetencySeeder implements CommandLineRunner {

    private final BlimsService svc;

    @Value("${blims.seed-qms-competency:false}")
    private boolean jalankan;

    @Value("${spring.datasource.url:}")
    private String urlBasisData;

    public BlimsQmsCompetencySeeder(BlimsService svc) {
        this.svc = svc;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!this.jalankan) {
            return;
        }
        if (this.urlBasisData == null || !this.urlBasisData.startsWith("jdbc:h2:")) {
            System.out.println("[blims.seed-qms-competency] DILEWATI: basis datanya bukan H2 (" + this.urlBasisData + ").");
            return;
        }
        if (!this.svc.masters("QMS_COMPETENCY").isEmpty()) {
            return;
        }

        List<BlimsMasterItem> personel = this.svc.masters("MPS_PERSON");
        if (personel.isEmpty()) {
            System.out.println("[blims.seed-qms-competency] DILEWATI: MPS_PERSON belum terisi (jalankan blims.seed-mps dulu).");
            return;
        }
        personel.sort(Comparator.comparing(p -> p.getCode() == null ? "" : p.getCode()));

        BlimsMasterItem komp = this.svc.save(BlimsMasterItem.builder()
                .module("QMS_COMPETENCY")
                .code("UJI-K-01")
                .name("Pengujian pH & Konduktivitas")
                .c1("Metode Uji").c2("Kompetensi dasar analisa fisik-kimia air")
                .status("Aktif")
                .orderNo(1)
                .build());

        String[] level = {"Mandiri", "Kompeten (Diawasi)", "Dalam Pelatihan"};
        int i = 0;
        LocalDate hariIni = LocalDate.now();
        for (BlimsMasterItem p : personel) {
            this.svc.save(BlimsMasterItem.builder()
                    .module("QMS_COMPASSESS")
                    .c1(p.getCode()).c2(p.getName()).c3(String.valueOf(komp.getId()))
                    .c4(level[i % level.length])
                    .c5(hariIni.minusMonths(2).toString())
                    .c6(hariIni.plusMonths(10).toString())
                    .code("UJI-EMP-03")
                    .description("Penilaian contoh untuk demo")
                    .status("Recorded")
                    .orderNo(i + 1)
                    .build());
            i++;
        }

        System.out.println("[blims.seed-qms-competency] 1 kompetensi + " + personel.size()
                + " penilaian dibuat. Semuanya berawalan UJI- dan boleh dihapus kapan saja.");
    }
}
