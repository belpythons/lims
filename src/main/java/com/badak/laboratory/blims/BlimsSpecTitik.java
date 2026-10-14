package com.badak.laboratory.blims;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Spesifikasi &amp; TAT per SAMPLE POINT (13 Okt 2026).
 *
 * <p>Batas spesifikasi parameter dulu hanya satu per kode parameter (master
 * TEST num1/num2), padahal pH di Boiler Water dan pH di Cooling Water batasnya
 * beda. Lab meminta spesifikasi &amp; TAT ditetapkan per pasangan sample point +
 * parameter, didaftarkan terpusat di Administration &rarr; Master Parameter
 * (khusus admin).
 *
 * <p>Disimpan di blims_master_item module {@value #MOD}: code = kode sample point
 * (SUBSTANCE), c1 = kode parameter (TEST), num1/num2 = batas min/maks, c2 = TAT
 * dalam jam. Tidak ada tabel baru, jadi tidak perlu migrasi skema.
 *
 * <p>Semua tempat yang membaca batas spesifikasi memanggil {@link #efektif}:
 * kalau titik itu punya spesifikasi sendiri, itu yang dipakai; kalau tidak,
 * spesifikasi umum parameter (TEST) tetap berlaku seperti sebelumnya. Jadi
 * sebelum Lab mengisi apa pun, perilaku aplikasi tidak berubah.
 */
@Service
public class BlimsSpecTitik {

    public static final String MOD = "SPSPEC";

    /** 8104 memakai schema yang sama, jadi perubahan dari sana baru terlihat setelah TTL. */
    private static final long TTL_MS = 60_000L;

    private final BlimsService svc;
    private volatile Map<String, BlimsMasterItem> cache = Collections.emptyMap();
    private volatile long dimuat = 0L;

    public BlimsSpecTitik(BlimsService svc) {
        this.svc = svc;
    }

    public static String kunci(String substance, String test) {
        return nz(substance).toUpperCase(Locale.ROOT) + "|" + nz(test).toUpperCase(Locale.ROOT);
    }

    /** Semua baris SPSPEC per kunci substance|test. */
    public Map<String, BlimsMasterItem> peta() {
        long now = System.currentTimeMillis();
        if (now - this.dimuat > TTL_MS) {
            Map<String, BlimsMasterItem> m = new HashMap<>();
            for (BlimsMasterItem x : this.svc.masters(MOD)) {
                if (nz(x.getCode()).isEmpty() || nz(x.getC1()).isEmpty()) continue;
                m.put(kunci(x.getCode(), x.getC1()), x);
            }
            this.cache = m;
            this.dimuat = now;
        }
        return this.cache;
    }

    public void segarkan() {
        this.dimuat = 0L;
    }

    public BlimsMasterItem baris(String substance, String test) {
        return peta().get(kunci(substance, test));
    }

    /**
     * Master TEST dengan batas spesifikasi yang berlaku untuk sample point ini.
     * Mengembalikan SALINAN (objek baru, bukan entitas terkelola) bila ada
     * spesifikasi titik; selain itu master aslinya. Jangan disimpan.
     */
    public BlimsMasterItem efektif(BlimsMasterItem tm, String substance) {
        if (tm == null || nz(substance).isEmpty()) return tm;
        BlimsMasterItem sp = baris(substance, tm.getCode());
        if (sp == null || (sp.getNum1() == null && sp.getNum2() == null)) return tm;
        BlimsMasterItem e = BlimsMasterItem.builder()
                .id(tm.getId()).module(tm.getModule()).code(tm.getCode()).name(tm.getName())
                .description(tm.getDescription())
                .c1(tm.getC1()).c2(tm.getC2()).c3(tm.getC3()).c4(tm.getC4()).c5(tm.getC5())
                .c6(tm.getC6()).c7(tm.getC7()).c8(tm.getC8()).c9(tm.getC9())
                .num1(sp.getNum1()).num2(sp.getNum2())
                .status(tm.getStatus())
                .build();
        e.setParentId(tm.getParentId());
        e.setOrderNo(tm.getOrderNo());
        return e;
    }

    /** Sama dengan {@link #efektif(BlimsMasterItem, String)}, sample point diambil dari hasil uji. */
    public BlimsMasterItem efektif(BlimsMasterItem tm, BlimsSampleTest t) {
        return efektif(tm, t == null || t.getSample() == null ? null : t.getSample().getSubstanceCode());
    }

    /**
     * Kode metode (QMS_METODE) yang ditautkan ke baris master ini (c3, dipisah
     * titik koma). Daftar baru yang boleh diubah pemanggil; kosong bila tidak ada.
     * 14-10: c3 = metode (teks, dipisah ";"), c4 / c5 = berkas Verifikasi-Validasi /
     * Uncertainty ("path|nama asli"), c6 = LoQ.
     */
    public static List<String> daftarMetode(BlimsMasterItem sp) {
        List<String> out = new java.util.ArrayList<>();
        if (sp == null || sp.getC3() == null) return out;
        for (String k : sp.getC3().split("[;\\n]")) {
            String x = k.trim();
            if (!x.isEmpty() && !out.contains(x)) out.add(x);
        }
        return out;
    }

    /** Daftar semua baris SPSPEC (untuk halaman admin). */
    public List<BlimsMasterItem> semua() {
        return this.svc.masters(MOD);
    }

    private static String nz(String s) {
        return s == null ? "" : s.trim();
    }
}
