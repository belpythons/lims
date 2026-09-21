package com.badak.laboratory.blims;

import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Personel &amp; jadwal contoh untuk mencoba modul Manpower &amp; Schedule di
 * laptop (profil {@code h2}). Sama seperti {@link BlimsContohSeeder}: dua
 * kunci (properti DAN basis data harus H2), idempoten, berawalan {@code UJI-}.
 *
 * <p>Data personel sungguhan sengaja tidak dibuat di {@code BlimsMpsController}
 * (lihat javadoc-nya) - baris di bawah ini murni contoh demo, bukan personel
 * client, jadi tetap ditandai {@code UJI-} seperti seeder lain.
 */
@Component
@Order(value = 70)
public class BlimsMpsSeeder implements CommandLineRunner {

    /** {employeeNo, nama, posisi, perusahaan, crew, workTime, unit, supervisor} */
    private static final String[][] PERSON = {
        {"UJI-EMP-01", "Ahmad Fauzi",      "Analyst",     "PT Badak NGL", "Crew A", "Shift", "Wet Laboratory", "UJI-EMP-03"},
        {"UJI-EMP-02", "Dewi Anggraini",   "Analyst",     "PT Badak NGL", "Crew B", "Shift", "Gas Laboratory", "UJI-EMP-03"},
        {"UJI-EMP-03", "Rudi Hartono",     "Supervisor",  "PT Badak NGL", "Crew A", "Day",   "Laboratory",     null},
    };

    /** rotasi 7 hari: P=Morning, S=Evening, M=Night, O=Off */
    private static final String[] ROSTER = {"P", "P", "S", "S", "M", "O", "O"};

    private final BlimsService svc;

    @Value("${blims.seed-mps:false}")
    private boolean jalankan;

    @Value("${spring.datasource.url:}")
    private String urlBasisData;

    public BlimsMpsSeeder(BlimsService svc) {
        this.svc = svc;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!this.jalankan) {
            return;
        }
        if (this.urlBasisData == null || !this.urlBasisData.startsWith("jdbc:h2:")) {
            System.out.println("[blims.seed-mps] DILEWATI: basis datanya bukan H2 (" + this.urlBasisData + ").");
            return;
        }
        LocalDate mulai = LocalDate.now();
        if (this.svc.masters("MPS_PERSON").isEmpty()) {
            for (String[] p : PERSON) {
            BlimsMasterItem person = BlimsMasterItem.builder()
                    .module("MPS_PERSON")
                    .code(p[0])
                    .name(p[1])
                    .c1(p[2]).c2(p[3]).c3(p[4]).c4(p[5]).c5(p[6]).c6(p[7])
                    .status("Active")
                    .build();
            person = this.svc.save(person);
            System.out.println("[blims.seed-mps]   + " + p[0] + " " + p[1] + " (" + p[2] + ")");

            for (int i = 0; i < ROSTER.length; i++) {
                LocalDate tgl = mulai.plusDays(i);
                BlimsMasterItem sched = BlimsMasterItem.builder()
                        .module("MPS_SCHED")
                        .parentId(person.getId())
                        .code(tgl.toString())
                        .c1(ROSTER[i])
                        .status("Active")
                        .build();
                this.svc.save(sched);
            }
        }
        System.out.println("[blims.seed-mps] " + PERSON.length + " personel + jadwal " + ROSTER.length
                + " hari dibuat. Semuanya berawalan UJI- dan boleh dihapus kapan saja.");
        }

        if (this.svc.masters("MPS_EVENT").isEmpty()) {
            tambahEvent("Sampling Rutin LNG Train A-D & Feed Gas", "Sampling", mulai.minusDays(1), 1.0,
                    "07:30", "15:00", "Process Train & Tangki LNG", "Ahmad Fauzi", "Pengambilan sampel rutin harian shift pagi");
            tambahEvent("Kalibrasi Tahunan GC Agilent oleh Teknisi Vendor", "Maintenance", mulai.plusDays(1), 2.0,
                    "08:30", "16:30", "Gas Laboratory", "Rudi Hartono", "Verifikasi kalibrasi multipoint dan detektor TCD/FID");
            tambahEvent("Surveillance Audit KAN ISO/IEC 17025", "Audit", mulai.plusDays(4), 3.0,
                    "09:00", "17:00", "Ruang Rapat & Seluruh Lab", "Rudi Hartono", "Audit kepatuhan sistem manajemen mutu laboratorium");
            tambahEvent("Pelatihan Internal Verifikasi Metode Pengujian", "Training", mulai.plusDays(8), 1.0,
                    "08:00", "12:00", "Training Center Lab", "Dewi Anggraini", "Refreshment teknik estimasi ketidakpastian pengukuran");
            tambahEvent("Rapat Tinjauan Manajemen (KUM) Semester II", "Meeting", mulai.plusDays(12), 1.0,
                    "13:30", "16:00", "Ruang Rapat Utama Lab", "Rudi Hartono", "Pembahasan pencapaian sasaran mutu dan kepuasan pelanggan");
            System.out.println("[blims.seed-mps] 5 agenda kegiatan MPS_EVENT berhasil dibuat.");
        }
    }

    private void tambahEvent(String judul, String kategori, LocalDate tgl, Double durasi,
                            String jamMulai, String jamSelesai, String lokasi, String pic, String catatan) {
        BlimsMasterItem ev = BlimsMasterItem.builder()
                .module("MPS_EVENT")
                .name(judul)
                .c1(kategori)
                .c2(tgl.toString())
                .c3(jamMulai)
                .c4(jamSelesai)
                .c5(lokasi)
                .c6(pic)
                .num1(durasi)
                .description(catatan)
                .status("Planned")
                .build();
        this.svc.save(ev);
    }
}
