package com.badak.laboratory.blims;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Membaca berkas "Gas Analysis Report" keluaran GC (Agilent OpenLab, metode
 * GPA 2261) menjadi satu {@link Run} per berkas.
 *
 * <p>Berbeda dari {@link BlimsResultImporter} yang sengaja tidak memaksakan
 * format apa pun: berkas GC susunannya TETAP dan memuat hal-hal yang tidak bisa
 * diwakili pasangan parameter/nilai biasa —
 *
 * <ul>
 *   <li>satu berkas = satu <b>injeksi</b>, dan satu hasil uji butuh beberapa
 *       injeksi yang dirata-ratakan (permintaan rapat 20 Agu 2026);</li>
 *   <li>yang dipakai hanya kolom <b>Norm. Amount (%)</b> dan <b>HHV</b>,
 *       bukan kolom Amount / Peak Area / RF;</li>
 *   <li>baris <b>TOTAL</b> kolom Compound-nya KOSONG — parser umum melewatinya,
 *       padahal HHV total justru ada di baris itu;</li>
 *   <li>penanda <b>Manual Mod.</b> menyatakan datanya sempat diubah tangan di
 *       software alat, dan supervisor perlu tahu itu;</li>
 *   <li>baris <b>Evaluation</b> kedua memuat HHV hasil hitung ulang.</li>
 * </ul>
 *
 * <p>Kelas ini HANYA MEMBACA. Tidak ada satu nilai pun yang masuk basis data
 * dari sini — hasil bacanya ditampilkan dulu sebagai pratinjau bercentang, dan
 * analis yang memutuskan injeksi mana yang dipakai.
 */
@Service
public class BlimsGcReader {

    private static final Logger log = LoggerFactory.getLogger(BlimsGcReader.class);

    /** Satu berkas GC = satu injeksi. */
    public static class Run {
        private String berkas;
        private String namaSample;
        private String metode;
        private String instrumen;
        private String berkasData;
        private String tanggalInjeksi;
        private String kalibrasiTerakhir;
        private boolean manualMod;
        private String evaluasi;
        private String evaluasiCatatan;
        private String hhvHitungUlang;
        private String totalNorm;
        private String totalHhv;
        /** nama senyawa, urut seperti di berkas */
        private final List<String> compound = new ArrayList<String>();
        /** compound -> Norm. Amount (%) */
        private final Map<String, String> norm = new LinkedHashMap<String, String>();
        /** compound -> HHV */
        private final Map<String, String> hhv = new LinkedHashMap<String, String>();
        /** seluruh baris berkas apa adanya, untuk ditampilkan sebagai bukti */
        private final List<List<String>> mentah = new ArrayList<List<String>>();

        public String getBerkas() { return this.berkas; }
        public String getNamaSample() { return this.namaSample; }
        public String getMetode() { return this.metode; }
        public String getInstrumen() { return this.instrumen; }
        public String getBerkasData() { return this.berkasData; }
        public String getTanggalInjeksi() { return this.tanggalInjeksi; }
        public String getKalibrasiTerakhir() { return this.kalibrasiTerakhir; }
        public boolean isManualMod() { return this.manualMod; }
        public String getEvaluasi() { return this.evaluasi; }
        public String getEvaluasiCatatan() { return this.evaluasiCatatan; }
        public String getHhvHitungUlang() { return this.hhvHitungUlang; }
        public String getTotalNorm() { return this.totalNorm; }
        public String getTotalHhv() { return this.totalHhv; }
        public List<String> getCompound() { return this.compound; }
        public Map<String, String> getNorm() { return this.norm; }
        public Map<String, String> getHhv() { return this.hhv; }
        public List<List<String>> getMentah() { return this.mentah; }
    }

    /** Nama kolom yang dicari di baris kepala tabel senyawa. */
    private static final String KOL_COMPOUND = "compound";
    private static final String KOL_NORM = "norm. amount";
    private static final String KOL_HHV = "hhv";

    /**
     * Membaca beberapa berkas sekaligus. Berkas yang bukan laporan GC
     * dikembalikan lewat {@code bukanGc} supaya pemanggil bisa melemparnya ke
     * parser umum — jadi satu unggahan campuran tidak perlu ditolak.
     */
    public List<Run> baca(MultipartFile[] berkas, List<String> catatan, List<MultipartFile> bukanGc) {
        List<Run> hasil = new ArrayList<Run>();
        if (berkas == null) {
            return hasil;
        }
        for (MultipartFile f : berkas) {
            if (f == null || f.isEmpty()) {
                continue;
            }
            String nama = f.getOriginalFilename() == null ? "(tanpa nama)" : f.getOriginalFilename();
            try {
                List<List<String>> tabel = muat(f);
                if (barisKepala(tabel) < 0) {
                    if (bukanGc != null) {
                        bukanGc.add(f);
                    }
                    continue;
                }
                hasil.add(susun(tabel, nama));
            }
            catch (Exception e) {
                log.warn("Baca GC: berkas {} gagal: {}", nama, e.toString());
                catatan.add(nama + ": gagal dibaca sebagai laporan GC (" + e.getClass().getSimpleName() + ").");
            }
        }
        return hasil;
    }

    /* ------------------------------------------------------------------ baca */

    /**
     * Membaca berkas yang SUDAH tersimpan di disk menjadi tabel baris/kolom.
     *
     * <p>Dipakai layar "berkas mentah": bukti hasil uji harus bisa dilihat
     * lagi berbulan-bulan sesudah unggahannya, dan MultipartFile hanya hidup
     * selama satu permintaan.
     */
    public List<List<String>> muatDariBerkas(java.nio.file.Path p) throws Exception {
        List<List<String>> tabel = new ArrayList<List<String>>();
        BufferedReader r = new BufferedReader(new InputStreamReader(
                new java.io.FileInputStream(p.toFile()), StandardCharsets.UTF_8));
        try {
            String b;
            while ((b = r.readLine()) != null) {
                if (b.trim().isEmpty()) {
                    continue;
                }
                tabel.add(pecah(b));
            }
        }
        finally {
            r.close();
        }
        return tabel;
    }

    /** Nomor baris kepala tabel senyawa, atau -1 kalau bukan laporan GC. */
    public int nomorBarisKepala(List<List<String>> tabel) {
        return barisKepala(tabel);
    }

    private List<List<String>> muat(MultipartFile f) throws Exception {
        List<List<String>> tabel = new ArrayList<List<String>>();
        BufferedReader r = new BufferedReader(
                new InputStreamReader(f.getInputStream(), StandardCharsets.UTF_8));
        try {
            String b;
            while ((b = r.readLine()) != null) {
                if (b.trim().isEmpty()) {
                    continue;
                }
                tabel.add(pecah(b));
            }
        }
        finally {
            r.close();
        }
        return tabel;
    }

    /**
     * Nomor baris kepala tabel senyawa, atau -1 kalau berkas ini bukan laporan GC.
     *
     * <p>Syaratnya kolom <b>Compound</b> DAN salah satu dari Norm. Amount / HHV.
     * Hanya "Compound" saja tidak cukup: kata itu juga dipakai laporan alat lain.
     */
    private int barisKepala(List<List<String>> tabel) {
        int batas = Math.min(tabel.size(), 40);
        for (int i = 0; i < batas; i++) {
            List<String> k = tabel.get(i);
            if (kolom(k, KOL_COMPOUND) >= 0
                    && (kolom(k, KOL_NORM) >= 0 || kolom(k, KOL_HHV) >= 0)) {
                return i;
            }
        }
        return -1;
    }

    private Run susun(List<List<String>> tabel, String nama) {
        Run run = new Run();
        run.berkas = nama;
        run.mentah.addAll(tabel);

        int iKepala = barisKepala(tabel);
        List<String> kepala = tabel.get(iKepala);
        int cCompound = kolom(kepala, KOL_COMPOUND);
        int cNorm = kolom(kepala, KOL_NORM);
        int cHhv = kolom(kepala, KOL_HHV);

        /* --- metadata sebelum tabel ---------------------------------------
           Dibaca sebagai pasangan "label:" lalu sel berikutnya, bukan dari
           posisi kolom yang dipatok: satu baris berkas GC bisa memuat DUA
           pasangan sekaligus (mis. "Last Calibration Date:,8/20/2026,
           Manual Mod.:,Yes"), dan urutannya berbeda antar versi software. */
        for (int i = 0; i < iKepala; i++) {
            List<String> k = tabel.get(i);
            for (int c = 0; c + 1 < k.size(); c++) {
                String label = bersih(k.get(c));
                if (!label.endsWith(":")) {
                    continue;
                }
                String isi = bersih(k.get(c + 1));
                String kunci = kunciLabel(label);
                if (kunci.equals("sample name")) run.namaSample = isi;
                else if (kunci.equals("testing methods")) run.metode = isi;
                else if (kunci.equals("instrument")) run.instrumen = isi;
                else if (kunci.equals("data file")) run.berkasData = isi;
                else if (kunci.equals("injection date")) run.tanggalInjeksi = isi;
                else if (kunci.equals("last calibration date")) run.kalibrasiTerakhir = isi;
                else if (kunci.equals("manual mod")) run.manualMod = isi.equalsIgnoreCase("yes");
            }
        }

        /* --- tabel senyawa ------------------------------------------------ */
        for (int i = iKepala + 1; i < tabel.size(); i++) {
            List<String> k = tabel.get(i);
            String senyawa = sel(k, cCompound);

            /* Baris TOTAL: kolom Compound-nya KOSONG dan tulisan "TOTAL" ada di
               kolom lain (di berkas contoh: kolom RF). Inilah baris yang selama
               ini terlewat parser umum, padahal HHV totalnya ada di situ. */
            if (senyawa.isEmpty()) {
                if (adaKata(k, "total")) {
                    run.totalNorm = sel(k, cNorm);
                    run.totalHhv = sel(k, cHhv);
                }
                continue;
            }
            /* Baris sesudah tabel ("Evaluation:", "Analyst:", catatan Peak Area)
               ikut punya isi di kolom 0 -- dikenali dari label berakhiran ":". */
            if (senyawa.endsWith(":")) {
                break;
            }
            String n = sel(k, cNorm);
            String h = sel(k, cHhv);
            if (n.isEmpty() && h.isEmpty()) {
                continue;
            }
            run.compound.add(senyawa);
            run.norm.put(senyawa, n);
            run.hhv.put(senyawa, h);
        }

        /* --- baris sesudah tabel ------------------------------------------ */
        List<String> evaluasi = new ArrayList<String>();
        for (int i = iKepala + 1; i < tabel.size(); i++) {
            List<String> k = tabel.get(i);
            String label = bersih(sel(k, 0));
            if (label.equalsIgnoreCase("evaluation:")) {
                evaluasi.add(sel(k, 1));
            }
        }
        if (!evaluasi.isEmpty()) {
            run.evaluasi = evaluasi.get(0);
        }
        if (evaluasi.size() > 1) {
            run.evaluasiCatatan = evaluasi.get(evaluasi.size() - 1);
            run.hhvHitungUlang = hhvDariEvaluasi(run.evaluasiCatatan);
        }
        return run;
    }

    /**
     * HHV hasil hitung ulang dari baris Evaluation, mis.
     * {@code "Adjust Methane +0. HHV Recalculate to1090.6"} → {@code "1090.6"}.
     *
     * <p>Rapat 20 Agu 2026 menyebutnya {@code =RIGHT(sel evaluation, 6)}. Yang
     * dipakai di sini bentuk tahan-bantingnya: ambil deretan angka di UJUNG
     * teks. Hasilnya sama untuk berkas contoh ("1090.6", "1090.7"), tapi tetap
     * benar kalau angkanya nanti bukan 6 karakter — mis. "990.5" akan terpotong
     * jadi " 990.5" oleh RIGHT(6), dan "10905.5" akan terpotong jadi "0905.5".
     * Pak Paul sendiri sudah mewanti-wanti hal sejenis waktu melarang memakai
     * sel tetap B22 karena posisinya bergeser mengikuti jumlah senyawa.
     */
    static String hhvDariEvaluasi(String teks) {
        if (teks == null) {
            return null;
        }
        Matcher m = Pattern.compile("([0-9]+(?:[.,][0-9]+)?)\\s*$").matcher(teks.trim());
        if (m.find()) {
            return m.group(1);
        }
        String t = teks.trim();
        return t.length() >= 6 ? t.substring(t.length() - 6) : t;   // padanan RIGHT(sel, 6)
    }

    /* ------------------------------------------------------------------ bantu */

    /**
     * Menormalkan label metadata jadi kunci pembanding.
     *
     * <p>Titik di ujung IKUT dibuang, bukan hanya titik dua. Berkas GC menulis
     * {@code "Manual Mod.:"} — kalau hanya ":" yang dibuang, kuncinya jadi
     * "manual mod." dan tidak pernah cocok dengan "manual mod", sehingga penanda
     * intervensi manual selalu terbaca false. Persis itu yang terjadi pada
     * berkas contoh 1150 yang sebenarnya bertanda Yes.
     */
    private static String kunciLabel(String label) {
        String k = label.trim();
        while (k.endsWith(":") || k.endsWith(".")) {
            k = k.substring(0, k.length() - 1).trim();
        }
        return k.toLowerCase();
    }

    private static boolean adaKata(List<String> k, String kata) {
        for (String s : k) {
            if (s != null && s.trim().equalsIgnoreCase(kata)) {
                return true;
            }
        }
        return false;
    }

    private static String sel(List<String> k, int i) {
        return i >= 0 && i < k.size() && k.get(i) != null ? k.get(i).trim() : "";
    }

    private static String bersih(String s) {
        return s == null ? "" : s.trim();
    }

    /** Kolom yang namanya diawali/mengandung {@code nama} (huruf besar-kecil diabaikan). */
    private static int kolom(List<String> kepala, String nama) {
        for (int i = 0; i < kepala.size(); i++) {
            String h = bersih(kepala.get(i)).toLowerCase();
            if (!h.isEmpty() && h.startsWith(nama)) {
                return i;
            }
        }
        for (int i = 0; i < kepala.size(); i++) {
            String h = bersih(kepala.get(i)).toLowerCase();
            if (!h.isEmpty() && h.contains(nama)) {
                return i;
            }
        }
        return -1;
    }

    /** Pemecah CSV yang menghormati tanda kutip ganda. */
    private static List<String> pecah(String baris) {
        List<String> keluar = new ArrayList<String>();
        StringBuilder s = new StringBuilder();
        boolean dalamKutip = false;
        for (int i = 0; i < baris.length(); i++) {
            char c = baris.charAt(i);
            if (c == '"') {
                if (dalamKutip && i + 1 < baris.length() && baris.charAt(i + 1) == '"') {
                    s.append('"');
                    i++;
                } else {
                    dalamKutip = !dalamKutip;
                }
            } else if (c == ',' && !dalamKutip) {
                keluar.add(s.toString().trim());
                s.setLength(0);
            } else {
                s.append(c);
            }
        }
        keluar.add(s.toString().trim());
        return keluar;
    }
}
