package com.badak.laboratory.blims;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;

/**
 * Pemetaan satu parameter uji ke metode uji dan alat yang boleh dipakai
 * untuk parameter itu (R-17 dan R-18).
 *
 * <p>Dari rapat 20 Agu, blok [90]–[92]: <i>"memungkinkan ada satu parameter uji
 * dua metode tiga metode banyak ... metode uji A, B, C itu enggak bisa dong
 * digunain untuk mengukur pH"</i>, dan <i>"masing-masing parameter punya
 * instrumen yang berbeda"</i>. Jadi yang dibutuhkan bukan satu daftar metode
 * global, melainkan daftar per parameter.
 *
 * <p><b>Daftar metodenya diambil dari master QMS yang sudah ada</b>
 * ({@code QMS_METODE} — 177 dokumen TKI/TKPA milik client, lengkap dengan nomor
 * dan tanggal terbitnya), bukan daftar baru. Metode uji laboratorium adalah
 * dokumen mutu yang terkendali; membuat daftar kedua di modul lain berarti dua
 * daftar yang pasti berbeda isinya suatu saat nanti.
 *
 * <p><b>Pemetaannya sengaja dibiarkan KOSONG waktu fitur ini dipasang.</b>
 * Metode mana yang sah untuk parameter mana adalah keputusan mutu laboratorium,
 * bukan sesuatu yang bisa disimpulkan dari judul dokumen. Selama sebuah
 * parameter belum dipetakan, dropdown-nya menampilkan SELURUH metode aktif dan
 * layarnya mengatakan apa adanya bahwa parameter itu belum dipetakan — lebih
 * baik daripada daftar pendek hasil tebakan yang terlihat seperti sudah benar.
 */
@Service
public class BlimsParamMapping {

    /** Modul pemetaan parameter -> metode uji. */
    public static final String MODUL_METODE = "PARAM_METODE";
    /** Modul pemetaan parameter -> alat. */
    public static final String MODUL_ALAT = "PARAM_ALAT";

    /** Master tempat daftar metode uji sesungguhnya tinggal. */
    public static final String MODUL_SUMBER_METODE = "QMS_METODE";

    private final BlimsService svc;

    public BlimsParamMapping(BlimsService svc) {
        this.svc = svc;
    }

    public static String kunci(String parameter, String sasaran) {
        return (parameter == null ? "" : parameter.trim())
                + "|" + (sasaran == null ? "" : sasaran.trim());
    }

    /** Kode yang dipetakan ke sebuah parameter pada modul tertentu. */
    private List<String> kodeTerpetakan(String modul, String parameter) {
        List<String> keluar = new ArrayList<String>();
        if (parameter == null || parameter.trim().isEmpty()) {
            return keluar;
        }
        String cari = parameter.trim();
        for (BlimsMasterItem m : this.svc.masters(modul)) {
            if (cari.equalsIgnoreCase(m.getC1()) && m.getC2() != null
                    && !m.getC2().trim().isEmpty() && !keluar.contains(m.getC2().trim())) {
                keluar.add(m.getC2().trim());
            }
        }
        return keluar;
    }

    /** Apakah parameter ini sudah punya pemetaan metode sendiri. */
    public boolean metodeDipetakan(String parameter) {
        return !kodeTerpetakan(MODUL_METODE, parameter).isEmpty();
    }

    /** Apakah parameter ini sudah punya pemetaan alat sendiri. */
    public boolean alatDipetakan(String parameter) {
        return !kodeTerpetakan(MODUL_ALAT, parameter).isEmpty();
    }

    /**
     * Metode uji yang boleh dipakai untuk parameter ini.
     *
     * <p>Kalau belum dipetakan, yang dikembalikan adalah SELURUH metode aktif.
     * Mengembalikan daftar kosong akan membuat analis tidak bisa memilih metode
     * apa pun sampai admin selesai memetakan seluruh 69 parameter — pekerjaan
     * lab berhenti karena data master belum lengkap, dan itu tidak sepadan.
     */
    public List<BlimsMasterItem> metodeUntuk(String parameter) {
        List<String> dipetakan = kodeTerpetakan(MODUL_METODE, parameter);
        List<BlimsMasterItem> keluar = new ArrayList<BlimsMasterItem>();
        for (BlimsMasterItem m : this.svc.masters(MODUL_SUMBER_METODE)) {
            if ("Inactive".equalsIgnoreCase(m.getStatus())) {
                continue;
            }
            if (dipetakan.isEmpty() || dipetakan.contains(m.getCode())) {
                keluar.add(m);
            }
        }
        return keluar;
    }

    /**
     * Alat yang boleh dipakai untuk parameter ini. Sama seperti metode: belum
     * dipetakan berarti seluruh alat, bukan tidak ada satu pun.
     */
    public List<BlimsMasterItem> alatUntuk(String parameter) {
        List<String> dipetakan = kodeTerpetakan(MODUL_ALAT, parameter);
        List<BlimsMasterItem> keluar = new ArrayList<BlimsMasterItem>();
        for (BlimsMasterItem m : this.svc.masters("INSTRUMENT")) {
            if (dipetakan.isEmpty() || dipetakan.contains(m.getCode())) {
                keluar.add(m);
            }
        }
        return keluar;
    }

    /** Nama metode untuk sebuah kode, atau kodenya sendiri kalau tidak ketemu. */
    public String namaMetode(String kode) {
        if (kode == null || kode.trim().isEmpty()) {
            return "";
        }
        String cari = kode.trim();
        for (BlimsMasterItem m : this.svc.masters(MODUL_SUMBER_METODE)) {
            if (cari.equalsIgnoreCase(m.getCode())) {
                return m.getName() == null ? cari : m.getName();
            }
        }
        return cari;
    }

    /**
     * Mengganti seluruh pemetaan sebuah parameter dengan daftar baru.
     *
     * <p>Ganti-total, bukan tambah-saja: layar admin mengirimkan keadaan akhir
     * yang dilihat orangnya, dan menambah tanpa menghapus akan membuat baris
     * yang baru saja dilepas centangnya diam-diam tetap berlaku.
     */
    public int ganti(String modul, String parameter, List<String> kode) {
        String par = parameter == null ? "" : parameter.trim();
        if (par.isEmpty()) {
            return 0;
        }
        for (BlimsMasterItem m : this.svc.masters(modul)) {
            if (par.equalsIgnoreCase(m.getC1())) {
                this.svc.deleteMaster(m.getId());
            }
        }
        if (kode == null || kode.isEmpty()) {
            return 0;
        }
        LinkedHashSet<String> unik = new LinkedHashSet<String>();
        for (String k : kode) {
            if (k != null && !k.trim().isEmpty()) {
                unik.add(k.trim());
            }
        }
        int n = 0;
        for (String k : unik) {
            BlimsMasterItem m = new BlimsMasterItem();
            m.setModule(modul);
            m.setCode(kunci(par, k));
            m.setName(par + " → " + k);
            m.setC1(par);
            m.setC2(k);
            m.setStatus("Active");
            m.setOrderNo(Integer.valueOf(++n));
            this.svc.save(m);
        }
        return n;
    }

    /** Berapa parameter yang sudah punya pemetaan pada sebuah modul. */
    public int jumlahParameterTerpetakan(String modul) {
        LinkedHashSet<String> par = new LinkedHashSet<String>();
        for (BlimsMasterItem m : this.svc.masters(modul)) {
            if (m.getC1() != null && !m.getC1().trim().isEmpty()) {
                par.add(m.getC1().trim().toUpperCase(Locale.ROOT));
            }
        }
        return par.size();
    }
}
