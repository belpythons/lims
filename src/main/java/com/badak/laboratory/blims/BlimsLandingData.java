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

    private static Map<String, Object> m(Object... kv) {
        Map<String, Object> x = new LinkedHashMap<String, Object>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            x.put(String.valueOf(kv[i]), kv[i + 1]);
        }
        return x;
    }

    /* ---------------- Area laboratorium ---------------- */
    public List<Map<String, Object>> labAreas() {
        List<Map<String, Object>> l = new ArrayList<Map<String, Object>>();
        l.add(m("slug", "wet-laboratory", "name", "Wet Laboratory", "url", "/wet-laboratory",
                "image", "lab-wet.webp",
                "tagline", "Analisis kimia basah dan preparasi contoh uji."));
        l.add(m("slug", "lng-laboratory", "name", "LNG Laboratory", "url", "/lng-laboratory",
                "image", "lab-lng.webp",
                "tagline", "Pengujian terkait produk LNG dan proses pencairan gas."));
        l.add(m("slug", "gas-laboratory", "name", "Gas Laboratory", "url", "/gas-laboratory",
                "image", "lab-gas.webp",
                "tagline", "Analisis komposisi gas dan pengujian terkait."));
        l.add(m("slug", "oil-laboratory", "name", "Oil Laboratory", "url", "/oil-laboratory",
                "image", "lab-oil.webp",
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
     * available=false selama file PDF resmi belum diberikan client.
     * Menambah tahun baru: tambahkan satu baris report(...) dan taruh PDF-nya di static/docs/.
     */
    private static Map<String, Object> report(int year, boolean available, String file, String desc) {
        return m("year", year, "title", "Annual Report " + year, "available", available,
                "file", file, "description", desc);
    }

    public List<Map<String, Object>> reports() {
        List<Map<String, Object>> l = new ArrayList<Map<String, Object>>();
        l.add(report(2026, false, null,
                "Laporan tahunan Laboratory & Environment Control periode 2026. Dokumen resmi belum tersedia."));
        l.add(report(2025, false, null,
                "Laporan tahunan Laboratory & Environment Control periode 2025. Dokumen resmi belum tersedia."));
        return l;
    }

    /* ---------------- Modul (module selection) ----------------
     * available HANYA true bila route-nya benar-benar ada & bisa diakses pada instance ini.
     * Instance 8103 dikunci BLIMS-only, sehingga modul lain ditandai TBC.
     */
    private static Map<String, Object> mod(String name, String image, String desc, boolean available,
                                           String url, String badge) {
        return m("name", name, "image", image, "description", desc,
                "available", available, "url", url, "badge", badge);
    }

    public List<Map<String, Object>> modules() {
        List<Map<String, Object>> l = new ArrayList<Map<String, Object>>();
        l.add(mod("Laboratory Data", "mod-laboratory-data.webp",
                "Registrasi contoh uji, hasil analisa, validasi, approval, dan pelaporan (LIMS).",
                true, "/blims", "Available"));
        l.add(mod("Maintenance & Calibration", "mod-maintenance.webp",
                "Jadwal kalibrasi & preventive maintenance, hasil kalibrasi, dan data kerusakan alat.",
                true, "/blims/mnt", "Available"));
        l.add(mod("Laboratory Inventory", "mod-inventory.webp",
                "Stok bahan, reagen, dan consumable: master bahan, batch & kedaluwarsa, transaksi.",
                true, "/blims/inv", "Available"));
        l.add(mod("Environment Control", "mod-environment.webp",
                "Penyimpanan dokumen & data laboratory per folder -- unggah berkas, riwayat revisi, dan tanda tangan digital (B-Sign).",
                true, "/blims/env", "Available"));
        l.add(mod("Manpower & Schedule", "mod-manpower.webp",
                "Personel, jadwal kerja, dan kompetensi/training.",
                true, "/blims/mps", "Available"));
        l.add(mod("Quality Management System", "mod-qms.webp",
                "Dokumen mutu, prosedur, dan pengendalian kualitas.",
                true, "/blims/qms", "Available"));
        l.add(mod("Library", "mod-library.webp",
                "Dokumen, SOP, dan referensi digital laboratorium.",
                false, null, "TBC"));
        return l;
    }
}
