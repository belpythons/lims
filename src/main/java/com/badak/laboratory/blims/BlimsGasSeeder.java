package com.badak.laboratory.blims;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Master data Gas Routine, DITRANSKRIP dari lembar milik client.
 *
 * <p>Client 26 Agu 2026: <i>"di register routine itu yang gas saya gabisa isi apa
 * apa, padahalkan file csv nya ada tuh, jadi gimana?"</i> &mdash; dan ia benar.
 * Layarnya baik-baik saja; yang tidak ada adalah <b>titik sample gasnya</b>.
 * Master SUBSTANCE di 8103 memuat 22 baris dan semuanya {@code WL-*}, yaitu titik
 * Wet Lab. Tanpa satu pun titik gas, tab Gas di Register Routine memang tidak
 * punya apa-apa untuk ditampilkan.
 *
 * <p><b>Isinya bukan karangan.</b> Tujuh titik sample dan dua belas senyawa di
 * bawah ini disalin dari lembar gas rutin yang client kirim sendiri (dua kali),
 * persis seperti Gelombang B menyalin {@code Parameter.jpeg} jadi master
 * SUBSTANCE Wet Lab.
 *
 * <p><b>Yang lembarnya TIDAK sebutkan dibiarkan KOSONG</b>, bukan ditebak:
 * <ul>
 *   <li>Plant / Unit / Sub Unit tiap titik &mdash; lembar itu cuma menyebut kode
 *       titik dan nama stream.</li>
 *   <li>Batas spesifikasi tiap senyawa, dan satuan HHV.</li>
 * </ul>
 * Keduanya sudah lama tercatat sebagai pertanyaan terbuka (D4 dan G3 di
 * {@code docs/laporan/ALUR-GAS-GC.md}). Mengisinya dengan tebakan akan menghasilkan
 * penanda "di luar spesifikasi" yang tidak pernah dihitung siapa pun.
 *
 * <p><b>TIDAK berjalan sendiri.</b> Ia hanya bekerja kalau properti di bawah
 * disetel, sekali, di luar jar &mdash; pola yang sama dengan
 * {@link BlimsMasterCleanup}, supaya penambahan master data client selalu jadi
 * tindakan yang disengaja dan bisa ditinjau, bukan efek samping sebuah restart:
 *
 * <pre>
 * blims.seed-gas=true
 * </pre>
 *
 * <p>Baris yang kodenya sudah ada TIDAK ditimpa &mdash; yang sudah diperbaiki Lab
 * tetap seperti apa adanya. Jadi menjalankannya dua kali aman, dan sesudah log
 * menunjukkan selesai, properti itu dihapus lagi.
 */
@Component
@Order(value = 62)
public class BlimsGasSeeder implements CommandLineRunner {

    /** Parameter induk: satu injeksi GC menghasilkan seluruh senyawa di bawahnya. */
    static final String INDUK = "GAS-COMP";

    /**
     * Senyawa persis seperti kolom di lembar client, urut seperti di lembarnya.
     * Kode yang diawali {@code G-} sengaja sama dengan yang sudah ada di 8103
     * supaya sembilan baris lama dipakai ulang, bukan digandakan.
     *
     * <p>{kode, nama, satuan}
     */
    private static final String[][] SENYAWA = {
        {"G-N2",     "Nitrogen",        "%"},
        {"G-C1",     "Methane",         "%"},
        {"G-CO2",    "Carbon Dioxide",  "%"},
        {"G-C2",     "Ethane",          "%"},
        {"G-C2H4",   "Ethylene",        "%"},
        {"G-C3",     "Propane",         "%"},
        {"G-IC4",    "Isobutane",       "%"},
        {"G-NC4",    "n-Butane",        "%"},
        {"G-NEOC5",  "Neopentane",      "%"},
        {"G-IC5",    "Isopentane",      "%"},
        {"G-NC5",    "n-Pentane",       "%"},
        {"G-C6PLUS", "Hexane plus",     "%"},
        /* Oxygen TIDAK ada sebagai kolom di lembar client, tapi berkas CSV
           keluaran GC melaporkannya. Diikutkan supaya angkanya tertangkap, bukan
           dibuang diam-diam waktu impor -- kalau Lab memang tidak melaporkannya,
           parameter ini tinggal dinonaktifkan dari Access > Parameter. */
        {"G-O2",     "Oxygen",          "%"},
        /* HHV bukan senyawa: alat menaruhnya sebagai satu angka per injeksi.
           Satuannya dibiarkan KOSONG -- lihat pertanyaan D4. */
        {"G-HHV",    "HHV",             ""},
    };

    /** Titik sample gas: {kode, nama stream}. Disalin dari lembar client. */
    private static final String[][] TITIK = {
        {"1E-1", "FEED GAS"},
        {"3C-2", "SCRUB COLUMN"},
        {"3C-5", "DE-ETHANIZER"},
        {"3C-7", "DE-PROPANIZER"},
        {"3C-9", "DE-BUTANIZER"},
        {"4C-8", "M.C.R"},
        {"5G-1", "LNG PRODUCT"},
    };

    private final BlimsService svc;

    @Value("${blims.seed-gas:false}")
    private boolean jalankan;

    public BlimsGasSeeder(BlimsService svc) {
        this.svc = svc;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!this.jalankan) {
            return;
        }
        System.out.println("[blims.seed-gas] MULAI - master Gas Routine dari lembar client");

        Map<String, BlimsMasterItem> testAda = new LinkedHashMap<>();
        for (BlimsMasterItem m : this.svc.masters("TEST")) {
            if (m.getCode() != null) {
                testAda.put(m.getCode().toUpperCase(java.util.Locale.ROOT), m);
            }
        }

        /* ---------- induk ---------- */
        BlimsMasterItem induk = testAda.get(INDUK);
        if (induk == null) {
            induk = this.svc.save(BlimsMasterItem.builder()
                    .module("TEST").code(INDUK).name("Komposisi Gas (GC)")
                    .description("Satu injeksi GC menghasilkan seluruh senyawa di bawahnya."
                            + " Metode dan alatnya ditetapkan sekali untuk seluruh grup.")
                    .build());
            System.out.println("[blims.seed-gas]   + parameter induk " + INDUK);
        } else {
            System.out.println("[blims.seed-gas]   = parameter induk " + INDUK + " sudah ada");
        }

        /* ---------- senyawa ---------- */
        int baru = 0;
        int dihubungkan = 0;
        List<String> kodeSenyawa = new ArrayList<>();
        for (String[] s : SENYAWA) {
            String kode = s[0];
            kodeSenyawa.add(kode);
            BlimsMasterItem m = testAda.get(kode.toUpperCase(java.util.Locale.ROOT));
            if (m == null) {
                m = this.svc.save(BlimsMasterItem.builder()
                        .module("TEST").code(kode).name(s[1])
                        .c4(s[2].isEmpty() ? null : s[2])
                        .parentId(induk.getId())
                        .build());
                baru++;
                System.out.println("[blims.seed-gas]   + senyawa " + kode + " (" + s[1] + ")");
            } else if (m.getParentId() == null) {
                /* Baris lama TIDAK ditimpa isinya -- cuma dihubungkan ke induknya.
                   Satuan atau nama yang sudah diperbaiki Lab tetap seperti adanya. */
                m.setParentId(induk.getId());
                this.svc.save(m);
                dihubungkan++;
                System.out.println("[blims.seed-gas]   ~ senyawa " + kode + " dihubungkan ke induk");
            }
        }
        String daftarParam = String.join(",", kodeSenyawa);

        /* ---------- titik sample ---------- */
        java.util.Set<String> subAda = new java.util.HashSet<>();
        for (BlimsMasterItem m : this.svc.masters("SUBSTANCE")) {
            if (m.getCode() != null) {
                subAda.add(m.getCode().toUpperCase(java.util.Locale.ROOT));
            }
        }
        int titikBaru = 0;
        for (String[] p : TITIK) {
            if (subAda.contains(p[0].toUpperCase(java.util.Locale.ROOT))) {
                System.out.println("[blims.seed-gas]   = titik " + p[0] + " sudah ada, dilewati");
                continue;
            }
            this.svc.save(BlimsMasterItem.builder()
                    .module("SUBSTANCE").code(p[0]).name(p[1])
                    .c1("Gas")
                    .c2(daftarParam)
                    /* c3 Plant, c4 Unit, c5 Sub Unit SENGAJA kosong: lembar client
                       cuma menyebut kode titik dan nama stream. Diisi Lab lewat
                       Maintenance > General. */
                    .build());
            titikBaru++;
            System.out.println("[blims.seed-gas]   + titik " + p[0] + " (" + p[1] + ")");
        }

        System.out.println("[blims.seed-gas] SELESAI: " + baru + " senyawa baru, "
                + dihubungkan + " dihubungkan ke induk, " + titikBaru + " titik sample gas.");
        System.out.println("[blims.seed-gas] MASIH KOSONG dan menunggu Lab:"
                + " Plant/Unit/Sub Unit tiap titik, batas spesifikasi tiap senyawa,"
                + " satuan HHV, dan jadwal rutin gas.");
        System.out.println("[blims.seed-gas] Hapus baris blims.seed-gas dari application.properties"
                + " supaya tidak berjalan lagi di restart berikutnya.");
    }
}
