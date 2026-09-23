package com.badak.laboratory.blims;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Data dummy masif QMS - kategori <b>Method &amp; Standard</b>: lampiran Metode
 * Uji, Standar Acuan, Validasi &amp; Verifikasi Metode, Estimasi Ketidakpastian,
 * dan Daftar Standar Eksternal.
 *
 * <p><b>Metode Uji tidak ditambah entrinya.</b> {@link BlimsQmsMetodeSeeder}
 * sudah memuat <b>178 entri TKI/TKPA asli milik client</b> dari
 * {@code blims-seed/register-metode.json}, dan entri karangan di antaranya
 * justru akan mencemari daftar yang sungguhan. Yang ditambah di sini hanya yang
 * memang belum ada: berkas lampiran per entri ({@code QMS_METODEFILE}) dan
 * register bertanda tangan per (jenis, lab) ({@code QMS_METODEREG}).
 *
 * <p><b>{@code c2} menyimpan NAMA PANJANG lab, bukan slug.</b> "Gas Laboratory",
 * bukan "gas" - slug hanya hidup di URL dan dipetakan balik oleh
 * {@code labSlug()}. Salah isi berarti entrinya tidak muncul di folder mana pun.
 *
 * <p><b>VV/KP menumpang kode parameter dari module {@code TEST}.</b> Keduanya
 * memakai {@code code} sebagai kunci-nilai ke {@code TEST.code}; kalau daftar
 * parameter belum di-seed, bagian ini dilewati dengan peringatan - pola yang
 * sama dengan {@link BlimsQmsVvSeeder}.
 */
@Component
@Order(value = 82)
public class BlimsQmsMasifMethodSeeder implements CommandLineRunner {

    private static final String LABEL = "blims.seed-qms-masif/method";

    /** Nama panjang lab persis seperti yang disimpan BlimsQmsMetodeController di c2. */
    private static final String[] LAB = {"Gas Laboratory", "Wet Laboratory", "Environment Control"};

    private static final String[] JENIS_METODE = {"TKI", "TKPA", "TKO", "TRA"};

    /** Badan penerbit standar acuan - kunci folder, sesuai BlimsQmsAcuanController.BADAN. */
    private static final String[] BADAN = {"SNI", "ASTM", "SM", "GPA", "ISO"};

    private static final String[] LOKASI = {"Lemari Arsip QA", "Rak Standar Lab Gas", "Rak Standar Lab Wet", "Server QA / Softcopy"};

    /** {badan, nomor standar, judul} */
    private static final String[][] STANDAR = {
        {"SNI", "SNI 6989.72:2009", "Air dan air limbah - Cara uji Kebutuhan Oksigen Biokimia (BOD)"},
        {"SNI", "SNI 6989.2:2019", "Air dan air limbah - Cara uji Kebutuhan Oksigen Kimiawi (COD)"},
        {"SNI", "SNI 6989.3:2019", "Air dan air limbah - Cara uji padatan tersuspensi total (TSS)"},
        {"SNI", "SNI 6989.11:2019", "Air dan air limbah - Cara uji derajat keasaman (pH)"},
        {"SNI", "SNI 6989.10:2011", "Air dan air limbah - Cara uji minyak dan lemak"},
        {"SNI", "SNI 6989.8:2009", "Air dan air limbah - Cara uji timbal (Pb) secara SSA nyala"},
        {"SNI", "SNI 6989.16:2009", "Air dan air limbah - Cara uji kadmium (Cd) secara SSA nyala"},
        {"SNI", "SNI 6989.27:2019", "Air dan air limbah - Cara uji padatan terlarut total (TDS)"},
        {"SNI", "SNI 6989.59:2008", "Air dan air limbah - Metoda pengambilan contoh air limbah"},
        {"SNI", "SNI 7117.12:2009", "Emisi gas buang - Cara uji partikulat secara isokinetik"},
        {"SNI", "SNI 19-7119.6-2005", "Udara ambien - Cara uji kadar nitrogen dioksida"},
        {"SNI", "SNI 17025:2017", "Persyaratan umum kompetensi laboratorium pengujian dan kalibrasi"},
        {"ASTM", "ASTM D1945-14", "Standard Test Method for Analysis of Natural Gas by Gas Chromatography"},
        {"ASTM", "ASTM D1946-90", "Standard Practice for Analysis of Reformed Gas by Gas Chromatography"},
        {"ASTM", "ASTM D3588-98", "Standard Practice for Calculating Heat Value and Relative Density of Gaseous Fuels"},
        {"ASTM", "ASTM D5504-20", "Standard Test Method for Determination of Sulfur Compounds in Natural Gas"},
        {"ASTM", "ASTM D1298-12b", "Standard Test Method for Density and Relative Density of Petroleum Products"},
        {"ASTM", "ASTM D4057-19", "Standard Practice for Manual Sampling of Petroleum and Petroleum Products"},
        {"ASTM", "ASTM D2163-14", "Standard Test Method for Determination of Hydrocarbons in LPG"},
        {"ASTM", "ASTM D4888-20", "Standard Test Method for Water Vapor in Natural Gas Using Length-of-Stain Tubes"},
        {"SM", "SM 5210 B", "Standard Methods - 5-Day Biochemical Oxygen Demand Test"},
        {"SM", "SM 5220 C", "Standard Methods - Closed Reflux Titrimetric Method for COD"},
        {"SM", "SM 2540 D", "Standard Methods - Total Suspended Solids Dried at 103-105 C"},
        {"SM", "SM 4500-H+ B", "Standard Methods - Electrometric Method for pH"},
        {"SM", "SM 3111 B", "Standard Methods - Direct Air-Acetylene Flame Method for Metals"},
        {"SM", "SM 4500-NH3 F", "Standard Methods - Phenate Method for Ammonia Nitrogen"},
        {"GPA", "GPA 2261-19", "Analysis for Natural Gas and Similar Gaseous Mixtures by Gas Chromatography"},
        {"GPA", "GPA 2172-19", "Calculation of Gross Heating Value, Relative Density and Compressibility Factor"},
        {"GPA", "GPA 2166-17", "Obtaining Natural Gas Samples for Analysis by Gas Chromatography"},
        {"GPA", "GPA 2177-19", "Analysis of Natural Gas Liquid Mixtures by Gas Chromatography"},
        {"GPA", "GPA 2145-16", "Table of Physical Properties for Hydrocarbons and Other Compounds"},
        {"ISO", "ISO/IEC 17025:2017", "General requirements for the competence of testing and calibration laboratories"},
        {"ISO", "ISO 6974-1:2012", "Natural gas - Determination of composition by gas chromatography"},
        {"ISO", "ISO 6976:2016", "Natural gas - Calculation of calorific values, density and Wobbe indices"},
        {"ISO", "ISO 5667-3:2018", "Water quality - Sampling - Preservation and handling of water samples"},
        {"ISO", "ISO 9001:2015", "Quality management systems - Requirements"},
        {"ISO", "ISO 14001:2015", "Environmental management systems - Requirements with guidance for use"},
        {"ISO", "ISO 8466-1:2021", "Water quality - Calibration and evaluation of analytical methods"},
        {"ISO", "ISO 15705:2002", "Water quality - Determination of the chemical oxygen demand index"},
        {"ISO", "ISO 13443:1996", "Natural gas - Standard reference conditions"},
        {"ISO", "ISO 10715:2022", "Natural gas - Sampling guidelines"},
        {"ASTM", "ASTM D6228-19", "Determination of Sulfur Compounds in Natural Gas by GC and Flame Photometric Detection"},
        {"ASTM", "ASTM E77-14", "Standard Test Method for Inspection and Verification of Thermometers"},
        {"SNI", "SNI 6989.30:2005", "Air dan air limbah - Cara uji kadar amonia secara spektrofotometri"},
        {"SNI", "SNI 6989.57:2008", "Air dan air limbah - Metoda pengambilan contoh air permukaan"},
        {"GPA", "GPA 2286-14", "Extended Analysis of Natural Gas and Similar Gaseous Mixtures by Temperature Programmed GC"},
        {"SM", "SM 5520 B", "Standard Methods - Partition-Gravimetric Method for Oil and Grease"},
        {"ISO", "ISO 12963:2017", "Gas analysis - Comparison methods for determining the composition of gas mixtures"},
        {"ASTM", "ASTM D7833-20", "Determination of Hydrocarbons and Non-Hydrocarbon Gases in Gaseous Mixtures by GC"},
        {"SNI", "SNI 8990:2021", "Kualitas air - Pengambilan contoh uji untuk keperluan pengujian mikrobiologi"},
    };

    private final BlimsService svc;
    private final BlimsQmsMasifKit kit;

    public BlimsQmsMasifMethodSeeder(BlimsService svc, BlimsQmsMasifKit kit) {
        this.svc = svc;
        this.kit = kit;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!this.kit.bolehJalan(LABEL)) {
            return;
        }
        int awal = this.kit.barisDibuat();
        LocalDate kini = LocalDate.now();

        this.lampiranMetode(kini);
        this.registerMetode(kini);
        this.standarAcuan(kini);
        this.parameterRegister(kini);
        this.validasiVerifikasi(kini);
        this.ketidakpastian(kini);

        System.out.println("[" + LABEL + "] " + (this.kit.barisDibuat() - awal)
                + " baris dibuat (lampiran metode, register metode, standar acuan, parameter register, VV, ketidakpastian).");
    }

    /* =========================================================== lampiran metode */

    /**
     * Berkas untuk ~80 entri metode yang sudah ada. Satu berkas aktif per entri:
     * {@code BlimsQmsMetodeController} menghapus baris lampiran lama setiap kali
     * berkas baru diunggah, jadi di sini pun tidak ada versi bertumpuk.
     */
    private void lampiranMetode(LocalDate kini) {
        List<BlimsMasterItem> metode = this.svc.masters("QMS_METODE");
        if (metode.isEmpty()) {
            System.out.println("[" + LABEL + "] QMS_METODE kosong - lampiran metode dilewati.");
            return;
        }
        int target = Math.min(80, metode.size());
        int dibuat = 0;
        for (int i = 0; i < metode.size() && dibuat < target; i++) {
            BlimsMasterItem m = metode.get(i);
            if (!this.svc.children("QMS_METODEFILE", m.getId()).isEmpty()) {
                continue;
            }
            String berkas = this.kit.berkasBerikut();
            if (berkas == null) {
                return;
            }
            LocalDate tgl = this.kit.tglAntara(kini.minusYears(4), kini.minusDays(10));
            this.kit.simpan(this.kit.b("QMS_METODEFILE").parentId(m.getId())
                    .code(nz(m.getC1()))
                    .c2(nz(m.getC2()))
                    .name(nz(m.getCode()).replace('/', '-') + ".pdf")
                    .c1(berkas)
                    .c3(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                    .c4(this.kit.waktuKerja(tgl).format(BlimsQmsMasifKit.F_WAKTU))
                    .status("Active"));
            dibuat++;
        }

        /* TKO tidak punya entri register - berkasnya lepas (parentId null, c2 kosong). */
        for (int i = 0; i < 6; i++) {
            String berkas = this.kit.berkasBerikut();
            if (berkas == null) {
                return;
            }
            LocalDate tgl = this.kit.tglAntara(kini.minusYears(3), kini);
            this.kit.simpan(this.kit.b("QMS_METODEFILE")
                    .code("TKO").c2("")
                    .name("TKO Laboratory & Environment Control " + (i + 1) + ".pdf")
                    .c1(berkas)
                    .c3(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                    .c4(this.kit.waktuKerja(tgl).format(BlimsQmsMasifKit.F_WAKTU))
                    .description("Tata Kerja Organisasi Laboratory & Environment Control.")
                    .status("Active"));
        }
    }

    /**
     * Register bertanda tangan per (jenis, lab). {@link BlimsQmsMetodeSeeder}
     * sudah memasang 6 register asli untuk TKI/TKPA; yang ditambah di sini
     * adalah pasangan yang belum punya register - dan untuk sebagiannya satu
     * versi lama supaya riwayat Superseded ada isinya.
     */
    private void registerMetode(LocalDate kini) {
        for (String jenis : JENIS_METODE) {
            if ("TKO".equals(jenis)) {
                continue;
            }
            for (String lab : LAB) {
                boolean sudahAda = false;
                for (BlimsMasterItem r : this.svc.masters("QMS_METODEREG")) {
                    if (jenis.equalsIgnoreCase(nz(r.getCode())) && lab.equalsIgnoreCase(nz(r.getC2()))) {
                        sudahAda = true;
                        break;
                    }
                }
                if (sudahAda) {
                    continue;
                }
                int versi = this.kit.peluang(50) ? 2 : 1;
                for (int v = 1; v <= versi; v++) {
                    String berkas = this.kit.berkasBerikut();
                    if (berkas == null) {
                        return;
                    }
                    boolean terakhir = v == versi;
                    LocalDate tgl = kini.minusYears((long) (versi - v) * 2L)
                            .minusDays((long) this.kit.antara(10, 300));
                    this.kit.simpan(this.kit.b("QMS_METODEREG")
                            .code(jenis).c2(lab)
                            .name("Register " + jenis + " " + lab + ".pdf")
                            .c1(berkas)
                            .c3(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                            .c4(this.kit.waktuKerja(tgl).format(BlimsQmsMasifKit.F_WAKTU))
                            .c6(terakhir ? "Y" : "N")
                            .status(terakhir ? "Active" : "Superseded"));
                }
            }
        }
    }

    /* ============================================================= standar acuan */

    private void standarAcuan(LocalDate kini) {
        if (!this.svc.masters("QMS_ACUANFILE").isEmpty()) {
            return;
        }
        /* 60 berkas tersebar ke lima folder badan penerbit; tiap folder dijamin
           terisi supaya tidak ada kartu folder yang kosong di layar. */
        List<String[]> antre = new ArrayList<String[]>();
        for (String[] s : STANDAR) {
            antre.add(s);
        }
        for (int i = 0; antre.size() < 60; i++) {
            String[] asal = STANDAR[i % STANDAR.length];
            antre.add(new String[]{asal[0], asal[1] + " (Reapproved " + this.kit.antara(2018, 2025) + ")", asal[2]});
        }
        for (String[] s : antre) {
            String berkas = this.kit.berkasBerikut();
            if (berkas == null) {
                return;
            }
            LocalDate tgl = this.kit.tglAntara(kini.minusYears(5), kini);
            this.kit.simpan(this.kit.b("QMS_ACUANFILE")
                    .code(s[0])
                    .c2(s[1])
                    .name(s[1].replace('/', '-').replace(':', '-') + ".pdf")
                    .c1(berkas)
                    .description(s[2])
                    .c3(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                    .c4(this.kit.waktuKerja(tgl).format(BlimsQmsMasifKit.F_WAKTU))
                    .status("Active"));
        }
        /* pastikan setiap badan punya minimal satu berkas */
        for (String kode : BADAN) {
            boolean ada = false;
            for (BlimsMasterItem f : this.svc.masters("QMS_ACUANFILE")) {
                if (kode.equalsIgnoreCase(nz(f.getCode()))) {
                    ada = true;
                    break;
                }
            }
            if (ada) {
                continue;
            }
            String berkas = this.kit.berkasBerikut();
            if (berkas == null) {
                return;
            }
            this.kit.simpan(this.kit.b("QMS_ACUANFILE")
                    .code(kode).c2(kode + " - dokumen acuan")
                    .name(kode + " acuan.pdf").c1(berkas)
                    .description("Dokumen acuan " + kode + ".")
                    .c3("admin")
                    .c4(this.kit.waktuKerja(kini).format(BlimsQmsMasifKit.F_WAKTU))
                    .status("Active"));
        }
    }

    /* ================================================= validasi &amp; verifikasi */

    private void validasiVerifikasi(LocalDate kini) {
        /* Ambang: BlimsQmsVvSeeder (@Order 76) sudah membuat 1 baris. */
        if (this.svc.masters("QMS_VV").size() > 3) {
            return;
        }
        List<BlimsMasterItem> parameter = this.parameterUji();
        if (parameter.isEmpty()) {
            System.out.println("[" + LABEL + "] daftar parameter TEST kosong - VV dilewati.");
            return;
        }
        List<String> kesimpulan = this.kit.sebar(new String[][]{
            {"Memenuhi", "62"}, {"Tidak Memenuhi", "14"}, {"Dalam Proses", "12"},
        });

        int ke = 0;
        for (int putaran = 0; putaran < 2 && ke < kesimpulan.size(); putaran++) {
            for (int i = 0; i < parameter.size() && ke < kesimpulan.size(); i++) {
                BlimsMasterItem p = parameter.get(i);
                String jenis = this.kit.peluang(60) ? "Verifikasi" : "Validasi";
                String simpul = kesimpulan.get(ke);
                LocalDate tgl = this.kit.tglAntara(kini.minusYears(5), kini.minusDays(5));
                String kodeParam = nz(p.getCode());

                BlimsMasterItem r = this.kit.simpan(this.kit.b("QMS_VV")
                        .code(kodeParam)
                        .name(jenis + " Metode " + nz(p.getName()))
                        .c1(jenis)
                        .c2(String.format("VV/%s/%d-%02d", jenis.substring(0, 3).toUpperCase(Locale.ROOT),
                                Integer.valueOf(tgl.getYear()), Integer.valueOf(ke + 1)))
                        .c3(tgl.format(BlimsQmsMasifKit.F_TGL))
                        .c4(this.kit.pilih(BlimsQmsMasifKit.PEJABAT))
                        .c5(simpul)
                        .c6(STANDAR[this.kit.acakInt(STANDAR.length)][1])
                        .description("Tidak Memenuhi".equals(simpul)
                                ? "Presisi antara belum memenuhi kriteria keberterimaan; metode diulang setelah perbaikan kondisi alat."
                                : "Dalam Proses".equals(simpul)
                                    ? "Pengumpulan data presisi dan akurasi masih berjalan."
                                    : "Linearitas, presisi, akurasi, LoD, dan LoQ memenuhi kriteria keberterimaan.")
                        .status("Active"));

                if (this.kit.peluang(75)) {
                    this.berkasRekaman("QMS_VVFILE", r.getId(), kodeParam,
                            "Rekaman " + jenis + " " + kodeParam + ".pdf", tgl);
                }
                ke++;
            }
        }
    }

    /* ========================================================== ketidakpastian */

    private void ketidakpastian(LocalDate kini) {
        /* Ambang: BlimsQmsVvSeeder (@Order 76) sudah membuat 1 baris. */
        if (this.svc.masters("QMS_KP").size() > 3) {
            return;
        }
        List<BlimsMasterItem> parameter = this.parameterUji();
        if (parameter.isEmpty()) {
            System.out.println("[" + LABEL + "] daftar parameter TEST kosong - estimasi ketidakpastian dilewati.");
            return;
        }
        int jml = Math.min(44, parameter.size());
        for (int i = 0; i < jml; i++) {
            BlimsMasterItem p = parameter.get(i);
            LocalDate tgl = this.kit.tglAntara(kini.minusYears(4), kini.minusDays(5));
            double u = this.kit.antara(5, 480) / 1000.0d;
            int k = this.kit.peluang(85) ? 2 : 3;
            String satuan = nz(p.getC4()).isEmpty() ? "mg/L" : nz(p.getC4());
            String kodeParam = nz(p.getCode());

            BlimsMasterItem r = this.kit.simpan(this.kit.b("QMS_KP")
                    .code(kodeParam)
                    .name("Estimasi Ketidakpastian " + nz(p.getName()))
                    .c1(tgl.format(BlimsQmsMasifKit.F_TGL))
                    .c2(String.format("KP/%d-%02d", Integer.valueOf(tgl.getYear()), Integer.valueOf(i + 1)))
                    .c3(String.format(Locale.ROOT, "%.3f", Double.valueOf(u)))
                    .c4(String.format(Locale.ROOT, "%.3f", Double.valueOf(u * k)))
                    .c5(String.valueOf(k))
                    .c6(satuan)
                    .description("Budget ketidakpastian mencakup komponen presisi, kalibrasi alat, "
                            + "kemurnian standar, dan pengenceran, pada tingkat kepercayaan sekitar 95%.")
                    .status("Active"));

            if (this.kit.peluang(70)) {
                this.berkasRekaman("QMS_KPFILE", r.getId(), kodeParam,
                        "Budget Ketidakpastian " + kodeParam + ".pdf", tgl);
            }
        }
    }

    /**
     * Berkas rekaman VV/KP. Keduanya MENUMPUK tanpa {@code c6} - controller-nya
     * tidak punya konsep versi aktif di sini, berkas baru hanya bertambah.
     */
    private void berkasRekaman(String module, Long indukId, String kodeParam,
                               String namaAsli, LocalDate tgl) {
        String berkas = this.kit.berkasBerikut();
        if (berkas == null) {
            return;
        }
        this.kit.simpan(this.kit.b(module).parentId(indukId)
                .code(kodeParam)
                .name(namaAsli)
                .c1(berkas)
                .c3(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                .c4(this.kit.waktuKerja(tgl).format(BlimsQmsMasifKit.F_WAKTU))
                .status("Active"));
    }

    /* ========================================================= standar eksternal */

    private void standarEksternal(LocalDate kini) {
        if (this.svc.masters("QMS_EXTSTD").size() > 2) {
            return;
        }
        List<String> berlaku = this.kit.sebar(new String[][]{
            {"Berlaku", "34"}, {"Digantikan", "10"}, {"Ditarik", "6"},
        });

        for (int i = 0; i < berlaku.size() && i < STANDAR.length; i++) {
            String[] s = STANDAR[i];
            String st = berlaku.get(i);
            LocalDate verifikasi = this.kit.tglAntara(kini.minusYears(3), kini.minusDays(5));

            BlimsMasterItem d = this.kit.simpan(this.kit.b("QMS_EXTSTD")
                    .code(s[1])
                    .name(s[2])
                    .c1(s[0])
                    .c2(String.valueOf(this.kit.antara(kini.getYear() - 12, kini.getYear())))
                    /* status keberlakuan ada di c3, BUKAN kolom status - kolom
                       status-nya dibiarkan Active persis seperti yang ditulis UI. */
                    .c3(st)
                    .c4(verifikasi.format(BlimsQmsMasifKit.F_TGL))
                    .c5(this.kit.pilih(LOKASI))
                    .c6(this.kit.pilih(BlimsQmsMasifKit.PEJABAT))
                    .description("Digantikan".equals(st)
                            ? "Telah digantikan edisi terbaru; salinan lama disimpan sebagai rujukan historis."
                            : "Ditarik".equals(st)
                                ? "Ditarik dari peredaran dan tidak boleh dipakai sebagai acuan pengujian."
                                : "Diverifikasi keberlakuannya terhadap situs resmi badan penerbit.")
                    .status("Active"));

            int berkasJml = this.kit.antara(1, 2);
            for (int f = 0; f < berkasJml; f++) {
                String berkas = this.kit.berkasBerikut();
                if (berkas == null) {
                    return;
                }
                this.kit.simpan(this.kit.b("QMS_EXTSTDFILE").parentId(d.getId())
                        .code(s[1])
                        .name(s[1].replace('/', '-').replace(':', '-')
                                + (f == 0 ? "" : " - lampiran") + ".pdf")
                        .c1(berkas)
                        .c3(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                        .c4(this.kit.waktuKerja(this.kit.tglAntara(verifikasi.minusYears(2), verifikasi))
                                .format(BlimsQmsMasifKit.F_WAKTU))
                        .status("Active"));
            }
        }
    }

    private void parameterRegister(LocalDate kini) {
        if (!this.svc.masters("QMS_PARAMREG").isEmpty()) {
            return;
        }
        String[][] params = {
            {"Gas Laboratory", "Natural Gas", "Komposisi Hidrokarbon (C1-C6+)", "% mol", "ASTM D1945-14", "Analisis komposisi gas dengan GC"},
            {"Gas Laboratory", "Natural Gas", "Nilai Kalor (Heating Value)", "BTU/scf", "ASTM D3588-98", "Perhitungan nilai kalor dari komposisi"},
            {"Gas Laboratory", "Natural Gas", "Senyawa Sulfur Total", "ppmv", "ASTM D5504-20", "Analisis sulfur dengan GC-SCD"},
            {"Gas Laboratory", "LPG", "Komposisi Hidrokarbon LPG", "% mol", "ASTM D2163-14", "Pengujian propana & butana"},
            {"Gas Laboratory", "Natural Gas", "Kadar Air (Moisture Content)", "lb/MMscf", "ASTM D4888-20", "Pengukuran kadar uap air"},
            {"Gas Laboratory", "LNG", "Komposisi LNG (C1-C5, N2)", "% mol", "GPA 2261-19", "Analisis komposisi LNG"},
            {"Wet Chemical", "Air Limbah", "Kebutuhan Oksigen Biokimia (BOD)", "mg/L", "SNI 6989.72:2009", "Uji BOD 5 hari"},
            {"Wet Chemical", "Air Limbah", "Kebutuhan Oksigen Kimiawi (COD)", "mg/L", "SNI 6989.2:2019", "Uji COD refluks tertutup"},
            {"Wet Chemical", "Air Limbah", "Total Suspended Solids (TSS)", "mg/L", "SNI 6989.3:2019", "Uji TSS gravimetri"},
            {"Wet Chemical", "Air Bersih", "Derajat Keasaman (pH)", "-", "SNI 6989.11:2019", "Pengukuran pH elektrometri"},
            {"Wet Chemical", "Air Limbah", "Minyak dan Lemak", "mg/L", "SNI 6989.10:2011", "Uji minyak & lemak gravimetri"},
            {"Wet Chemical", "Air Limbah", "Amonia Bebas (NH3-N)", "mg/L", "SNI 6989.30:2005", "Spektrofotometri fenat"},
            {"Environmental Control", "Udara Emisi", "Partikulat Isokinetik", "mg/Nm3", "SNI 7117.12:2009", "Pengambilan contoh partikulat emisi cerobong"},
            {"Environmental Control", "Udara Ambien", "Nitrogen Dioksida (NO2)", "ug/Nm3", "SNI 19-7119.6-2005", "Uji NO2 metode Griess Saltzman"},
            {"Environmental Control", "Udara Ambien", "Sulfur Dioksida (SO2)", "ug/Nm3", "SNI 19-7119.7-2005", "Uji SO2 metode Pararosanilin"},
            {"Environmental Control", "Air Permukaan", "Total Dissolved Solids (TDS)", "mg/L", "SNI 6989.27:2019", "Uji TDS gravimetri 180 C"},
            {"Wet Chemical", "Air Limbah", "Logam Berat Timbal (Pb)", "mg/L", "SNI 6989.8:2009", "Pengujian Pb dengan SSA nyala"},
            {"Wet Chemical", "Air Limbah", "Logam Berat Kadmium (Cd)", "mg/L", "SNI 6989.16:2009", "Pengujian Cd dengan SSA nyala"},
            {"Oil & Fuel Lab", "Minyak Pelumas", "Densitas & Relative Density", "g/cm3", "ASTM D1298-12b", "Metode hydrometer"},
            {"Water Laboratory", "Air Pendingin (Cooling Water)", "Klorida (Cl-)", "mg/L", "SM 4500-Cl- B", "Metode titrasi argentometri"}
        };

        for (int i = 0; i < params.length; i++) {
            String[] p = params[i];
            BlimsMasterItem item = this.kit.simpan(this.kit.b("QMS_PARAMREG")
                    .c1(p[0])
                    .c2(p[1])
                    .name(p[2])
                    .c3(p[3])
                    .c4(p[4])
                    .description(p[5])
                    .orderNo(i + 1)
                    .status("Active"));

            if (i < 14) {
                String berkas = this.kit.berkasBerikut();
                if (berkas != null) {
                    LocalDate tgl = this.kit.tglAntara(kini.minusYears(3), kini.minusDays(10));
                    this.kit.simpan(this.kit.b("QMS_PARAMREGFILE").parentId(item.getId())
                            .code("vv")
                            .name("Laporan Validasi " + p[2].replace('/', '-') + ".pdf")
                            .c1(berkas)
                            .c3(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                            .c4(this.kit.waktuKerja(tgl).format(BlimsQmsMasifKit.F_WAKTU))
                            .c6("Y")
                            .status("Active"));
                }
            }

            if (i % 2 == 0 || i < 10) {
                String berkas = this.kit.berkasBerikut();
                if (berkas != null) {
                    LocalDate tgl = this.kit.tglAntara(kini.minusYears(2), kini.minusDays(5));
                    this.kit.simpan(this.kit.b("QMS_PARAMREGFILE").parentId(item.getId())
                            .code("kp")
                            .name("Budget Ketidakpastian " + p[2].replace('/', '-') + ".pdf")
                            .c1(berkas)
                            .c3(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                            .c4(this.kit.waktuKerja(tgl).format(BlimsQmsMasifKit.F_WAKTU))
                            .c6("Y")
                            .status("Active"));
                }
            }
        }
    }

    /* ==================================================================== util */

    /** Parameter uji aktif dari module TEST - kunci-nilai untuk QMS_VV/QMS_KP.code. */
    private List<BlimsMasterItem> parameterUji() {
        List<BlimsMasterItem> keluar = new ArrayList<BlimsMasterItem>();
        for (BlimsMasterItem t : this.svc.masters("TEST")) {
            if (nz(t.getCode()).isEmpty() || "Inactive".equalsIgnoreCase(nz(t.getStatus()))) {
                continue;
            }
            keluar.add(t);
        }
        return keluar;
    }

    private static String nz(String s) {
        return s == null ? "" : s.trim();
    }
}
