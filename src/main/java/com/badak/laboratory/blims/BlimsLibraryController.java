package com.badak.laboratory.blims;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.Principal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Module <b>Library</b> — pusat informasi B-LIMS untuk DEPARTEMEN LAIN
 * (pengguna/"customer" laboratorium), bukan untuk tim lab sendiri.
 *
 * <h3>Perubahan besar 4 Agu 2026 — dari perpustakaan buku menjadi pusat informasi</h3>
 * Versi pertama (31 Jul 2026) dibuat sebagai perpustakaan sungguhan: katalog buku
 * fisik, peminjaman/pengembalian, kategori. Client menilai itu tidak relevan —
 * <b>laboratorium ini tidak punya koleksi buku</b>. Yang dibutuhkan departemen lain
 * adalah: memahami B-LIMS itu apa, mencari fitur/halaman, membaca FAQ, dan melihat
 * angka-angka nyata sistem.
 *
 * Maka DIHAPUS: Katalog Buku, Pinjaman, Kategori (beserta rute, template, dan
 * penanganan sampul buku). Nama module tetap "Library" atas permintaan client.
 *
 * Saat dihapus, koleksi memang kosong — 0 buku, 0 kategori, 0 soft file — jadi tidak
 * ada data client yang hilang. Yang tersisa hanya 2 baris LIB_LOAN bekas uji coba
 * 31 Jul 2026 yang bukunya sudah tidak ada; baris itu SENGAJA dibiarkan di database
 * (tidak dihapus borongan), hanya tidak lagi punya halaman.
 *
 * <h3>Isi sekarang</h3>
 * <ul>
 *   <li>{@code /blims/library}        — Beranda: pencarian besar + ringkasan + peta module</li>
 *   <li>{@code /blims/library/about}  — Tentang B-LIMS: apa, siapa, alur kerja 7 tahap</li>
 *   <li>{@code /blims/library/faq}    — Pertanyaan yang sering diajukan</li>
 *   <li>{@code /blims/library/stats}  — Data &amp; Statistik, angka LANGSUNG dari database</li>
 *   <li>{@code /blims/library/files}  — Panduan &amp; Dokumen (unduhan), dikelola admin</li>
 * </ul>
 *
 * <h3>Aturan isi: tidak ada satu angka pun yang dikarang</h3>
 * Seluruh angka di halaman Statistik dihitung saat itu juga dari
 * {@code blims_master_item} / tabel sample lewat {@link BlimsService}, dan jumlah
 * karyawan dari Oracle HR lewat {@link BlimsHrService}. Kalau Oracle HR tidak
 * tersambung, angkanya ditampilkan sebagai "—", BUKAN diganti angka tebakan.
 * Isi FAQ &amp; Tentang hanya menjelaskan hal yang benar-benar ada di aplikasi
 * (alur, module, sumber data, peran) — tidak ada nomor telepon, email, target
 * waktu penyelesaian, atau tarif yang dikarang.
 *
 * Penyimpanan tetap TANPA tabel baru — hanya {@code LIB_FILE} yang masih dipakai:
 *   name=judul, description=deskripsi, c1=nama berkas tersimpan, c2=nama asli,
 *   c3=ekstensi, c4=diunggah oleh, num1=ukuran (bytes), status=Active
 */
@Controller
public class BlimsLibraryController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/library/";
    private static final long MAX_FILE_BYTES = 60L * 1024 * 1024;

    static final String M_FILE = "LIB_FILE";

    private final BlimsService svc;
    private final BlimsHrService hr;

    public BlimsLibraryController(BlimsService svc, BlimsHrService hr) {
        this.svc = svc;
        this.hr = hr;
    }

    private boolean isAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    private void shell(Model model, Authentication auth, Principal p, String active) {
        model.addAttribute("active", active);
        model.addAttribute("isAdmin", isAdmin(auth));
        model.addAttribute("displayName", p != null ? p.getName() : "Pengguna");
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
    private static String blank(String s) { return s == null ? "" : s; }

    private List<BlimsMasterItem> allFiles() {
        List<BlimsMasterItem> f = new ArrayList<>(this.svc.masters(M_FILE));
        f.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getName()).toLowerCase(Locale.ROOT)));
        return f;
    }

    private boolean matches(BlimsMasterItem it, String q) {
        if (q == null || q.trim().isEmpty()) return true;
        String needle = q.trim().toLowerCase(Locale.ROOT);
        return nz(it.getName()).toLowerCase(Locale.ROOT).contains(needle)
                || nz(it.getDescription()).toLowerCase(Locale.ROOT).contains(needle)
                || nz(it.getC1()).toLowerCase(Locale.ROOT).contains(needle)
                || nz(it.getCode()).toLowerCase(Locale.ROOT).contains(needle);
    }

    private Map<String, Object> fileMap(BlimsMasterItem f) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", f.getId());
        m.put("title", blank(f.getName()));
        m.put("description", blank(f.getDescription()));
        m.put("type", blank(f.getC3()).toUpperCase(Locale.ROOT));
        m.put("uploadedBy", blank(f.getC4()));
        m.put("sizeKb", f.getNum1() == null ? 0 : Math.round(f.getNum1() / 1024.0));
        m.put("url", "/blims/library/file/" + f.getId());
        return m;
    }

    /* ==================================================================
       hitungan nyata dari database — dipakai Beranda & halaman Statistik
       ================================================================== */

    private int count(String module) {
        try {
            return this.svc.masters(module).size();
        } catch (Exception e) {
            return 0;
        }
    }

    /** jumlah karyawan aktif di Oracle HR; null kalau HR tidak tersambung */
    private Integer hrCount() {
        try {
            Map<String, Object> d = this.hr.diagnosa();
            if (!Boolean.TRUE.equals(d.get("tersambung"))) return null;
            Object n = d.get("jumlah");
            return n instanceof Number ? ((Number) n).intValue() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private List<BlimsSample> allSamples() {
        try {
            return this.svc.findSamples(null, null, null, null, null, null, null, null);
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private static Map<String, Object> stat(String icon, String label, Object value,
                                            String hint, String color) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("icon", icon);
        m.put("label", label);
        m.put("value", value == null ? "—" : value);
        m.put("hint", hint);
        m.put("color", color);
        return m;
    }

    private static Map<String, Object> mod(String name, String desc, String url,
                                           String icon, String color) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", name);
        m.put("desc", desc);
        m.put("url", url);
        m.put("icon", icon);
        m.put("color", color);
        return m;
    }

    /** peta module B-LIMS — nama & tujuan, dipakai Beranda dan halaman Tentang */
    private List<Map<String, Object>> modules() {
        List<Map<String, Object>> l = new ArrayList<>();
        l.add(mod("Laboratory Data", "Inti B-LIMS: pendaftaran contoh uji sampai penerbitan hasil, "
                + "lengkap dengan tahapan validasi dan approval.",
                "/blims/laboratory", "science", "#0e9384"));
        l.add(mod("Quality Management System", "Dokumen mutu, audit internal & eksternal, temuan dan "
                + "tindakan perbaikan (CAPA), kompetensi serta pelatihan personel.",
                "/blims/qms", "verified", "#2563eb"));
        l.add(mod("Manpower & Schedule", "Data personel laboratorium, pembagian crew/shift, "
                + "dan jadwal kegiatan.",
                "/blims/mps", "groups", "#7c3aed"));
        l.add(mod("Maintenance & Calibration", "Register alat laboratorium, jadwal kalibrasi, "
                + "preventive maintenance, dan pencatatan kerusakan alat.",
                "/blims/mnt", "build", "#d97706"));
        l.add(mod("Inventory", "Master bahan/reagen, stok per batch beserta tanggal kedaluwarsa, "
                + "dan transaksi pemakaian.",
                "/blims/inv", "inventory_2", "#0891b2"));
        l.add(mod("Environment Control", "Folder dan dokumen pengendalian lingkungan.",
                "/blims/env", "eco", "#16a34a"));
        l.add(mod("Media Center", "Berita, pengumuman, laporan tahunan, dan galeri foto laboratorium.",
                "/blims/media", "campaign", "#db2777"));
        l.add(mod("Library", "Halaman yang sedang Anda buka: penjelasan B-LIMS, FAQ, data sistem, "
                + "dan panduan yang bisa diunduh.",
                "/blims/library", "auto_stories", "#0a3d62"));
        return l;
    }

    /** tujuh tahap alur kerja contoh uji — sesuai urutan nyata di module Laboratory Data */
    private List<Map<String, Object>> workflow() {
        List<Map<String, Object>> l = new ArrayList<>();
        String[][] w = {
            {"1", "Register Sample", "Contoh uji didaftarkan: asal, jenis bahan, parameter yang diminta, "
                    + "jumlah, dan target penyelesaian.", "/blims/laboratory/register"},
            {"2", "Reception and Allocation", "Contoh uji diterima secara resmi oleh laboratorium dan "
                    + "dialokasikan ke analis.", "/blims/laboratory/reception"},
            {"3", "Preparation", "Preparasi contoh uji sebelum dianalisa — pembagian aliquot, "
                    + "perlakuan awal, dan penandaan wadah.", "/blims/laboratory/preparation"},
            {"4", "Result Entry", "Analis memasukkan hasil pengujian per parameter.",
                    "/blims/laboratory/result-entry"},
            {"5", "Validation", "Hasil diperiksa terhadap spesifikasi dan kewajaran data sebelum "
                    + "diteruskan.", "/blims/laboratory/validation"},
            {"6", "Approval", "Persetujuan akhir oleh pemegang kewenangan sebelum hasil dinyatakan sah.",
                    "/blims/laboratory/approval"},
            {"7", "Reporting and Invoicing", "Penerbitan laporan hasil uji dan rekap penagihannya.",
                    "/blims/laboratory/reporting"},
        };
        for (String[] r : w) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("no", r[0]);
            m.put("title", r[1]);
            m.put("desc", r[2]);
            m.put("url", r[3]);
            l.add(m);
        }
        return l;
    }

    /* ==================================================================
       Beranda
       ================================================================== */
    @GetMapping({"/blims/library", "/blims/library/"})
    public String dashboard(@RequestParam(required = false) String q,
                            Model model, Authentication auth, Principal p) {
        shell(model, auth, p, "dashboard");

        model.addAttribute("q", nz(q));
        List<Map<String, Object>> pageResults = new ArrayList<>();
        List<Map<String, Object>> fileResults = new ArrayList<>();
        if (q != null && !q.trim().isEmpty()) {
            pageResults = BlimsSiteIndex.search(q, isAdmin(auth));
            for (BlimsMasterItem f : allFiles()) if (matches(f, q)) fileResults.add(fileMap(f));
        }
        model.addAttribute("pageResults", pageResults);
        model.addAttribute("fileResults", fileResults);

        /* ringkasan singkat di beranda — angka nyata, bukan hiasan */
        List<BlimsSample> samples = allSamples();
        List<Map<String, Object>> kpis = new ArrayList<>();
        kpis.add(stat("science", "Contoh uji terdaftar", samples.size(),
                "Total sample di Laboratory Data", "#0e9384"));
        kpis.add(stat("checklist", "Parameter uji tersedia", count("TEST"),
                "Jenis pengujian yang bisa diminta", "#2563eb"));
        kpis.add(stat("category", "Jenis bahan (substance)", count("SUBSTANCE"),
                "Bahan yang biasa diuji", "#7c3aed"));
        Integer hrN = hrCount();
        kpis.add(stat("groups", "Personel laboratorium", count("MPS_PERSON"),
                hrN == null ? "Section LAB & ENVIRONMENT CONTROL"
                            : "Dari " + hrN + " karyawan aktif di Oracle HR", "#d97706"));
        model.addAttribute("kpis", kpis);

        model.addAttribute("modules", modules());
        model.addAttribute("totalFiles", allFiles().size());
        return "blims/library-dashboard";
    }

    /** Saran pencarian langsung sambil mengetik (dropdown di kotak cari Beranda) —
        halaman/fitur B-LIMS + panduan yang bisa diunduh. */
    @GetMapping(value = {"/blims/library/api/suggest"}, produces = "application/json")
    @ResponseBody
    public List<Map<String, Object>> suggest(@RequestParam(name = "q", required = false) String q,
                                             Authentication auth) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (q == null || q.trim().isEmpty()) return out;

        int n = 0;
        for (Map<String, Object> pr : BlimsSiteIndex.search(q, isAdmin(auth))) {
            if (n >= 6) break;
            out.add(suggestion("page", (String) pr.get("title"), (String) pr.get("module"),
                    (String) pr.get("url"), (String) pr.get("icon")));
            n++;
        }
        n = 0;
        for (BlimsMasterItem f : allFiles()) {
            if (n >= 3) break;
            if (!matches(f, q)) continue;
            out.add(suggestion("file", blank(f.getName()), "Panduan & Dokumen",
                    "/blims/library/files", "description"));
            n++;
        }
        return out;
    }

    private static Map<String, Object> suggestion(String type, String title, String subtitle,
                                                  String url, String icon) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", type);
        m.put("title", title);
        m.put("subtitle", subtitle);
        m.put("url", url);
        m.put("icon", icon);
        return m;
    }

    /* ==================================================================
       Tentang B-LIMS
       ================================================================== */
    @GetMapping({"/blims/library/about"})
    public String about(Model model, Authentication auth, Principal p) {
        shell(model, auth, p, "about");
        model.addAttribute("modules", modules());
        model.addAttribute("workflow", workflow());
        model.addAttribute("hrCount", hrCount());
        model.addAttribute("labPeople", count("MPS_PERSON"));
        model.addAttribute("sectionName", BlimsHrService.SECTION_LAB_NAMA);
        return "blims/library-about";
    }

    /* ==================================================================
       FAQ
       ================================================================== */
    @GetMapping({"/blims/library/faq"})
    public String faq(Model model, Authentication auth, Principal p) {
        shell(model, auth, p, "faq");

        Integer hrN = hrCount();
        String hrTxt = hrN == null ? "seluruh karyawan aktif" : hrN + " karyawan aktif";

        List<Map<String, Object>> groups = new ArrayList<>();

        groups.add(faqGroup("Dasar", "help_outline", new String[][]{
            {"Apa itu B-LIMS?",
             "B-LIMS (Badak Laboratory Information Management System) adalah aplikasi yang dipakai "
             + "Laboratorium PT Badak NGL untuk mencatat dan mengelola seluruh pekerjaan laboratorium "
             + "secara elektronik — mulai dari contoh uji didaftarkan, dianalisa, divalidasi, disetujui, "
             + "sampai laporan hasil ujinya terbit. Selain data pengujian, B-LIMS juga menampung sistem "
             + "mutu, data alat, bahan, dan personel laboratorium."},
            {"Siapa yang memakai B-LIMS?",
             "Tim Laboratorium sebagai pelaksana, dan departemen lain sebagai pengguna layanan "
             + "laboratorium. Halaman Library ini memang disiapkan untuk departemen pengguna: "
             + "berisi penjelasan, FAQ, data sistem, dan panduan yang bisa diunduh."},
            {"Module apa saja yang ada di B-LIMS?",
             "Ada delapan: Laboratory Data, Quality Management System (QMS), Manpower & Schedule, "
             + "Maintenance & Calibration, Inventory, Environment Control, Media Center, dan Library. "
             + "Rincian tiap module ada di halaman Tentang B-LIMS."},
            {"Bagaimana cara berpindah antar module?",
             "Lewat tombol \"Pilih Module\" di kanan atas setiap halaman. Halaman itu menampilkan "
             + "seluruh module yang bisa Anda akses."},
        }));

        groups.add(faqGroup("Alur pengujian", "science", new String[][]{
            {"Bagaimana alur contoh uji dari masuk sampai keluar hasilnya?",
             "Tujuh tahap berurutan: Register Sample, Reception and Allocation, Preparation, "
             + "Result Entry, Validation, Approval, lalu Reporting and Invoicing. Setiap tahap "
             + "tercatat di sistem, jadi posisi sebuah contoh uji selalu bisa dilihat. Penjelasan "
             + "tiap tahap ada di halaman Tentang B-LIMS."},
            {"Apa bedanya Validation dan Approval?",
             "Validation adalah pemeriksaan teknis: hasil uji diperiksa terhadap spesifikasi dan "
             + "kewajaran datanya. Approval adalah persetujuan akhir oleh pemegang kewenangan yang "
             + "menyatakan hasil tersebut sah untuk diterbitkan. Keduanya tahap terpisah dan tercatat "
             + "sendiri-sendiri."},
            {"Di mana saya melihat hasil uji dan laporannya?",
             "Di module Laboratory Data pada tahap Reporting and Invoicing. Perkembangan contoh uji "
             + "yang sedang berjalan bisa dilihat di Dashboard, dan pergerakan angka antar waktu di "
             + "Trending Data."},
            {"Apakah hasil yang belum di-approve bisa dilihat?",
             "Hasil yang belum melewati Validation dan Approval masih berstatus belum sah dan memang "
             + "sengaja dibedakan di sistem. Yang dipakai sebagai acuan resmi adalah hasil yang sudah "
             + "melewati kedua tahap tersebut."},
        }));

        groups.add(faqGroup("Akses & data", "shield", new String[][]{
            {"Bagaimana cara login ke B-LIMS?",
             "Login memakai akun jaringan perusahaan melalui LDAP. B-LIMS tidak membuat kata sandi "
             + "sendiri untuk akun LDAP — yang dipakai adalah kredensial yang sama dengan sistem "
             + "perusahaan lainnya."},
            {"Dari mana B-LIMS mengambil data karyawan?",
             "Dari Oracle HR (PeopleSoft) dan sifatnya HANYA BACA — B-LIMS tidak pernah menulis "
             + "apa pun ke Oracle HR. Saat ini terbaca " + hrTxt + ". Data itu dipakai untuk "
             + "menentukan hak akses, rantai approval, dan siapa yang bisa menggantikan siapa "
             + "(dari kolom atasan/POS_REPORT_TO)."},
            {"Kenapa jumlah personel di Manpower jauh lebih sedikit daripada jumlah karyawan?",
             "Karena Manpower hanya menampilkan personel section LAB & ENVIRONMENT CONTROL "
             + "(department TECHNICAL), bukan seluruh perusahaan. Jadi keduanya bersumber dari "
             + "Oracle HR yang sama — yang satu adalah bagian dari yang lain."},
            {"Apakah semua orang bisa melihat semua module?",
             "Tidak. Ada pembedaan peran: administrator, manajer, dan reviewer punya kewenangan "
             + "berbeda, dan sebagian menu hanya muncul untuk administrator. Menu yang Anda lihat "
             + "menyesuaikan peran akun Anda."},
        }));

        groups.add(faqGroup("Mutu, alat & bahan", "verified", new String[][]{
            {"Apa yang dikelola di module QMS?",
             "Dokumen mutu beserta riwayat revisinya, audit internal dan eksternal, temuan audit, "
             + "tindakan perbaikan dan pencegahan (CAPA), kaji ulang, uji profisiensi dan uji banding, "
             + "kompetensi serta pelatihan personel, umpan balik pelanggan, dan evaluasi pemasok."},
            {"Di mana data alat laboratorium dan kalibrasinya?",
             "Di module Maintenance & Calibration: register alat, jadwal kalibrasi, preventive "
             + "maintenance, dan pencatatan kerusakan alat."},
            {"Di mana data bahan kimia dan reagen?",
             "Di module Inventory: master bahan, stok per batch beserta tanggal kedaluwarsanya, "
             + "dan transaksi pemakaian."},
            {"Bagaimana jadwal kerja dan shift personel laboratorium?",
             "Di module Manpower & Schedule — berisi data personel, pembagian crew/shift, dan "
             + "jadwal kegiatan."},
        }));

        groups.add(faqGroup("Bantuan", "support_agent", new String[][]{
            {"Saya tidak menemukan halaman yang saya cari.",
             "Gunakan kotak pencarian di Beranda Library. Kotak itu mencari ke seluruh halaman dan "
             + "fitur B-LIMS di semua module, dan memberi saran langsung sambil Anda mengetik."},
            {"Saya perlu menghubungi laboratorium.",
             "Daftar kontak resmi laboratorium ada di module Laboratory Data pada halaman "
             + "Contact Person. Sengaja tidak disalin ke sini supaya tidak ada dua daftar kontak "
             + "yang bisa berbeda isinya."},
            {"Ada data yang menurut saya keliru, harus lapor ke mana?",
             "Sampaikan ke tim Laboratorium melalui kontak pada halaman Contact Person. Untuk hal "
             + "yang menyangkut data karyawan, perbaikannya dilakukan di Oracle HR — B-LIMS hanya "
             + "membacanya, jadi perubahan di HR akan otomatis terbawa."},
        }));

        model.addAttribute("faqGroups", groups);
        return "blims/library-faq";
    }

    private static Map<String, Object> faqGroup(String title, String icon, String[][] qa) {
        List<Map<String, String>> items = new ArrayList<>();
        for (String[] r : qa) {
            Map<String, String> m = new LinkedHashMap<>();
            m.put("q", r[0]);
            m.put("a", r[1]);
            items.add(m);
        }
        Map<String, Object> g = new LinkedHashMap<>();
        g.put("title", title);
        g.put("icon", icon);
        g.put("items", items);
        return g;
    }

    /* ==================================================================
       Data & Statistik — semua angka dihitung saat halaman dibuka
       ================================================================== */
    @GetMapping({"/blims/library/stats"})
    public String stats(Model model, Authentication auth, Principal p) {
        shell(model, auth, p, "stats");

        List<BlimsSample> samples = allSamples();
        int totalSample = samples.size();

        /* sebaran status contoh uji — apa adanya dari kolom status */
        Map<String, Integer> byStatus = new LinkedHashMap<>();
        for (BlimsSample s : samples) {
            String st = nz(s.getStatus());
            if (st.isEmpty()) st = "(tanpa status)";
            byStatus.merge(st, 1, Integer::sum);
        }
        List<Map<String, Object>> statusRows = new ArrayList<>();
        byStatus.entrySet().stream()
                .sorted((a, b) -> b.getValue() - a.getValue())
                .forEach(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("label", e.getKey());
                    m.put("count", e.getValue());
                    m.put("pct", totalSample == 0 ? 0 : Math.round(e.getValue() * 1000.0 / totalSample) / 10.0);
                    statusRows.add(m);
                });
        model.addAttribute("statusRows", statusRows);
        model.addAttribute("totalSample", totalSample);

        int totalTest = 0;
        try { totalTest = this.svc.allTests().size(); } catch (Exception ignored) { }

        List<Map<String, Object>> groups = new ArrayList<>();

        List<Map<String, Object>> g1 = new ArrayList<>();
        g1.add(stat("science", "Contoh uji terdaftar", totalSample, "Seluruh sample di Laboratory Data", "#0e9384"));
        g1.add(stat("table_chart", "Baris hasil pengujian", totalTest, "Parameter yang diuji pada seluruh contoh", "#2563eb"));
        g1.add(stat("checklist", "Parameter uji tersedia", count("TEST"), "Jenis pengujian yang bisa diminta", "#7c3aed"));
        g1.add(stat("category", "Jenis bahan (substance)", count("SUBSTANCE"), "Bahan yang biasa diuji", "#0891b2"));
        groups.add(group("Pengujian", "science", g1));

        List<Map<String, Object>> g2 = new ArrayList<>();
        g2.add(stat("description", "Dokumen mutu", count("QMS_DOC"), "Dokumen terkendali di QMS", "#2563eb"));
        g2.add(stat("fact_check", "Audit tercatat", count("QMS_AUDIT") + count("QMS_EXTAUDIT"), "Audit internal + eksternal", "#0e9384"));
        g2.add(stat("build_circle", "Tindakan perbaikan (CAPA)", count("QMS_CAPA"), "Temuan yang ditindaklanjuti", "#d97706"));
        g2.add(stat("school", "Catatan pelatihan", count("QMS_TRAINING"), "Riwayat pelatihan personel", "#7c3aed"));
        groups.add(group("Sistem Mutu", "verified", g2));

        List<Map<String, Object>> g3 = new ArrayList<>();
        g3.add(stat("precision_manufacturing", "Alat terdaftar", count("MNT_ASSET"), "Register alat laboratorium", "#d97706"));
        g3.add(stat("straighten", "Catatan kalibrasi", count("MNT_CAL"), "Riwayat kalibrasi alat", "#0891b2"));
        g3.add(stat("event_repeat", "Preventive maintenance", count("MNT_PM"), "Jadwal perawatan alat", "#16a34a"));
        g3.add(stat("inventory_2", "Master bahan", count("INV_ITEM"), "Bahan & reagen di Inventory", "#2563eb"));
        groups.add(group("Alat & Bahan", "build", g3));

        Integer hrN = hrCount();
        List<Map<String, Object>> g4 = new ArrayList<>();
        g4.add(stat("groups", "Personel laboratorium", count("MPS_PERSON"),
                "Section " + BlimsHrService.SECTION_LAB_NAMA, "#7c3aed"));
        g4.add(stat("badge", "Karyawan aktif di Oracle HR", hrN,
                hrN == null ? "Oracle HR sedang tidak tersambung" : "Sumber data identitas & approval", "#0a3d62"));
        g4.add(stat("calendar_month", "Jadwal kegiatan", count("MPS_SCHED"), "Entri jadwal di Manpower & Schedule", "#0e9384"));
        g4.add(stat("folder_open", "Dokumen lingkungan", count("ENV_DOC"), "Environment Control", "#16a34a"));
        groups.add(group("Personel & Lainnya", "groups", g4));

        model.addAttribute("statGroups", groups);
        model.addAttribute("hrConnected", hrN != null);
        return "blims/library-stats";
    }

    private static Map<String, Object> group(String title, String icon, List<Map<String, Object>> items) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("title", title);
        m.put("icon", icon);
        m.put("items", items);
        return m;
    }

    /* ==================================================================
       Panduan & Dokumen (dulu "Soft File")
       ================================================================== */
    @GetMapping({"/blims/library/files"})
    public String files(@RequestParam(required = false) String q,
                        Model model, Authentication auth, Principal p) {
        shell(model, auth, p, "files");
        List<Map<String, Object>> out = new ArrayList<>();
        for (BlimsMasterItem f : allFiles()) {
            if (!matches(f, q)) continue;
            out.add(fileMap(f));
        }
        model.addAttribute("files", out);
        model.addAttribute("q", nz(q));
        return "blims/library-files";
    }

    @PostMapping({"/blims/library/files/save"})
    public String fileSave(@RequestParam String title,
                           @RequestParam(required = false) String description,
                           @RequestParam("file") MultipartFile file,
                           Authentication auth, Principal p, RedirectAttributes ra) {
        if (!isAdmin(auth)) return "redirect:/blims/library/files";
        if (title == null || title.trim().isEmpty()) {
            ra.addFlashAttribute("err", "Judul dokumen wajib diisi.");
            return "redirect:/blims/library/files";
        }
        if (file == null || file.isEmpty()) {
            ra.addFlashAttribute("err", "Berkas wajib dipilih.");
            return "redirect:/blims/library/files";
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            ra.addFlashAttribute("err", "Ukuran berkas melebihi 60 MB.");
            return "redirect:/blims/library/files";
        }
        String orig = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = orig.contains(".") ? orig.substring(orig.lastIndexOf('.') + 1) : "";
        try {
            String stored = store(file, "files");
            this.svc.save(BlimsMasterItem.builder()
                    .module(M_FILE).name(title.trim()).description(nz(description))
                    .c1(stored).c2(orig).c3(ext.toLowerCase(Locale.ROOT))
                    .c4(p != null ? p.getName() : "system")
                    .num1((double) file.getSize())
                    .status("Active").build());
        } catch (IOException e) {
            ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage());
            return "redirect:/blims/library/files";
        }
        ra.addFlashAttribute("msg", "Dokumen '" + title.trim() + "' diunggah.");
        return "redirect:/blims/library/files";
    }

    @PostMapping({"/blims/library/files/{id}/delete"})
    public String fileDelete(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        if (!isAdmin(auth)) return "redirect:/blims/library/files";
        BlimsMasterItem f = this.svc.master(id);
        if (f == null || !M_FILE.equals(f.getModule())) return "redirect:/blims/library/files";
        if (f.getC1() != null && !f.getC1().isEmpty()) {
            try { Files.deleteIfExists(Paths.get(DIR + "files/" + f.getC1())); } catch (IOException ignored) { }
        }
        String title = f.getName();
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Dokumen '" + title + "' dihapus.");
        return "redirect:/blims/library/files";
    }

    /** unduh dokumen — BUTUH LOGIN (bukan publik seperti Media Center), lewat
        Spring Security default (/blims/** perlu autentikasi) tanpa perlu permitAll. */
    @GetMapping({"/blims/library/file/{id}"})
    public ResponseEntity<?> downloadFile(@PathVariable Long id) {
        BlimsMasterItem f = this.svc.master(id);
        if (f == null || !M_FILE.equals(f.getModule()) || f.getC1() == null || f.getC1().isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        Path base = Paths.get(DIR + "files/").normalize();
        Path p = base.resolve(f.getC1()).normalize();
        if (!p.startsWith(base) || !Files.exists(p)) return ResponseEntity.notFound().build();
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nz(f.getC2()) + "\"")
                .body(new FileSystemResource(p.toFile()));
    }

    /* ==================================================================
       util penyimpanan berkas
       ================================================================== */
    private String store(MultipartFile file, String sub) throws IOException {
        File dir = new File(DIR + sub + "/");
        if (!dir.exists() && !dir.mkdirs()) throw new IOException("tidak bisa membuat folder " + dir);
        String orig = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
        String name = System.currentTimeMillis() + "-" + Math.abs(orig.hashCode()) + ext;
        Path target = Paths.get(dir.getAbsolutePath(), name);
        Files.copy(file.getInputStream(), target);
        return name;
    }
}
