package com.badak.laboratory.blims;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;

/**
 * Jadwal pengambilan sample rutin Wet Lab: sample point mana, parameter apa,
 * hari dan shift ke berapa.
 *
 * <p><b>Kenapa satu baris = satu pasangan (sample point, parameter), bukan satu
 * baris per hari-shift.</b> Peta kerja awalnya menyebut kunci
 * {@code <substance>|<HARI>|<SHIFT>}. Bentuk itu membuat satu kalimat jadwal yang
 * di kertas cuma sebaris -- "Filter Outlet, pH, sore, tiap hari" -- pecah menjadi
 * tujuh baris di basis data, dan admin lab yang mau menggeser jadwalnya harus
 * menyunting tujuh baris tanpa satu pun yang boleh terlewat. Karena syarat R-08
 * justru "lab bisa mengubahnya sendiri tanpa memanggil IT", bentuk yang dipakai
 * di sini adalah satu baris per pasangan, dengan POLA hari/shift sebagai teks.
 * Jumlah barisnya jadi 53, bukan ratusan, dan tiap baris dibaca seperti kalimat
 * aslinya di formulir lab.
 *
 * <p><b>Bentuk pola.</b> Segmen dipisah {@code ;}, tiap segmen
 * {@code HARI:SHIFT}. {@code HARI} boleh {@code *} yang berarti tiap hari.
 * {@code SHIFT} adalah gabungan huruf {@code P} (pagi), {@code S} (sore),
 * {@code M} (malam). Contoh:
 * <pre>
 *   *:S              sore, tiap hari
 *   *:PSM            pagi, sore, dan malam, tiap hari
 *   RABU:P           Rabu pagi saja
 *   RABU:S;MINGGU:S  Rabu sore dan Minggu sore
 *   *:M;SELASA:P     malam tiap hari, ditambah Selasa pagi
 * </pre>
 *
 * <p>Disimpan di {@code blims_master_item} modul {@code ROUTINE_SCHED} --
 * mengikuti cara modul lain, bukan tabel baru:
 * {@code code}={@code <substance>|<parameter>}, {@code c1}=substance,
 * {@code c2}=parameter, {@code c3}=pola, {@code name}=pola dalam bahasa manusia
 * (selalu diturunkan dari {@code c3} waktu menyimpan, jadi tidak bisa melenceng).
 */
@Service
public class BlimsRoutineSchedule {

    public static final String MODUL = "ROUTINE_SCHED";

    /** Urutan hari mengikuti kalender kerja, bukan abjad. */
    public static final List<String> HARI = Arrays.asList(
            "SENIN", "SELASA", "RABU", "KAMIS", "JUMAT", "SABTU", "MINGGU");

    public static final List<String> SHIFT = Arrays.asList("P", "S", "M");

    private static final Map<String, String> NAMA_SHIFT = new LinkedHashMap<String, String>();
    static {
        NAMA_SHIFT.put("P", "Pagi");
        NAMA_SHIFT.put("S", "Sore");
        NAMA_SHIFT.put("M", "Malam");
    }

    private final BlimsService svc;

    public BlimsRoutineSchedule(BlimsService svc) {
        this.svc = svc;
    }

    /* ================================================================== pola */

    /** Nama hari Indonesia untuk sebuah tanggal. */
    public static String hariDari(LocalDate tanggal) {
        if (tanggal == null) {
            return null;
        }
        // DayOfWeek.getValue(): Senin=1 .. Minggu=7, sama urutannya dengan HARI.
        return HARI.get(tanggal.getDayOfWeek().getValue() - 1);
    }

    /**
     * Apakah pola ini mencakup hari dan shift tersebut.
     *
     * <p>Pola kosong berarti TIDAK PERNAH, bukan selalu. Baris jadwal yang
     * polanya belum diisi adalah baris yang jadwalnya belum diketahui; menganggap
     * "belum diisi" sama dengan "tiap hari tiap shift" akan memunculkan parameter
     * yang tidak pernah dijadwalkan siapa pun.
     */
    public static boolean cocok(String pola, String hari, String shift) {
        if (pola == null || hari == null || shift == null) {
            return false;
        }
        String h = hari.trim().toUpperCase(Locale.ROOT);
        String s = shift.trim().toUpperCase(Locale.ROOT);
        if (s.isEmpty()) {
            return false;
        }
        for (String segmen : pola.split(";")) {
            String seg = segmen.trim();
            if (seg.isEmpty()) {
                continue;
            }
            int pisah = seg.indexOf(':');
            if (pisah < 0) {
                continue;
            }
            String segHari = seg.substring(0, pisah).trim().toUpperCase(Locale.ROOT);
            String segShift = seg.substring(pisah + 1).trim().toUpperCase(Locale.ROOT);
            if (!"*".equals(segHari) && !segHari.equals(h)) {
                continue;
            }
            if (segShift.indexOf(s.charAt(0)) >= 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * Membersihkan pola yang diketik orang menjadi bentuk baku, atau
     * {@code null} kalau tidak ada satu segmen pun yang sah.
     *
     * <p>Dipakai SEBELUM menyimpan. Pola yang salah ketik tidak boleh ikut
     * tersimpan diam-diam: hasilnya bukan error, melainkan parameter yang
     * diam-diam tidak pernah muncul di layar Register, dan itu jenis kesalahan
     * yang baru ketahuan berbulan-bulan kemudian.
     */
    public static String rapikanPola(String pola) {
        if (pola == null) {
            return null;
        }
        List<String> keluar = new ArrayList<String>();
        for (String segmen : pola.split(";")) {
            String seg = segmen.trim();
            if (seg.isEmpty()) {
                continue;
            }
            int pisah = seg.indexOf(':');
            if (pisah < 0) {
                continue;
            }
            String h = seg.substring(0, pisah).trim().toUpperCase(Locale.ROOT);
            String s = seg.substring(pisah + 1).trim().toUpperCase(Locale.ROOT);
            if (!"*".equals(h) && !HARI.contains(h)) {
                continue;
            }
            // Huruf shift diurutkan P-S-M dan dibuang duplikatnya, supaya dua pola
            // yang artinya sama juga tertulis sama dan bisa dibandingkan.
            StringBuilder shift = new StringBuilder();
            for (String kode : SHIFT) {
                if (s.contains(kode)) {
                    shift.append(kode);
                }
            }
            if (shift.length() == 0) {
                continue;
            }
            String baku = h + ":" + shift;
            if (!keluar.contains(baku)) {
                keluar.add(baku);
            }
        }
        return keluar.isEmpty() ? null : String.join(";", keluar);
    }

    /**
     * Menyusun pola dari centangan kisi hari x shift di layar admin.
     *
     * <p>Masukannya daftar {@code "HARI:SHIFT"} satu centang satu entri, mis.
     * {@code ["SENIN:P","SELASA:P",...]}. Keluarannya DIPADATKAN: shift yang
     * tercentang di ketujuh hari ditulis sekali sebagai {@code *}, sisanya per
     * hari. Tanpa pemadatan, "pagi tiap hari" tersimpan sebagai tujuh segmen dan
     * baris jadwal yang di formulir lab cuma sebaris jadi tidak bisa dikenali
     * lagi waktu dibaca ulang.
     *
     * <p>Contoh: malam tiap hari + Selasa pagi → {@code *:M;SELASA:P}.
     */
    public static String polaDariGrid(List<String> centang) {
        if (centang == null || centang.isEmpty()) {
            return null;
        }
        Map<String, LinkedHashSet<String>> perHari = new LinkedHashMap<String, LinkedHashSet<String>>();
        for (String hari : HARI) {
            perHari.put(hari, new LinkedHashSet<String>());
        }
        for (String c : centang) {
            if (c == null) {
                continue;
            }
            int pisah = c.indexOf(':');
            if (pisah < 0) {
                continue;
            }
            String h = c.substring(0, pisah).trim().toUpperCase(Locale.ROOT);
            String s = c.substring(pisah + 1).trim().toUpperCase(Locale.ROOT);
            if (!perHari.containsKey(h) || !SHIFT.contains(s)) {
                continue;
            }
            perHari.get(h).add(s);
        }

        // Shift yang ada di SEMUA hari -> ditulis sekali dengan '*'.
        LinkedHashSet<String> semua = new LinkedHashSet<String>();
        for (String kode : SHIFT) {
            boolean adaDiSemuaHari = true;
            for (String hari : HARI) {
                if (!perHari.get(hari).contains(kode)) {
                    adaDiSemuaHari = false;
                    break;
                }
            }
            if (adaDiSemuaHari) {
                semua.add(kode);
            }
        }

        List<String> segmen = new ArrayList<String>();
        if (!semua.isEmpty()) {
            segmen.add("*:" + gabungShift(semua));
        }
        for (String hari : HARI) {
            LinkedHashSet<String> sisa = new LinkedHashSet<String>(perHari.get(hari));
            sisa.removeAll(semua);
            if (!sisa.isEmpty()) {
                segmen.add(hari + ":" + gabungShift(sisa));
            }
        }
        return segmen.isEmpty() ? null : rapikanPola(String.join(";", segmen));
    }

    private static String gabungShift(java.util.Collection<String> kumpulan) {
        StringBuilder sb = new StringBuilder();
        for (String kode : SHIFT) {
            if (kumpulan.contains(kode)) {
                sb.append(kode);
            }
        }
        return sb.toString();
    }

    /** Pola dalam bahasa manusia, untuk ditampilkan dan disimpan di {@code name}. */
    public static String bacaPola(String pola) {
        String rapi = rapikanPola(pola);
        if (rapi == null) {
            return "(belum dijadwalkan)";
        }
        List<String> bagian = new ArrayList<String>();
        for (String seg : rapi.split(";")) {
            int pisah = seg.indexOf(':');
            String h = seg.substring(0, pisah);
            String s = seg.substring(pisah + 1);
            List<String> shift = new ArrayList<String>();
            for (int i = 0; i < s.length(); i++) {
                shift.add(NAMA_SHIFT.get(String.valueOf(s.charAt(i))));
            }
            String gabungShift = String.join(", ", shift);
            if ("*".equals(h)) {
                bagian.add(gabungShift + " tiap hari");
            } else {
                bagian.add(huruf(h) + " " + gabungShift.toLowerCase(Locale.ROOT));
            }
        }
        return String.join(" + ", bagian);
    }

    /** "SENIN" -> "Senin". */
    private static String huruf(String hari) {
        if (hari == null || hari.isEmpty()) {
            return "";
        }
        return hari.charAt(0) + hari.substring(1).toLowerCase(Locale.ROOT);
    }

    /* =============================================================== pencarian */

    /** Kunci baris jadwal untuk satu pasangan sample point + parameter. */
    public static String kunci(String substance, String parameter) {
        return (substance == null ? "" : substance.trim())
                + "|" + (parameter == null ? "" : parameter.trim());
    }

    /** Seluruh baris jadwal, urut sample point lalu parameter. */
    public List<BlimsMasterItem> semua() {
        return this.svc.masters(MODUL);
    }

    /** Baris jadwal milik satu sample point. */
    public List<BlimsMasterItem> untukSubstance(String substance) {
        List<BlimsMasterItem> keluar = new ArrayList<BlimsMasterItem>();
        if (substance == null || substance.trim().isEmpty()) {
            return keluar;
        }
        String cari = substance.trim();
        for (BlimsMasterItem m : semua()) {
            if (cari.equalsIgnoreCase(m.getC1())) {
                keluar.add(m);
            }
        }
        return keluar;
    }

    /**
     * Kode parameter yang dijadwalkan untuk satu sample point pada hari + shift
     * tertentu. Urutannya mengikuti urutan baris jadwal, bukan abjad, supaya
     * layar Register menampilkannya seperti di formulir lab.
     */
    public List<String> parameterUntuk(String substance, String hari, String shift) {
        List<String> keluar = new ArrayList<String>();
        for (BlimsMasterItem m : untukSubstance(substance)) {
            if (cocok(m.getC3(), hari, shift)
                    && m.getC2() != null && !m.getC2().trim().isEmpty()
                    && !keluar.contains(m.getC2().trim())) {
                keluar.add(m.getC2().trim());
            }
        }
        return keluar;
    }

    /**
     * Sample point mana saja yang punya pekerjaan pada hari + shift tersebut,
     * beserta parameternya. Dipakai layar Register Routine untuk mencentang
     * sendiri (R-36).
     */
    public Map<String, List<String>> jadwalHariIni(String hari, String shift) {
        Map<String, List<String>> keluar = new LinkedHashMap<String, List<String>>();
        for (BlimsMasterItem m : semua()) {
            if (!cocok(m.getC3(), hari, shift)) {
                continue;
            }
            String sub = m.getC1() == null ? "" : m.getC1().trim();
            String par = m.getC2() == null ? "" : m.getC2().trim();
            if (sub.isEmpty() || par.isEmpty()) {
                continue;
            }
            List<String> daftar = keluar.get(sub);
            if (daftar == null) {
                daftar = new ArrayList<String>();
                keluar.put(sub, daftar);
            }
            if (!daftar.contains(par)) {
                daftar.add(par);
            }
        }
        return keluar;
    }

    /**
     * Pasangan (sample point, parameter) yang terpasang di master Substance tapi
     * BELUM punya baris jadwal.
     *
     * <p>Ditampilkan di layar admin dengan sengaja. Empat pasangan memang belum
     * bisa diisi karena jadwalnya tidak terbaca di foto formulir, dan kalau tidak
     * pernah ditampilkan, "belum diisi" tidak bisa dibedakan dari "memang tidak
     * ada jadwalnya" -- selamanya.
     */
    public List<String[]> belumPunyaJadwal() {
        LinkedHashSet<String> sudah = new LinkedHashSet<String>();
        for (BlimsMasterItem m : semua()) {
            sudah.add(kunci(m.getC1(), m.getC2()).toUpperCase(Locale.ROOT));
        }
        List<String[]> keluar = new ArrayList<String[]>();
        for (BlimsMasterItem sub : this.svc.masters("SUBSTANCE")) {
            if (sub.getC2() == null || sub.getC2().trim().isEmpty()) {
                continue;
            }
            for (String par : sub.getC2().split(",")) {
                String p = par.trim();
                if (p.isEmpty()) {
                    continue;
                }
                if (!sudah.contains(kunci(sub.getCode(), p).toUpperCase(Locale.ROOT))) {
                    keluar.add(new String[] { sub.getCode(), sub.getName(), p });
                }
            }
        }
        return keluar;
    }
}
