package com.badak.laboratory.blims;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Direktori halaman/fitur di seluruh BLIMS -- dipakai oleh pencarian global di
 * dashboard Library (permintaan client 31 Jul 2026: "saya ingin bisa search apa
 * aja yang ada di BLIMS ini, kek mau register samples - Laboratory Data").
 *
 * Bukan pencarian data (sample/dokumen/dst, itu domain masing-masing module),
 * tapi pencarian NAMA HALAMAN/FITUR supaya pengguna bisa langsung diarahkan ke
 * halaman yang dimaksud dari mana saja lewat satu kotak cari, tanpa harus tahu
 * dulu ada di module mana. Daftar ini SATU SUMBER KEBENARAN diambil dari
 * navigasi nyata tiap module (bukan dikarang) -- untuk QMS malah dipakai ULANG
 * {@link BlimsQmsController#menu()} yang sudah jadi sumber tunggal nav+stub+
 * search QMS, supaya tidak ada dua daftar yang bisa saling tidak sinkron.
 */
final class BlimsSiteIndex {

    private BlimsSiteIndex() { }

    static final class Entry {
        final String module, title, url, icon;
        final boolean adminOnly;
        Entry(String module, String title, String url, String icon) { this(module, title, url, icon, false); }
        Entry(String module, String title, String url, String icon, boolean adminOnly) {
            this.module = module; this.title = title; this.url = url; this.icon = icon; this.adminOnly = adminOnly;
        }
    }

    private static final List<Entry> ENTRIES = new ArrayList<>();
    static {
        String LD = "Laboratory Data";
        ENTRIES.add(new Entry(LD, "Dashboard", "/laboratory", "home"));
        ENTRIES.add(new Entry(LD, "Trending Data", "/laboratory/trending", "insights"));
        ENTRIES.add(new Entry(LD, "Your Own Dashboard", "/laboratory/my-dashboard", "dashboard_customize"));
        ENTRIES.add(new Entry(LD, "Register Sample", "/laboratory/register", "add_circle"));
        ENTRIES.add(new Entry(LD, "Register Routine", "/laboratory/register-routine", "playlist_add_check"));
        ENTRIES.add(new Entry(LD, "Reception and Allocation", "/laboratory/reception", "apps"));
        ENTRIES.add(new Entry(LD, "Preparation", "/laboratory/preparation", "cleaning_services"));
        ENTRIES.add(new Entry(LD, "Result Entry", "/laboratory/result-entry", "table_chart"));
        ENTRIES.add(new Entry(LD, "Validation", "/laboratory/validation", "verified_user"));
        ENTRIES.add(new Entry(LD, "Approval", "/laboratory/approval", "approval"));
        ENTRIES.add(new Entry(LD, "Reporting and Invoicing", "/laboratory/reporting", "receipt_long"));
        ENTRIES.add(new Entry(LD, "Fast Track", "/laboratory/lab-management", "science"));
        ENTRIES.add(new Entry(LD, "Procedure", "/laboratory/modules", "extension"));
        ENTRIES.add(new Entry(LD, "Shift Report", "/laboratory/shift-report", "schedule"));
        ENTRIES.add(new Entry(LD, "Contact Person", "/laboratory/contact-person", "contacts"));
        ENTRIES.add(new Entry(LD, "Laboratory Layout", "/laboratory/lab-layout", "map"));

        String MPS = "Manpower & Schedule";
        ENTRIES.add(new Entry(MPS, "Dashboard", "/mps", "home"));
        ENTRIES.add(new Entry(MPS, "Manpower & Schedule", "/mps/manpower", "groups"));

        String ENV = "Environment Control";
        ENTRIES.add(new Entry(ENV, "Folder Dokumen", "/env", "folder_open"));

        String MNT = "Maintenance & Calibration";
        ENTRIES.add(new Entry(MNT, "Dashboard", "/mnt", "home"));
        ENTRIES.add(new Entry(MNT, "Register Alat", "/mnt/asset", "precision_manufacturing"));
        ENTRIES.add(new Entry(MNT, "Kalibrasi", "/mnt/calibration", "straighten"));
        ENTRIES.add(new Entry(MNT, "Preventive Maintenance", "/mnt/pm", "build"));
        ENTRIES.add(new Entry(MNT, "Kerusakan Alat", "/mnt/damage", "report_problem"));

        // Sebelumnya hanya 4 entri dan sudah basi. Seluruh 10 layar modul
        // didaftarkan supaya pencarian global benar-benar menemukan semuanya.
        String INV = "Laboratory Inventory";
        ENTRIES.add(new Entry(INV, "Dashboard", "/inv", "home"));
        ENTRIES.add(new Entry(INV, "Master Bahan", "/inv/item", "science"));
        ENTRIES.add(new Entry(INV, "Master Rak", "/inv/rak", "shelves"));
        ENTRIES.add(new Entry(INV, "Pemasok", "/inv/partner", "local_shipping"));
        ENTRIES.add(new Entry(INV, "Stok & Batch", "/inv/stock", "inventory_2"));
        ENTRIES.add(new Entry(INV, "Stock In", "/inv/stock-in", "move_to_inbox"));
        ENTRIES.add(new Entry(INV, "Stock Out", "/inv/stock-out", "outbox"));
        ENTRIES.add(new Entry(INV, "Transaksi", "/inv/trx", "sync_alt"));
        ENTRIES.add(new Entry(INV, "Stok Minimum", "/inv/low-stock", "warning"));
        ENTRIES.add(new Entry(INV, "Lab Assistant", "/inv/chat", "forum"));

        String LIB = "Library";
        ENTRIES.add(new Entry(LIB, "Beranda", "/library", "auto_stories"));
        ENTRIES.add(new Entry(LIB, "Tentang B-LIMS", "/library/about", "info"));
        ENTRIES.add(new Entry(LIB, "FAQ", "/library/faq", "help_outline"));
        ENTRIES.add(new Entry(LIB, "Data & Statistik", "/library/stats", "insights"));
        ENTRIES.add(new Entry(LIB, "Panduan & Dokumen", "/library/files", "description"));

        String QMS = "Quality Management System";
        ENTRIES.add(new Entry(QMS, "Dashboard", "/qms", "home"));
        for (BlimsQmsController.Cat cat : BlimsQmsController.menu()) {
            for (String[] it : cat.items) {
                String targetUrl = it[0].startsWith("/") ? it[0] : "/qms/p/" + it[0];
                ENTRIES.add(new Entry(QMS, it[1], targetUrl, "topic"));
            }
        }

        /* admin-only: dikelola lewat Media Center (/blims/media), tidak ada halaman
           terpisah untuk non-admin melihatnya selagi login -- disembunyikan dari
           pencarian untuk pengguna biasa supaya tidak jadi jalan buntu. */
        String MC = "Control Media Center";
        ENTRIES.add(new Entry(MC, "News & Pengumuman", "/media", "notes", true));
        ENTRIES.add(new Entry(MC, "Annual Report", "/media", "picture_as_pdf", true));
        ENTRIES.add(new Entry(MC, "Foto & Media Situs", "/media", "grid_view", true));
        // "Data Karyawan (HR)" DICABUT 26 Agu 2026 bersama seluruh data Oracle HR.
        // Dibuang juga dari indeks pencarian: hasil cari yang mengantar ke halaman
        // yang tidak ada lebih buruk daripada tidak ada hasil sama sekali.
    }

    /** cari lintas module berdasar kata kunci pada judul halaman (dan nama module).
        Judul yang DIAWALI kata kunci diranking lebih dulu daripada yang cuma
        mengandungnya di tengah -- supaya ketik satu huruf pun langsung terasa
        relevan (mis. "a" -> "Akta & SK"/"Annual Report" tampil duluan, bukan
        tenggelam di antara puluhan halaman yang cuma kebetulan mengandung "a"). */
    static List<Map<String, Object>> search(String q, boolean admin) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (q == null || q.trim().isEmpty()) return out;
        String needle = q.trim().toLowerCase(java.util.Locale.ROOT);
        List<Entry> matched = new ArrayList<>();
        for (Entry e : ENTRIES) {
            if (e.adminOnly && !admin) continue;
            if (e.title.toLowerCase(java.util.Locale.ROOT).contains(needle)
                    || e.module.toLowerCase(java.util.Locale.ROOT).contains(needle)) {
                matched.add(e);
            }
        }
        matched.sort(java.util.Comparator.comparingInt(e -> rank(e, needle)));
        for (Entry e : matched) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("pageResult", true);
            m.put("module", e.module);
            m.put("title", e.title);
            m.put("url", e.url);
            m.put("icon", e.icon);
            out.add(m);
        }
        return out;
    }

    private static int rank(Entry e, String needle) {
        String t = e.title.toLowerCase(java.util.Locale.ROOT);
        if (t.startsWith(needle)) return 0;
        if (t.contains(needle)) return 1;
        return 2; // hanya nama module yang cocok
    }
}
