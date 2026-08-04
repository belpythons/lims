package com.badak.laboratory.blims;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Data statis untuk landing page (login) & module selection.
 * Sengaja data-driven: menambah Annual Report tahun berikutnya cukup menambah satu baris di reports().
 * TIDAK menyentuh login/auth/role/permission.
 */
@Component
public class BlimsLandingData {

    static final String M_REPORT = "MEDIA_REPORT";

    private final BlimsService svc;

    public BlimsLandingData(BlimsService svc) {
        this.svc = svc;
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }

    private static Map<String, Object> m(Object... kv) {
        Map<String, Object> x = new LinkedHashMap<String, Object>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            x.put(String.valueOf(kv[i]), kv[i + 1]);
        }
        return x;
    }

    /* ---------------- Area laboratorium ----------------
     * "image" sejak 31 Jul 2026 berupa URL /blims/media-slot/{key} (bukan lagi nama
     * file statis langsung) -- supaya bisa diganti admin lewat Media Center. Endpoint
     * itu (BlimsMediaController) yang menjatuhkan ke berkas default kalau belum pernah
     * diganti, jadi di sini cukup tulis URL-nya saja. */
    public List<Map<String, Object>> labAreas() {
        List<Map<String, Object>> l = new ArrayList<Map<String, Object>>();
        l.add(m("slug", "wet-laboratory", "name", "Wet Laboratory", "url", "/wet-laboratory",
                "image", "/blims/media-slot/lab-wet",
                "tagline", "Analisis kimia basah dan preparasi contoh uji."));
        l.add(m("slug", "lng-laboratory", "name", "LNG Laboratory", "url", "/lng-laboratory",
                "image", "/blims/media-slot/lab-lng",
                "tagline", "Pengujian terkait produk LNG dan proses pencairan gas."));
        l.add(m("slug", "gas-laboratory", "name", "Gas Laboratory", "url", "/gas-laboratory",
                "image", "/blims/media-slot/lab-gas",
                "tagline", "Analisis komposisi gas dan pengujian terkait."));
        l.add(m("slug", "oil-laboratory", "name", "Oil Laboratory", "url", "/oil-laboratory",
                "image", "/blims/media-slot/lab-oil",
                "tagline", "Pengujian minyak, pelumas, dan produk terkait."));
        return l;
    }

    public Map<String, Object> labArea(String slug) {
        for (Map<String, Object> a : this.labAreas()) {
            if (a.get("slug").equals(slug)) return a;
        }
        return null;
    }

    /* ---------------- Kebijakan Mutu (teks resmi dari client) ---------------- */
    public List<Map<String, Object>> qualityPolicies() {
        List<Map<String, Object>> l = new ArrayList<Map<String, Object>>();
        l.add(m("short", "Standar & Ketertelusuran", "title", "Standar & Ketertelusuran Data",
                "body", "Laboratory & Environment Control PT Badak NGL memberikan layanan pengambilan contoh uji dan analisis laboratorium sesuai dengan standar ISO/IEC 17025:2017 dan PERMEN LHK No. P23 tahun 2020 sehingga mampu menghasilkan data yang handal, akurat, presisi dan tertelusur."));
        l.add(m("short", "Profesionalisme", "title", "Profesionalisme & Ketidakberpihakan",
                "body", "Manajemen Laboratory & Environment Control PT Badak NGL menjamin setiap aktivitas dilakukan secara profesional dan kerahasiaan Customer serta berkomitmen dalam menjaga ketidakberpihakan."));
        l.add(m("short", "Sistem Mutu & K3", "title", "Sistem Manajemen Mutu & K3",
                "body", "Seluruh personel Laboratory & Environment Control PT Badak NGL menerapkan dokumen sistem manajemen mutu yang mutakhir dan melakukan peningkatan berkelanjutan terhadap efektivitas sistem manajemen sesuai ISO/IEC 17025:2017, dan penerapan sistem mutu Laboratory & Environment Control sesuai PERMEN LHK No. P23 tahun 2020, berkomitmen mengimplementasikan keselamatan dan kesehatan kerja, serta pengelolaan limbah laboratorium."));
        l.add(m("short", "Pemeliharaan Sistem", "title", "Pemeliharaan & Pengembangan Sistem",
                "body", "Laboratory & Environment Control PT Badak NGL berkomitmen untuk memelihara dan mengembangkan sistem manajemen laboratorium sesuai dengan ISO/IEC 17025:2017 untuk meningkatkan efektivitas layanan laboratorium."));
        l.add(m("short", "Ramah Lingkungan", "title", "Ramah Lingkungan",
                "body", "Laboratory & Environment Control berkomitmen dalam penggunaan bahan kimia yang lebih ramah lingkungan dan prosedur uji yang lebih ramah lingkungan."));
        return l;
    }

    /* ---------------- Annual Report ----------------
     * Sejak 31 Jul 2026: disimpan di blims_master_item (module MEDIA_REPORT), dikelola
     * lewat halaman admin Media Center (/blims/media) -- bukan lagi hardcode di sini.
     * Seed awal (2026 & 2025, sama persis dengan data lama) ada di BlimsMediaSeeder.
     *   code=tahun, name=judul, description=deskripsi, c1=nama berkas tersimpan (kosong
     *   bila belum ada), status=Published (tersedia) / Draft (belum tersedia).
     */
    public List<Map<String, Object>> reports() {
        List<Map<String, Object>> l = new ArrayList<Map<String, Object>>();
        List<BlimsMasterItem> items = new ArrayList<BlimsMasterItem>(this.svc.masters(M_REPORT));
        items.sort((a, b) -> nz(b.getCode()).compareTo(nz(a.getCode())));
        for (BlimsMasterItem it : items) {
            boolean available = "Published".equalsIgnoreCase(nz(it.getStatus())) && !nz(it.getC1()).isEmpty();
            l.add(m("id", it.getId(), "year", it.getCode(), "title", it.getName(),
                    "available", available,
                    "file", available ? "/blims/media-file/reports/" + it.getC1() : null,
                    "description", nz(it.getDescription())));
        }
        return l;
    }

    /* ---------------- Modul (module selection) ----------------
     * available HANYA true bila route-nya benar-benar ada & bisa diakses pada instance ini.
     * Instance 8103 dikunci BLIMS-only, sehingga modul lain ditandai TBC.
     * "image" sejak 31 Jul 2026 berupa URL /blims/media-slot/{key} (lihat catatan sama
     * di labAreas()) -- foto kartu module bisa diganti admin lewat Media Center.
     */
    private static Map<String, Object> mod(String name, String slotKey, String desc, boolean available,
                                           String url, String badge) {
        return m("name", name, "image", "/blims/media-slot/" + slotKey, "description", desc,
                "available", available, "url", url, "badge", badge);
    }

    public List<Map<String, Object>> modules() {
        List<Map<String, Object>> l = new ArrayList<Map<String, Object>>();
        l.add(mod("Laboratory Data", "mod-laboratory-data",
                "Registrasi contoh uji, hasil analisa, validasi, approval, dan pelaporan (LIMS).",
                true, "/blims/laboratory", "Available"));
        l.add(mod("Maintenance & Calibration", "mod-maintenance",
                "Jadwal kalibrasi & preventive maintenance, hasil kalibrasi, dan data kerusakan alat.",
                true, "/blims/mnt", "Available"));
        l.add(mod("Laboratory Inventory", "mod-inventory",
                "Stok bahan, reagen, dan consumable: master bahan, batch & kedaluwarsa, transaksi.",
                true, "/blims/inv", "Available"));
        l.add(mod("Environment Control", "mod-environment",
                "Penyimpanan dokumen & data laboratory per folder -- unggah berkas, riwayat revisi, dan tanda tangan digital (B-Sign).",
                true, "/blims/env", "Available"));
        l.add(mod("Manpower & Schedule", "mod-manpower",
                "Personel, jadwal kerja, dan kompetensi/training.",
                true, "/blims/mps", "Available"));
        l.add(mod("Quality Management System", "mod-qms",
                "Dokumen mutu, prosedur, dan pengendalian kualitas.",
                true, "/blims/qms", "Available"));
        l.add(mod("Library", "mod-library",
                "Pusat informasi B-LIMS untuk departemen pengguna: pencarian, FAQ, data sistem, dan panduan.",
                true, "/blims/library", "Available"));
        return l;
    }
}
