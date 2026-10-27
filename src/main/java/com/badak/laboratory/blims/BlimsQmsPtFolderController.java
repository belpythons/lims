package com.badak.laboratory.blims;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.Principal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Uji Profisiensi &amp; Uji Banding dalam bentuk <b>folder</b> (23 Sep 2026).
 *
 * <p>Menggantikan tabel datar {@code QMS_PT} yang lama. Permintaan client:
 * folder per tahun di atas, isinya langsung di bawah, dengan checklist dokumen
 * yang baku - bukan satu baris tabel per keikutsertaan.
 *
 * <p><b>Tanpa tabel baru</b> - tetap {@code blims_master_item}:
 * <pre>
 *   QMS_PTFOLDER  c1=jenis (UP|UB), c2=tahun, c3=kategori,
 *                 name=nama folder (DAPAT DIGANTI), parentId=folder induk
 *                 (null untuk folder kategori), orderNo=urutan
 *   QMS_PTDOC     parentId=folder, code=slot, name=nama berkas asli,
 *                 c1=nama tersimpan, c2=label slot, c3=oleh, c4=waktu, c6=Y aktif
 *   QMS_PTPESERTA parentId=folder, name=nama berkas ASLI, c1=nama tersimpan,
 *                 c5=nama peserta, c3=oleh, c4=waktu
 *                 (name memuat nama berkas, bukan nama peserta: rute unduhan
 *                  bersama menentukan content-type dan nama simpanan dari kolom
 *                  itu - kalau diisi nama orang, PDF-nya terunduh tanpa ekstensi)
 * </pre>
 * {@code c9} sengaja tidak dipakai: kolom itu penanda seeder UJI-MASIF.
 *
 * <p>{@code QMS_PTDOC} dan {@code QMS_PTPESERTA} WAJIB ada di daftar putih
 * {@code BlimsQmsDocController.file()} - kalau terlewat, seluruh Preview dan
 * Download membalas 404 tanpa pesan apa pun (persis bug QMS_KRDFILE yang
 * ditemukan 22 Sep 2026).
 */
@Controller
public class BlimsQmsPtFolderController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    static final String UP = "UP";
    static final String UB = "UB";

    /**
     * Checklist dokumen Uji Profisiensi. {slot, label}
     *
     * <p>Dipakai seluruh kategori Uji Profisiensi (WET LAB, GAS LAB,
     * ENVIRONMENT CONTROL).
     */
    static final String[][] SLOTS_UP = {
        {"kickoff",      "Materi Kick Off Meeting"},
        {"prosedur",     "Prosedur"},
        {"sds",          "SDS (Safety Data Sheet)"},
        {"calculation",  "Calculation"},
        {"report",       "Report Uji Profisiensi"},
        {"sertifikat",   "Sertifikat"},
        {"dokumentasi",  "Dokumentasi Kegiatan"},
        {"investigasi",  "Investigation Report"},
    };

    /**
     * Checklist kategori ILM - 9 dokumen.
     *
     * <p>revisi10-24sep: slot "peserta" (Hasil Peserta) DIHAPUS dari daftar ini.
     * Hasil peserta ILM datang dari banyak perusahaan sekaligus, jadi satu slot
     * berkas tunggal tidak memadai; pengunggahannya lewat bagian "Hasil Peserta"
     * di bawah halaman (modul QMS_PTPESERTA) yang memang menampung banyak entri.
     *
     * <p>Berkas QMS_PTDOC lama bercode "peserta" TIDAK dihapus - ia hanya berhenti
     * dirender karena checklist dibangun dengan menelusuri daftar ini. Recordnya
     * tetap utuh di basis data dan berkasnya tetap ada di disk.
     *
     * <p>ATCT sengaja TIDAK ikut diubah (diminta terpisah), jadi daftarnya kini
     * benar-benar berbeda - bukan lagi "sama kecuali judul laporan".
     */
    static final String[][] SLOTS_ILM = {
        {"rundown",      "Rundown"},
        {"mom",          "MoM"},
        {"sampling",     "Materi Sampling"},
        {"homogenity",   "Homogenity Test Report"},
        {"stability",    "Stability Test Report"},
        {"materihasil",  "Materi Hasil Uji Banding"},
        {"calculation",  "Calculation"},
        {"report",       "Report ILM"},
        {"dokumentasi",  "Dokumentasi Kegiatan"},
    };

    /**
     * Checklist kategori ATCT - 9 dokumen.
     *
     * <p>Slot "peserta" dihapus dengan alasan dan perlakuan yang sama dengan
     * {@link #SLOTS_ILM}: hasil peserta diunggah lewat bagian "Hasil Peserta"
     * di bawah halaman, dan berkas QMS_PTDOC lama bercode "peserta" tidak
     * dihapus - hanya berhenti dirender.
     *
     * <p>ANTAR ANALIS sengaja TIDAK ikut diubah, tetap 7 dokumen.
     */
    static final String[][] SLOTS_ATCT = {
        {"rundown",      "Rundown"},
        {"mom",          "MoM"},
        {"sampling",     "Materi Sampling"},
        {"homogenity",   "Homogenity Test Report"},
        {"stability",    "Stability Test Report"},
        {"materihasil",  "Materi Hasil Uji Banding"},
        {"calculation",  "Calculation"},
        {"report",       "Report ATCT"},
        {"dokumentasi",  "Dokumentasi Kegiatan"},
    };

    /**
     * Checklist kategori ANTAR ANALIS - 6 dokumen, daftarnya memang berbeda dan
     * lebih pendek dari ILM maupun ATCT.
     *
     * <p>Slot "peserta" dihapus dengan alasan dan perlakuan yang sama dengan
     * {@link #SLOTS_ILM} dan {@link #SLOTS_ATCT}: hasil peserta diunggah lewat
     * bagian "Hasil Peserta" di bawah halaman, dan berkas QMS_PTDOC lama bercode
     * "peserta" tidak dihapus - hanya berhenti dirender.
     *
     * <p>Dengan ini seluruh kategori Uji Banding sudah seragam: tidak ada lagi
     * slot berkas tunggal untuk hasil peserta.
     */
    static final String[][] SLOTS_ANTAR = {
        {"memo",         "Memo Uji Banding Antar Analis"},
        {"prosedur",     "Prosedur Analisa"},
        {"calculation",  "Calculation"},
        {"report",       "Report UB Antar Analis"},
        {"dokumentasi",  "Dokumentasi Kegiatan"},
        {"investigasi",  "Investigation Report"},
    };

    /**
     * Kategori efektif sebuah folder Uji Banding, huruf besar; "" untuk Uji
     * Profisiensi atau bila tidak diketahui. Subfolder (mis. "ILM 138 PKT")
     * tidak selalu mengisi c3, jadi nilainya diambil dari induknya.
     */
    String kategoriFolder(BlimsMasterItem f) {
        if (f == null || !UB.equalsIgnoreCase(nz(f.getC1()))) {
            return "";
        }
        String kategori = nz(f.getC3()).trim();
        if (kategori.isEmpty() && f.getParentId() != null) {
            BlimsMasterItem induk = this.svc.master(f.getParentId());
            if (induk != null) {
                kategori = nz(induk.getC3()).trim();
            }
        }
        return kategori.toUpperCase(Locale.ROOT);
    }

    /**
     * Checklist yang berlaku untuk sebuah folder.
     *
     * <p>Uji Profisiensi memakai satu daftar untuk semua kategorinya, sedangkan
     * Uji Banding berbeda per kategori - lihat masing-masing SLOTS_*.
     */
    String[][] slotsUntuk(BlimsMasterItem f) {
        String k = kategoriFolder(f);
        if (k.isEmpty()) {
            return SLOTS_UP;
        }
        if (k.startsWith("ILM")) {
            return SLOTS_ILM;
        }
        if (k.startsWith("ATCT")) {
            return SLOTS_ATCT;
        }
        if (k.startsWith("ANTAR")) {
            return SLOTS_ANTAR;
        }
        return SLOTS_UP;
    }

    /**
     * Susunan folder bawaan saat sebuah tahun dibuat.
     * {jenis, kategori, subfolder dipisah "|" - kosong berarti tanpa subfolder}
     */
    private static final String[][] STRUKTUR = {
        {UP, "WET LAB",            "Water Pollutant|Water Supply|Air Emission"},
        {UP, "GAS LAB",            "Natural Gas|LPG|Oil"},
        {UP, "ENVIRONMENT CONTROL", "Flue Gas"},
        {UB, "ILM",                "ILM 138 PKT|ILM 119 PHSS|ILM 120 PERTAGAS|ILM 121 PHKT Lawe-Lawe"},
        {UB, "ATCT",               ""},
        {UB, "ANTAR ANALIS",       ""},
    };

    private final BlimsService svc;

    public BlimsQmsPtFolderController(BlimsService svc) {
        this.svc = svc;
    }

    private boolean canWrite(Authentication auth) {
        if (auth == null) {
            return false;
        }
        return auth.getAuthorities().stream().anyMatch(a ->
                a.getAuthority().equals("ROLE_ADMIN")
                        || a.getAuthority().equals("ROLE_MANAGER")
                        || a.getAuthority().equals("ROLE_REVIEWER"));
    }

    private void shell(Model model, Authentication auth) {
        model.addAttribute("menu", BlimsQmsController.menu());
        model.addAttribute("activeCat", "governance");
        model.addAttribute("canWrite", canWrite(auth));
    }

    private List<BlimsMasterItem> folders() {
        return new ArrayList<BlimsMasterItem>(this.svc.masters("QMS_PTFOLDER"));
    }

    /* ==================================================== daftar per jenis */

    @GetMapping({"/qms/p/uji-profisiensi"})
    public String uji(@RequestParam(required = false) String year,
                      @RequestParam(required = false) String q,
                      @RequestParam(required = false) String kategori,
                      @RequestParam(required = false) String sub,
                      Model model, Authentication auth) {
        return daftar(UP, "Uji Profisiensi (Proficiency Testing)", "uji-profisiensi",
                year, q, kategori, sub, model, auth);
    }

    @GetMapping({"/qms/p/uji-banding"})
    public String banding(@RequestParam(required = false) String year,
                          @RequestParam(required = false) String q,
                          @RequestParam(required = false) String kategori,
                          @RequestParam(required = false) String sub,
                          Model model, Authentication auth) {
        /* revisi8-23sep: judul dipakai bersama oleh <title>, breadcrumb, dan <h3>,
           dan diteruskan HANYA dari sini - jadi Uji Profisiensi di atas tidak ikut. */
        return daftar(UB, "Uji Banding", "uji-banding",
                year, q, kategori, sub, model, auth);
    }

    private String daftar(String jenis, String judul, String slug, String year, String q,
                          String kat, String subPilih, Model model, Authentication auth) {
        shell(model, auth);
        String cari = nz(q).toLowerCase(Locale.ROOT);

        LinkedHashSet<String> tahunSet = new LinkedHashSet<String>();
        for (BlimsMasterItem f : folders()) {
            if (jenis.equalsIgnoreCase(nz(f.getC1())) && f.getParentId() == null
                    && (nz(kat).trim().isEmpty()
                        || nz(kat).trim().equalsIgnoreCase(nz(f.getC3()).trim()))) {
                tahunSet.add(nz(f.getC2()));
            }
        }
        List<String> tahunList = new ArrayList<String>(tahunSet);
        tahunList.sort(Comparator.reverseOrder());
        /*
         * Dua tampilan pada satu alamat, mengikuti Kaji Ulang Manajemen:
         * tanpa parameter tahun ditampilkan kartu per tahun, dan begitu sebuah
         * tahun dibuka barulah kategori beserta subfoldernya muncul. Pencarian
         * ikut membuka tampilan kategori supaya hasilnya lintas tahun terlihat.
         */
        String pilihKat = nz(kat).trim();
        /*
         * Tiga tingkat pada satu alamat, mengikuti Metode Uji lalu Kaji Ulang
         * Dokumen: kategori dulu (ILM / ATCT / ANTAR ANALIS), baru tahunnya,
         * baru isi foldernya. Pencarian melompat langsung ke daftar folder
         * supaya hasilnya lintas kategori dan lintas tahun tetap terlihat.
         */
        /* revisi-ujibanding-24sep: tingkat "daftar item lintas tahun" itu hanya
           milik Uji Profisiensi. Uji Banding kini kategori -> TAHUN -> daftar
           item -> checklist, jadi tingkat subfolder dilewati seluruhnya.

           Parameter sub sengaja DIABAIKAN untuk Uji Banding, bukan sekadar
           tidak ditautkan lagi: tanpa itu, tautan/bookmark lama berbentuk
           ?kategori=ILM&sub=... akan menghidupkan kembali alur yang baru saja
           dihapus dan halaman terlihat tidak konsisten. */
        boolean pakaiSub = !UB.equals(jenis);
        String pilihSub = pakaiSub ? nz(subPilih).trim() : "";

        /*
         * Nama subfolder yang pernah dipakai kategori ini, lintas tahun. Dipakai
         * untuk memutuskan apakah tingkat subfolder perlu ditampilkan: kategori
         * seperti ATCT yang tidak punya subfolder langsung meloncat ke tahun.
         */
        LinkedHashSet<String> subNama = new LinkedHashSet<String>();
        if (!pilihKat.isEmpty()) {
            for (BlimsMasterItem f : folders()) {
                if (!jenis.equalsIgnoreCase(nz(f.getC1())) || f.getParentId() != null
                        || !pilihKat.equalsIgnoreCase(nz(f.getC3()).trim())) {
                    continue;
                }
                for (BlimsMasterItem sf : anak(f.getId())) {
                    subNama.add(namaPaket(sf));
                }
            }
        }
        /* 27-10: item baku dari STRUKTUR selalu tampil, walau belum punya folder
           tahun satu pun. Sebelumnya kartu item hanya lahir dari folder yang sudah
           ada, sehingga Water Supply (WET LAB) tidak pernah muncul dan tidak ada
           jalan untuk mengunggah ke sana. Urutan mengikuti STRUKTUR, lalu nama
           tambahan lain. Hanya bila kategori itu memang memakai subfolder, supaya
           kategori tanpa item tetap langsung ke daftar tahun. */
        if (pakaiSub && !subNama.isEmpty()) {
            LinkedHashSet<String> baku = new LinkedHashSet<String>(
                    Arrays.asList(strukturSub(jenis, pilihKat)));
            for (String nm : subNama) {
                boolean sudah = false;
                for (String b : baku) {
                    sudah = sudah || b.equalsIgnoreCase(nm);
                }
                if (!sudah) {
                    baku.add(nm);
                }
            }
            subNama = baku;
        }
        boolean adaSub = !subNama.isEmpty();

        boolean modeKategori = pilihKat.isEmpty() && cari.isEmpty();
        boolean modeSub = !modeKategori && pakaiSub && adaSub && pilihSub.isEmpty() && cari.isEmpty();
        boolean modeTahun = !modeKategori && !modeSub && nz(year).isEmpty() && cari.isEmpty();
        String pilih = nz(year);
        if (pilih.isEmpty() && !modeTahun && !tahunList.isEmpty()) {
            pilih = tahunList.get(0);
        }

        if (modeKategori) {
            LinkedHashMap<String, int[]> rekap = new LinkedHashMap<String, int[]>();
            LinkedHashMap<String, LinkedHashSet<String>> tahunKat =
                    new LinkedHashMap<String, LinkedHashSet<String>>();
            for (BlimsMasterItem f : folders()) {
                if (!jenis.equalsIgnoreCase(nz(f.getC1())) || f.getParentId() != null) {
                    continue;
                }
                String k = nz(f.getC3()).trim();
                if (k.isEmpty()) {
                    continue;
                }
                int[] r = rekap.get(k);
                if (r == null) {
                    r = new int[]{0, 0};
                    rekap.put(k, r);
                    tahunKat.put(k, new LinkedHashSet<String>());
                }
                tahunKat.get(k).add(nz(f.getC2()));
                List<BlimsMasterItem> sub = anak(f.getId());
                if (sub.isEmpty()) {
                    r[0] += lengkap(f);
                    r[1] += slotsUntuk(f).length;
                } else {
                    for (BlimsMasterItem sf : sub) {
                        r[0] += lengkap(sf);
                        r[1] += slotsUntuk(sf).length;
                    }
                }
            }
            List<Map<String, Object>> katCards = new ArrayList<Map<String, Object>>();
            for (Map.Entry<String, int[]> e : rekap.entrySet()) {
                Map<String, Object> c = new LinkedHashMap<String, Object>();
                c.put("nama", e.getKey());
                c.put("have", Integer.valueOf(e.getValue()[0]));
                c.put("total", Integer.valueOf(e.getValue()[1]));
                c.put("tahun", Integer.valueOf(tahunKat.get(e.getKey()).size()));
                c.put("ikon", ikonKategori(e.getKey()));
                c.put("ket", ketKategori(e.getKey()));
                katCards.add(c);
            }
            model.addAttribute("katCards", katCards);
        }

        if (modeSub) {
            List<Map<String, Object>> subCards = new ArrayList<Map<String, Object>>();
            for (String nm : subNama) {
                int terisi = 0;
                int total = 0;
                int jmlTahun = 0;
                for (BlimsMasterItem f : folders()) {
                    if (!jenis.equalsIgnoreCase(nz(f.getC1())) || f.getParentId() != null
                            || !pilihKat.equalsIgnoreCase(nz(f.getC3()).trim())) {
                        continue;
                    }
                    for (BlimsMasterItem sf : anak(f.getId())) {
                        if (!nm.equalsIgnoreCase(namaPaket(sf))) {
                            continue;
                        }
                        terisi += lengkap(sf);
                        total += slotsUntuk(sf).length;
                        jmlTahun++;
                    }
                }
                Map<String, Object> c = new LinkedHashMap<String, Object>();
                c.put("nama", nm);
                c.put("have", Integer.valueOf(terisi));
                c.put("total", Integer.valueOf(total));
                c.put("tahun", Integer.valueOf(jmlTahun));
                subCards.add(c);
            }
            model.addAttribute("subCards", subCards);
        }

        if (modeTahun) {
            List<Map<String, Object>> cards = new ArrayList<Map<String, Object>>();
            for (String th : tahunList) {
                int terisi = 0;
                int total = 0;
                int jmlFolder = 0;
                /* Bila subfolder sudah dipilih, kartu tahun langsung membuka
                   checklist subfolder itu, bukan daftar folder lagi. */
                Long tujuan = null;
                /* Apakah tahun ini punya item di dalamnya (mis. ILM 138 PKT dkk).
                   Menentukan ke mana kartu tahun menuju pada Uji Banding. */
                boolean adaAnak = false;
                for (BlimsMasterItem f : folders()) {
                    if (!jenis.equalsIgnoreCase(nz(f.getC1())) || f.getParentId() != null
                            || !th.equals(nz(f.getC2()))
                            || !pilihKat.equalsIgnoreCase(nz(f.getC3()).trim())) {
                        continue;
                    }
                    List<BlimsMasterItem> sub = anak(f.getId());
                    /* folder tanpa subfolder menyimpan checklistnya sendiri */
                    if (sub.isEmpty()) {
                        /* revisi-tahunperitem-25sep: kecuali bila sebuah ITEM sedang
                           dibuka. Folder tahun yang kosong jelas tidak memuat item
                           itu, jadi menghitungnya sebagai daun akan memunculkan
                           kembali tahun yang seharusnya sudah hilang dari daftar -
                           tepatnya setelah item terakhirnya dihapus. */
                        if (!pilihSub.isEmpty()) {
                            continue;
                        }
                        terisi += lengkap(f);
                        total += slotsUntuk(f).length;
                        jmlFolder++;
                        tujuan = f.getId();
                    } else {
                        adaAnak = true;
                        for (BlimsMasterItem sf : sub) {
                            if (!pilihSub.isEmpty()
                                    && !pilihSub.equalsIgnoreCase(namaPaket(sf))) {
                                continue;
                            }
                            terisi += lengkap(sf);
                            total += slotsUntuk(sf).length;
                            jmlFolder++;
                            if (!pilihSub.isEmpty()) {
                                tujuan = sf.getId();
                            }
                        }
                    }
                }
                /* revisi-tahunperitem-25sep: tahun adalah milik ITEM, bukan milik
                   kategori. Daftar tahun di atas (tahunList) dikumpulkan dari
                   folder AKAR, jadi tanpa penjagaan ini Water Pollutant dan Water
                   Supply selalu memperlihatkan daftar tahun yang sama persis -
                   termasuk tahun yang sama sekali tidak punya folder untuk item
                   yang sedang dibuka.

                   Akibatnya menghapus satu folder tidak pernah mengubah daftar
                   tahun, tetapi justru melenyapkan ITEM-nya dari daftar ketika
                   folder itu yang terakhir. Itu yang terjadi pada Water Pollutant
                   24 Sep 2026.

                   Hanya berlaku saat sebuah item sedang dibuka: tanpa pilihSub,
                   daftar tahun memang milik kategori dan tidak boleh menyempit. */
                if (!pilihSub.isEmpty() && jmlFolder == 0) {
                    continue;
                }
                Map<String, Object> c = new LinkedHashMap<String, Object>();
                c.put("year", th);
                c.put("have", Integer.valueOf(terisi));
                c.put("total", Integer.valueOf(total));
                c.put("folders", Integer.valueOf(jmlFolder));
                c.put("complete", Integer.valueOf(total == 0 ? 0 : terisi * 100 / total));
                c.put("folderId", tujuan);
                /* Uji Banding dengan item di dalamnya berhenti di DAFTAR ITEM
                   tahun ini. Kategori tanpa item (ATCT, ANTAR ANALIS) tetap
                   langsung ke checklist lewat folderId seperti semula. */
                c.put("keDaftarItem", Boolean.valueOf(!pakaiSub && adaAnak));
                cards.add(c);
            }
            int lengkapTahun = 0;
            for (Map<String, Object> c : cards) {
                if (((Integer) c.get("complete")).intValue() == 100) {
                    lengkapTahun++;
                }
            }
            model.addAttribute("cards", cards);
            model.addAttribute("doneCount", Integer.valueOf(lengkapTahun));
        }
        model.addAttribute("modeKategori", Boolean.valueOf(modeKategori));
        model.addAttribute("modeSub", Boolean.valueOf(modeSub));
        /* dipakai template untuk memilih label tombol kembali: "Semua folder"
           (Uji Profisiensi) atau "Semua tahun" (Uji Banding). */
        model.addAttribute("pakaiSub", Boolean.valueOf(pakaiSub));
        model.addAttribute("fSub", pilihSub);
        model.addAttribute("modeTahun", Boolean.valueOf(modeTahun));
        model.addAttribute("fKat", pilihKat);

        /* revisi-tahunperitem-25sep: judulnya kini tetap "Tambah tahun" untuk
           kedua jenis dan seluruh tingkat, jadi ia ditulis langsung di template -
           tidak ada lagi yang perlu dipilih di sini.

           Yang tersisa cuma KONTEKS: tingkat mana yang sedang dibuka. Disiapkan
           di sini, bukan lewat ternary di template, karena ternary bertingkat di
           template sudah pernah menggagalkan render seluruh halaman. */
        model.addAttribute("tahunKonteks", pilihSub.isEmpty()
                ? pilihKat : (pilihSub + " · " + pilihKat));

        /* kartu kategori pada tahun terpilih, beserta kelengkapan checklist-nya */
        List<Map<String, Object>> kategori = new ArrayList<Map<String, Object>>();
        for (BlimsMasterItem f : folders()) {
            if (!jenis.equalsIgnoreCase(nz(f.getC1())) || f.getParentId() != null) {
                continue;
            }
            if (!pilih.isEmpty() && !pilih.equals(nz(f.getC2()))) {
                continue;
            }
            if (!pilihKat.isEmpty() && !pilihKat.equalsIgnoreCase(nz(f.getC3()).trim())) {
                continue;
            }
            List<BlimsMasterItem> sub = anak(f.getId());
            if (!cari.isEmpty()) {
                boolean cocok = nz(f.getName()).toLowerCase(Locale.ROOT).contains(cari)
                        || nz(f.getC3()).toLowerCase(Locale.ROOT).contains(cari);
                for (BlimsMasterItem sf : sub) {
                    cocok = cocok || nz(sf.getName()).toLowerCase(Locale.ROOT).contains(cari);
                }
                if (!cocok) {
                    continue;
                }
            }
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", f.getId());
            m.put("nama", nz(f.getName()));
            m.put("kategori", nz(f.getC3()));
            m.put("tahun", nz(f.getC2()));
            m.put("subCount", Integer.valueOf(sub.size()));
            List<Map<String, Object>> subRows = new ArrayList<Map<String, Object>>();
            for (BlimsMasterItem sf : sub) {
                Map<String, Object> sm = new LinkedHashMap<String, Object>();
                sm.put("id", sf.getId());
                sm.put("nama", nz(sf.getName()));
                sm.put("lengkap", Integer.valueOf(lengkap(sf)));
                sm.put("slotCount", Integer.valueOf(slotsUntuk(sf).length));
                sm.put("peserta", Integer.valueOf(this.svc.children("QMS_PTPESERTA", sf.getId()).size()));
                subRows.add(sm);
            }
            m.put("sub", subRows);
            /* folder tanpa subfolder menyimpan dokumennya sendiri */
            m.put("lengkap", Integer.valueOf(sub.isEmpty() ? lengkap(f) : -1));
            m.put("slotCount", Integer.valueOf(slotsUntuk(f).length));
            m.put("peserta", Integer.valueOf(sub.isEmpty()
                    ? this.svc.children("QMS_PTPESERTA", f.getId()).size() : 0));
            kategori.add(m);
        }

        model.addAttribute("jenis", jenis);
        model.addAttribute("judul", judul);
        model.addAttribute("slug", slug);
        model.addAttribute("years", tahunList);
        model.addAttribute("fYear", pilih);
        model.addAttribute("fQ", nz(q));
        model.addAttribute("kategori", kategori);
        return "blims/qms-pt-folder";
    }

    /**
     * Berapa slot checklist folder ini yang sudah terisi.
     *
     * <p>Hanya slot yang memang tercantum pada checklist folder tersebut yang
     * dihitung. Tanpa penyaringan ini, berkas peninggalan checklist lama bisa
     * membuat angka kelengkapan melebihi jumlah slot yang ditampilkan.
     */
    private int lengkap(BlimsMasterItem f) {
        LinkedHashSet<String> dikenal = new LinkedHashSet<String>();
        for (String[] s : slotsUntuk(f)) {
            dikenal.add(s[0].toLowerCase(Locale.ROOT));
        }
        LinkedHashSet<String> ada = new LinkedHashSet<String>();
        for (BlimsMasterItem d : this.svc.children("QMS_PTDOC", f.getId())) {
            if ("Y".equalsIgnoreCase(nz(d.getC6()))
                    && dikenal.contains(nz(d.getCode()).toLowerCase(Locale.ROOT))) {
                ada.add(nz(d.getCode()).toLowerCase(Locale.ROOT));
            }
        }
        return ada.size();
    }

    private List<BlimsMasterItem> anak(Long parentId) {
        return new ArrayList<BlimsMasterItem>(this.svc.children("QMS_PTFOLDER", parentId));
    }

    /* ======================================================== isi satu folder */

    @GetMapping({"/qms/pt/f/{id}"})
    public String folder(@PathVariable Long id, Model model, Authentication auth) {
        BlimsMasterItem f = this.svc.master(id);
        if (f == null || !"QMS_PTFOLDER".equals(f.getModule())) {
            return "redirect:/qms/p/uji-profisiensi";
        }
        shell(model, auth);

        BlimsMasterItem induk = f.getParentId() == null ? null : this.svc.master(f.getParentId());
        String jenis = nz(f.getC1());

        List<Map<String, Object>> checklist = new ArrayList<Map<String, Object>>();
        int have = 0;
        String[][] slots = slotsUntuk(f);
        for (String[] s : slots) {
            BlimsMasterItem cur = berkasAktif(id, s[0]);
            if (cur != null) {
                have++;
            }
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("slot", s[0]);
            m.put("label", s[1]);
            m.put("present", Boolean.valueOf(cur != null));
            m.put("fileId", cur == null ? null : cur.getId());
            m.put("fileName", cur == null ? "" : nz(cur.getName()));
            m.put("by", cur == null ? "" : nz(cur.getC3()));
            m.put("at", cur == null ? "" : nz(cur.getC4()));
            checklist.add(m);
        }

        List<Map<String, Object>> peserta = new ArrayList<Map<String, Object>>();
        for (BlimsMasterItem p : this.svc.children("QMS_PTPESERTA", id)) {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", p.getId());
            m.put("nama", nz(p.getC5()));
            m.put("namaDok", nz(p.getC2()).isEmpty() ? nz(p.getName()) : nz(p.getC2()));
            m.put("fileName", nz(p.getName()));
            m.put("by", nz(p.getC3()));
            m.put("at", nz(p.getC4()));
            peserta.add(m);
        }

        model.addAttribute("d", f);
        model.addAttribute("induk", induk);
        model.addAttribute("sub", anak(id));
        model.addAttribute("checklist", checklist);
        model.addAttribute("have", Integer.valueOf(have));
        model.addAttribute("slotCount", Integer.valueOf(slots.length));
        model.addAttribute("pct", Integer.valueOf(slots.length == 0 ? 0 : have * 100 / slots.length));
        model.addAttribute("peserta", peserta);
        model.addAttribute("jenis", jenis);
        /* revisi11/13/15-24sep: teks contoh modal Tambah Hasil Peserta dipilih di
           sini, bukan lewat ternary bertingkat di template, supaya menambah
           kategori berikutnya cukup satu baris di helper masing-masing. */
        String katFolder = kategoriFolder(f);
        model.addAttribute("hintNamaDok", hintNamaDokumen(katFolder));
        model.addAttribute("hintNamaPeserta", hintNamaPeserta(katFolder));
        model.addAttribute("backSlug", UB.equalsIgnoreCase(jenis) ? "uji-banding" : "uji-profisiensi");
        return "blims/qms-pt-folderdetail";
    }

    /** Daftar subfolder baku sebuah kategori menurut {@link #STRUKTUR}. */
    private static String[] strukturSub(String jenis, String kategori) {
        for (String[] st : STRUKTUR) {
            if (st[0].equals(jenis) && st[1].equalsIgnoreCase(nz(kategori).trim())) {
                return st[2].isEmpty() ? new String[0] : st[2].split("\\|");
            }
        }
        return new String[0];
    }

    /**
     * Nama paket yang dipakai HALAMAN DAFTAR untuk sebuah subfolder tahun.
     *
     * <p>revisi19-24sep: dulu halaman daftar paket memakai nama folder apa adanya,
     * sehingga mengganti nama satu folder tahun langsung memunculkan kartu paket
     * baru di halaman depan - efeknya bocor ke halaman lain. Untuk Uji Profisiensi
     * nama paket kini diambil dari STRUKTUR menurut NOMOR URUT folder, yang tidak
     * ikut berubah saat folder diganti nama. Nomor urut terbukti konsisten untuk
     * seluruh kategori dan tahun.
     *
     * <p>Uji Banding tetap memakai nama folder apa adanya: subfolder ILM memang
     * dirancang boleh diganti nama dan ditambah sendiri oleh pengguna.
     *
     * <p>Kategori yang tidak punya subfolder baku (mis. ENVIRONMENT CONTROL pada
     * data saat ini) jatuh ke nama folder, jadi perilakunya tidak berubah.
     */
    private static String namaPaket(BlimsMasterItem sf) {
        String raw = nz(sf.getName()).trim();
        if (UB.equalsIgnoreCase(nz(sf.getC1()))) {
            return raw;
        }
        String[] def = strukturSub(nz(sf.getC1()), nz(sf.getC3()));
        Integer urut = sf.getOrderNo();
        if (def.length > 0 && urut != null && urut.intValue() >= 1 && urut.intValue() <= def.length) {
            return def[urut.intValue() - 1];
        }
        return raw;
    }

    private BlimsMasterItem berkasAktif(Long folderId, String slot) {
        for (BlimsMasterItem d : this.svc.children("QMS_PTDOC", folderId)) {
            if (slot.equalsIgnoreCase(nz(d.getCode())) && "Y".equalsIgnoreCase(nz(d.getC6()))) {
                return d;
            }
        }
        return null;
    }

    /* ============================================================ aksi tulis */

    /**
     * Membuat struktur folder sebuah tahun, sesempit tingkat yang sedang dibuka.
     *
     * <p>revisi-tahunperitem-25sep: dulu selalu seluruh kategori sekaligus, jadi
     * menambah tahun dari dalam WET LAB juga melahirkan tahun itu di GAS LAB dan
     * ENVIRONMENT CONTROL. Sekarang cakupannya mengikuti tempat tombolnya
     * ditekan - itulah yang dikirim {@code kategori} dan {@code sub}:
     *
     * <ul>
     *   <li>daftar kategori (keduanya kosong) -&gt; seluruh kategori, seperti dulu;
     *   <li>di dalam sebuah kategori -&gt; hanya kategori itu beserta item bakunya;
     *   <li>di dalam sebuah item -&gt; hanya item itu.
     * </ul>
     *
     * <p>Penjagaan "tahun sudah ada" ikut menyempit. Sebelumnya ia menolak
     * berdasarkan tahun saja untuk seluruh jenis, sehingga melengkapi Water
     * Pollutant pada tahun yang kategorinya sudah terbentuk MUSTAHIL - persis
     * jalan buntu yang membuat folder kemarin dibuat lewat ganti nama.
     *
     * <p>{@code sub} sengaja diabaikan untuk Uji Banding, mengikuti
     * {@code daftar()}: alur di sana kategori -&gt; tahun -&gt; daftar item, jadi
     * tingkat item tidak pernah menjadi tempat menambah tahun.
     */
    @PostMapping({"/qms/pt/year"})
    public String tambahTahun(@RequestParam String jenis, @RequestParam String year,
                              @RequestParam(required = false) String kategori,
                              @RequestParam(required = false) String sub,
                              Authentication auth, RedirectAttributes ra) {
        String slug = UB.equalsIgnoreCase(nz(jenis)) ? "uji-banding" : "uji-profisiensi";
        String back = "redirect:/qms/p/" + slug;
        /* revisi-ujibanding-24sep: Uji Banding kembali ke DAFTAR ITEM tahun yang
           baru dibuat, bukan ke daftar kategori. */
        String katBaru = nz(kategori).trim();
        String j = UB.equalsIgnoreCase(nz(jenis)) ? UB : UP;
        String itemBaru = UB.equals(j) ? "" : nz(sub).trim();
        boolean keDaftarUb = UB.equals(j) && !katBaru.isEmpty();
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin.");
            return back;
        }
        int th;
        try {
            th = Integer.parseInt(nz(year));
        } catch (Exception e) {
            ra.addFlashAttribute("err", "Tahun tidak valid.");
            return back;
        }
        if (th < 2000 || th > 2100) {
            ra.addFlashAttribute("err", "Tahun di luar rentang yang wajar.");
            return back;
        }

        /* Ke mana pengguna dikembalikan - tingkat yang sama dengan tempat
           tombolnya ditekan, supaya hasilnya langsung terlihat. */
        String kembali;
        if (keDaftarUb) {
            kembali = back + "?kategori=" + katBaru.replace(" ", "%20") + "&year=" + th;
        } else if (!itemBaru.isEmpty()) {
            kembali = back + "?kategori=" + katBaru.replace(" ", "%20")
                    + "&sub=" + itemBaru.replace(" ", "%20");
        } else if (!katBaru.isEmpty()) {
            kembali = back + "?kategori=" + katBaru.replace(" ", "%20");
        } else {
            kembali = back + "?year=" + th;
        }

        BlimsMasterItem sudah = katBaru.isEmpty() ? akarPertama(j, th) : akar(j, th, katBaru);
        if (sudah != null && (itemBaru.isEmpty() || punyaItem(sudah, itemBaru))) {
            ra.addFlashAttribute("err", itemBaru.isEmpty()
                    ? "Tahun " + th + " sudah ada."
                    : itemBaru + " tahun " + th + " sudah ada.");
            return kembali;
        }

        buatTahun(j, th, katBaru, itemBaru);
        ra.addFlashAttribute("msg", itemBaru.isEmpty()
                ? "Struktur folder tahun " + th + " dibuat."
                : "Folder " + itemBaru + " tahun " + th + " dibuat.");
        return kembali;
    }

    /** Folder akar mana pun pada sebuah (jenis, tahun) - lintas kategori. */
    private BlimsMasterItem akarPertama(String jenis, int tahun) {
        for (BlimsMasterItem f : folders()) {
            if (f.getParentId() == null && jenis.equalsIgnoreCase(nz(f.getC1()))
                    && String.valueOf(tahun).equals(nz(f.getC2()))) {
                return f;
            }
        }
        return null;
    }

    /**
     * Membuka kartu tahun yang folder paketnya belum ada, lalu melengkapinya.
     *
     * <p>revisi18-24sep: kartu tahun dulu memakai tautan cadangan ke halaman
     * daftar ketika folder tujuannya tidak ketemu, sehingga terlihat seolah
     * "kembali ke halaman sebelumnya". Kini kartu selalu menuju folder tahunnya
     * sendiri; bila subfoldernya memang belum ada, ia dibuat lebih dulu di sini.
     *
     * <p>Hanya MELENGKAPI: folder yang sudah ada tidak pernah ditimpa maupun
     * dihapus, dan pembuatan memakai bentuk yang sama persis dengan
     * {@link #buatTahun}. Memakai POST karena menulis data.
     */
    @PostMapping({"/qms/pt/buka"})
    public String bukaTahun(@RequestParam String jenis, @RequestParam String kategori,
                            @RequestParam(required = false) String sub,
                            @RequestParam String year,
                            Authentication auth, RedirectAttributes ra) {
        String j = UB.equalsIgnoreCase(nz(jenis)) ? UB : UP;
        String slug = UB.equals(j) ? "uji-banding" : "uji-profisiensi";
        String kat = nz(kategori).trim();
        String sb = nz(sub).trim();
        String back = "redirect:/qms/p/" + slug;

        BlimsMasterItem root = null;
        for (BlimsMasterItem f : folders()) {
            if (j.equalsIgnoreCase(nz(f.getC1())) && f.getParentId() == null
                    && nz(year).equals(nz(f.getC2()))
                    && kat.equalsIgnoreCase(nz(f.getC3()).trim())) {
                root = f;
                break;
            }
        }
        if (root == null) {
            ra.addFlashAttribute("err", "Folder tahun " + nz(year) + " untuk " + kat + " tidak ditemukan.");
            return back;
        }
        if (sb.isEmpty()) {
            /* revisi-ujibanding-24sep: pada Uji Banding, kategori yang PUNYA item
               (mis. ILM) berhenti di daftar item tahun itu. Tanpa penjagaan ini
               tombol "Buka" melompat ke checklist folder tahunnya sendiri --
               yaitu satu tingkat yang sudah tidak ada lagi dalam alur baru. */
            if (UB.equals(j) && !anak(root.getId()).isEmpty()) {
                return back + "?kategori=" + kat.replace(" ", "%20") + "&year=" + nz(year);
            }
            /* tanpa subfolder: folder tahun itu sendiri yang menyimpan checklistnya */
            return "redirect:/qms/pt/f/" + root.getId();
        }
        for (BlimsMasterItem sf : anak(root.getId())) {
            /* dicocokkan dengan namaPaket, bukan nama mentah - kalau tidak,
               folder yang sudah diganti nama akan dianggap belum ada dan
               tercipta ganda. */
            if (sb.equalsIgnoreCase(namaPaket(sf))) {
                return "redirect:/qms/pt/f/" + sf.getId();
            }
        }
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Folder \"" + sb + "\" tahun " + nz(year)
                    + " belum ada dan Anda tidak memiliki izin membuatnya. Hubungi QMS Administrator.");
            return back + "?kategori=" + kat + "&sub=" + sb;
        }
        BlimsMasterItem baru = this.svc.save(BlimsMasterItem.builder()
                .module("QMS_PTFOLDER").parentId(root.getId())
                .c1(j).c2(nz(year)).c3(kat)
                .name(sb)
                .orderNo(Integer.valueOf(anak(root.getId()).size() + 1))
                .status("Active").build());
        ra.addFlashAttribute("msg", "Folder \"" + sb + "\" tahun " + nz(year) + " dilengkapi.");
        return "redirect:/qms/pt/f/" + baru.getId();
    }

    /** Dipakai juga seeder demo - karena itu package-private, bukan private. */
    void buatTahun(String jenis, int tahun) {
        buatTahun(jenis, tahun, "", "");
    }

    /**
     * Membuat struktur sebuah tahun, dengan cakupan yang dapat dipersempit.
     *
     * <p>revisi-tahunperitem-25sep: dulu satu-satunya bentuk adalah "seluruh
     * kategori sekaligus", sehingga menambah tahun 2025 dari dalam WET LAB juga
     * melahirkan 2025 di GAS LAB dan ENVIRONMENT CONTROL. Kini:
     *
     * <ul>
     *   <li>{@code hanyaKategori} kosong -&gt; seluruh kategori (dipakai seeder);
     *   <li>terisi -&gt; hanya kategori itu;
     *   <li>{@code hanyaItem} terisi -&gt; hanya satu item di dalam kategori itu,
     *       mis. melengkapi Water Pollutant pada tahun yang kategorinya sudah ada.
     * </ul>
     *
     * <p><b>Idempoten.</b> Folder akar maupun item yang sudah ada tidak pernah
     * dibuat ulang, jadi memanggilnya dua kali tidak menghasilkan folder ganda.
     * Itu yang membuatnya aman dipakai untuk "melengkapi", bukan hanya "membuat".
     *
     * <p>{@code orderNo} tetap dihitung dari posisi di {@link #STRUKTUR}, bukan
     * dari urutan pembuatan - {@link #namaPaket} membaca nomor itu untuk
     * menentukan nama item yang ditampilkan, jadi menggesernya akan mengubah
     * nama item pada folder yang sudah terlanjur ada.
     */
    void buatTahun(String jenis, int tahun, String hanyaKategori, String hanyaItem) {
        String kat = nz(hanyaKategori).trim();
        String item = nz(hanyaItem).trim();
        int urut = 0;
        for (String[] st : STRUKTUR) {
            if (!st[0].equals(jenis)) {
                continue;
            }
            urut++;
            if (!kat.isEmpty() && !st[1].equalsIgnoreCase(kat)) {
                continue;
            }
            BlimsMasterItem root = akar(jenis, tahun, st[1]);
            if (root == null) {
                root = this.svc.save(BlimsMasterItem.builder()
                        .module("QMS_PTFOLDER")
                        .c1(jenis).c2(String.valueOf(tahun)).c3(st[1])
                        .name(st[1])
                        .orderNo(Integer.valueOf(urut))
                        .status("Active").build());
            }
            if (st[2].isEmpty()) {
                continue;
            }
            int su = 0;
            for (String sub : st[2].split("\\|")) {
                su++;
                if (!item.isEmpty() && !sub.equalsIgnoreCase(item)) {
                    continue;
                }
                if (punyaItem(root, sub)) {
                    continue;
                }
                this.svc.save(BlimsMasterItem.builder()
                        .module("QMS_PTFOLDER").parentId(root.getId())
                        .c1(jenis).c2(String.valueOf(tahun)).c3(st[1])
                        .name(sub)
                        .orderNo(Integer.valueOf(su))
                        .status("Active").build());
            }
        }
    }

    /** Folder akar sebuah (jenis, tahun, kategori), atau null bila belum ada. */
    private BlimsMasterItem akar(String jenis, int tahun, String kategori) {
        for (BlimsMasterItem f : folders()) {
            if (f.getParentId() == null && jenis.equalsIgnoreCase(nz(f.getC1()))
                    && String.valueOf(tahun).equals(nz(f.getC2()))
                    && kategori.equalsIgnoreCase(nz(f.getC3()).trim())) {
                return f;
            }
        }
        return null;
    }

    /**
     * Apakah folder akar sudah memuat item bernama {@code nama}?
     *
     * <p>Dicocokkan lewat {@link #namaPaket}, bukan nama mentah - sama seperti
     * {@code bukaTahun}. Folder yang sudah diganti nama tetap dikenali, jadi
     * tidak tercipta folder kembar yang tampil dengan nama sama di layar.
     */
    private boolean punyaItem(BlimsMasterItem root, String nama) {
        for (BlimsMasterItem sf : anak(root.getId())) {
            if (nama.equalsIgnoreCase(namaPaket(sf))) {
                return true;
            }
        }
        return false;
    }

    /** Mengganti nama folder - subfolder ILM memang dirancang dapat diganti nama. */
    @PostMapping({"/qms/pt/f/{id}/rename"})
    public String rename(@PathVariable Long id, @RequestParam String nama,
                         Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/qms/pt/f/" + id;
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin.");
            return back;
        }
        BlimsMasterItem f = this.svc.master(id);
        if (f == null || !"QMS_PTFOLDER".equals(f.getModule())) {
            return "redirect:/qms/p/uji-profisiensi";
        }
        /* revisi19b-26sep: folder TAHUN (akar) tidak lagi bisa diganti namanya.
           Keluhan CAA: mengganti nama folder tahun hanya mengubah label,
           foldernya tetap tercatat pada tahun lama (kolom c2) sehingga di
           halaman daftar seolah muncul folder baru. Yang benar: folder tahun
           dipindah lewat "Ubah Tahun" di bawah. */
        if (f.getParentId() == null) {
            ra.addFlashAttribute("err",
                    "Folder tahun tidak diganti namanya. Gunakan tombol Ubah Tahun untuk memindahkannya ke tahun lain.");
            return back;
        }
        if (nz(nama).isEmpty()) {
            ra.addFlashAttribute("err", "Nama folder wajib diisi.");
            return back;
        }
        f.setName(nz(nama));
        this.svc.save(f);
        ra.addFlashAttribute("msg", "Nama folder diubah menjadi " + nz(nama) + ".");
        return back;
    }

    /**
     * Memindahkan sebuah folder tahun (folder akar) ke tahun lain.
     *
     * <p>revisi19b-26sep: permintaan CAA - "harusnya ganti TAHUN saja". Kolom
     * c2 folder beserta seluruh subfoldernya diubah, karena daftar tahun di
     * halaman depan dikelompokkan dari c2. Perpindahan ke pasangan
     * (kategori, tahun) yang sudah ada ditolak supaya tidak lahir folder
     * kembar seperti Water Pollutant 2026 yang sempat ganda.
     */
    @PostMapping({"/qms/pt/f/{id}/tahun"})
    public String ubahTahun(@PathVariable Long id, @RequestParam String tahun,
                            Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/qms/pt/f/" + id;
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin.");
            return back;
        }
        BlimsMasterItem f = this.svc.master(id);
        if (f == null || !"QMS_PTFOLDER".equals(f.getModule())) {
            return "redirect:/qms/p/uji-profisiensi";
        }
        if (f.getParentId() != null) {
            ra.addFlashAttribute("err", "Hanya folder tahun yang bisa dipindah tahunnya.");
            return back;
        }
        String th = nz(tahun).trim();
        if (!th.matches("\\d{4}")) {
            ra.addFlashAttribute("err", "Tahun harus 4 digit angka, mis. 2026.");
            return back;
        }
        if (th.equals(nz(f.getC2()).trim())) {
            return back;
        }
        for (BlimsMasterItem lain : folders()) {
            if (!lain.getId().equals(id) && lain.getParentId() == null
                    && nz(f.getC1()).equalsIgnoreCase(nz(lain.getC1()))
                    && nz(f.getC3()).trim().equalsIgnoreCase(nz(lain.getC3()).trim())
                    && th.equals(nz(lain.getC2()).trim())) {
                ra.addFlashAttribute("err",
                        "Folder " + nz(f.getC3()) + " tahun " + th + " sudah ada.");
                return back;
            }
        }
        f.setC2(th);
        this.svc.save(f);
        /* subfolder ikut pindah supaya kelompok tahunnya tetap konsisten */
        for (BlimsMasterItem sf : anak(f.getId())) {
            sf.setC2(th);
            this.svc.save(sf);
        }
        ra.addFlashAttribute("msg",
                "Folder " + nz(f.getName()) + " dipindah ke tahun " + th + ".");
        return back;
    }

    /**
     * Menghapus satu folder Uji Profisiensi beserta isinya SENDIRI.
     *
     * <p>Cakupannya sempit dengan sengaja: hanya dokumen checklist
     * ({@code QMS_PTDOC}) dan data peserta ({@code QMS_PTPESERTA}) yang induknya
     * folder ini. Folder lain, kategori lain, dan modul lain tidak tersentuh.
     *
     * <p>Tiga penjagaan, masing-masing menutup satu cara merusak data:
     *
     * <ol>
     *   <li>Modul diperiksa. {@code blims_master_item} dipakai bersama 16+ modul,
     *       jadi tanpa ini alamat /qms/pt/f/&lt;id&gt;/delete akan menghapus record
     *       modul MANA PUN yang kebetulan ber-id sama.
     *   <li>Jenis diperiksa. Permintaannya khusus Uji Profisiensi; tampilan dan
     *       alur Uji Banding tidak boleh ikut berubah.
     *   <li>Folder yang masih memuat folder lain ditolak. Folder tahun seperti
     *       "WET LAB 2026" memayungi beberapa folder sekaligus, dan menghapusnya
     *       berarti membuang isi yang bukan miliknya sendiri -- di luar cakupan
     *       yang diminta. Karena itu tombolnya pun hanya muncul di folder daun.
     * </ol>
     *
     * <p>Berkas fisik di disk sengaja dibiarkan, sama seperti
     * {@code BlimsQmsKumController.deleteKum}: yang dihapus catatannya, sehingga
     * penghapusan tidak pernah bisa menghilangkan berkas milik folder lain yang
     * kebetulan bernama sama.
     */
    @PostMapping({"/qms/pt/f/{id}/delete"})
    public String hapusFolder(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem f = this.svc.master(id);
        if (f == null || !"QMS_PTFOLDER".equals(f.getModule())) {
            return "redirect:/qms/p/uji-profisiensi";
        }
        String back = "redirect:/qms/pt/f/" + id;
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin menghapus folder.");
            return back;
        }
        if (!UP.equalsIgnoreCase(nz(f.getC1()))) {
            ra.addFlashAttribute("err", "Penghapusan folder hanya tersedia untuk Uji Profisiensi.");
            return back;
        }
        if (!anak(id).isEmpty()) {
            ra.addFlashAttribute("err",
                    "Folder ini masih memuat folder lain. Hapus folder di dalamnya lebih dulu.");
            return back;
        }

        Long indukId = f.getParentId();
        String nama = nz(f.getName());
        /* dibaca SEBELUM penghapusan - sesudahnya entitasnya sudah terlepas */
        String tahun = nz(f.getC2());
        List<BlimsMasterItem> dokumen = new ArrayList<BlimsMasterItem>(
                this.svc.children("QMS_PTDOC", id));
        List<BlimsMasterItem> peserta = new ArrayList<BlimsMasterItem>(
                this.svc.children("QMS_PTPESERTA", id));
        for (BlimsMasterItem d : dokumen) {
            this.svc.deleteMaster(d.getId());
        }
        for (BlimsMasterItem p : peserta) {
            this.svc.deleteMaster(p.getId());
        }
        this.svc.deleteMaster(id);

        /* Pesannya menyebut TAHUN, bukan cuma nama item - supaya yang terbaca
           adalah "satu tahun hilang", bukan "itemnya hilang". */
        ra.addFlashAttribute("msg", "Uji Profisiensi " + nama + " tahun " + tahun
                + " dihapus beserta " + dokumen.size() + " dokumen checklist dan "
                + peserta.size() + " data peserta.");
        /* Kembali ke folder tahun di atasnya - halaman itu memang sudah memuat
           daftar folder tahun tersebut, jadi folder yang baru dihapus langsung
           terlihat hilang tanpa perlu halaman perantara. */
        return indukId != null
                ? "redirect:/qms/pt/f/" + indukId
                : "redirect:/qms/p/uji-profisiensi?kategori="
                        + nz(f.getC3()).replace(" ", "%20");
    }

    @PostMapping({"/qms/pt/f/{id}/doc"})
    public String unggahDoc(@PathVariable Long id, @RequestParam String slot,
                            @RequestParam("file") MultipartFile file,
                            Principal p, Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/qms/pt/f/" + id;
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin.");
            return back;
        }
        String label = labelSlot(nz(slot));
        if (label == null) {
            ra.addFlashAttribute("err", "Slot dokumen tidak dikenal.");
            return back;
        }
        String stored = simpan(file, "ptdoc", ra);
        if (stored == null) {
            return back;
        }
        /* versi lama pada slot yang sama disisihkan, bukan dihapus - riwayatnya
           tetap ada persis seperti pola KUM/KRD/Audit. */
        for (BlimsMasterItem d : this.svc.children("QMS_PTDOC", id)) {
            if (nz(slot).equalsIgnoreCase(nz(d.getCode())) && "Y".equalsIgnoreCase(nz(d.getC6()))) {
                d.setC6("N");
                d.setStatus("Superseded");
                this.svc.save(d);
            }
        }
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_PTDOC").parentId(id)
                .code(nz(slot)).c2(label)
                .name(file.getOriginalFilename()).c1(stored)
                .c3(p != null ? p.getName() : "system")
                .c4(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c6("Y").status("Active").build());
        ra.addFlashAttribute("msg", label + " diunggah.");
        return back;
    }

    @PostMapping({"/qms/pt/f/{id}/peserta"})
    public String tambahPeserta(@PathVariable Long id, @RequestParam String nama,
                                @RequestParam(required = false) String namaDok,
                                @RequestParam("file") MultipartFile file,
                                Principal p, Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/qms/pt/f/" + id;
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin.");
            return back;
        }
        if (nz(nama).isEmpty()) {
            ra.addFlashAttribute("err", "Nama peserta wajib diisi.");
            return back;
        }
        /* revisi11-24sep: nama dokumen kini wajib. Atribut required di layar saja
           tidak cukup - proteksi itu hilang begitu request dikirim di luar browser,
           mengikuti pola validasi yang sudah dipakai "Nama peserta" di atas.
           Entri LAMA yang c2-nya kosong tidak tersentuh: pemeriksaan ini hanya
           berlaku pada penyimpanan baru. */
        if (nz(namaDok).isEmpty()) {
            ra.addFlashAttribute("err", "Nama dokumen wajib diisi.");
            return back;
        }
        String stored = simpan(file, "ptpeserta", ra);
        if (stored == null) {
            return back;
        }
        int n = this.svc.children("QMS_PTPESERTA", id).size();
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_PTPESERTA").parentId(id)
                .name(file.getOriginalFilename())
                /* c2 = nama dokumen yang diisi pengguna; kalau dikosongkan,
                   nama berkas aslinya yang dipakai supaya baris tabelnya tidak
                   pernah kosong. */
                .c1(stored).c5(nz(nama))
                .c2(nz(namaDok).trim().isEmpty() ? file.getOriginalFilename() : nz(namaDok).trim())
                .c3(p != null ? p.getName() : "system")
                .c4(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .orderNo(Integer.valueOf(n + 1)).status("Active").build());
        ra.addFlashAttribute("msg", "Hasil peserta " + nz(nama) + " ditambahkan.");
        return back;
    }

    @PostMapping({"/qms/pt/f/{id}/peserta/{pid}/delete"})
    public String hapusPeserta(@PathVariable Long id, @PathVariable Long pid,
                               Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/qms/pt/f/" + id;
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin.");
            return back;
        }
        BlimsMasterItem x = this.svc.master(pid);
        if (x != null && "QMS_PTPESERTA".equals(x.getModule())) {
            this.svc.deleteMaster(pid);
            ra.addFlashAttribute("msg", "Hasil peserta dihapus.");
        }
        return back;
    }

    /* =========================================== sertifikat lintas folder */

    /**
     * Sertifikat Uji Profisiensi - satu daftar seluruh berkas pada slot
     * {@code sertifikat} dari semua folder, kedua jenis.
     */
    @GetMapping({"/qms/p/sertifikat-pt"})
    public String sertifikat(Model model, Authentication auth) {
        shell(model, auth);
        Map<Long, BlimsMasterItem> byId = new LinkedHashMap<Long, BlimsMasterItem>();
        for (BlimsMasterItem f : folders()) {
            byId.put(f.getId(), f);
        }
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
        for (BlimsMasterItem d : this.svc.masters("QMS_PTDOC")) {
            if (!"sertifikat".equalsIgnoreCase(nz(d.getCode()))
                    || !"Y".equalsIgnoreCase(nz(d.getC6()))) {
                continue;
            }
            BlimsMasterItem f = byId.get(d.getParentId());
            if (f == null) {
                continue;
            }
            BlimsMasterItem induk = f.getParentId() == null ? null : byId.get(f.getParentId());
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", d.getId());
            m.put("folderId", f.getId());
            m.put("jenis", UB.equalsIgnoreCase(nz(f.getC1())) ? "Uji Banding" : "Uji Profisiensi");
            m.put("tahun", nz(f.getC2()));
            m.put("kategori", nz(f.getC3()));
            m.put("folder", induk == null ? nz(f.getName())
                    : nz(induk.getName()) + " / " + nz(f.getName()));
            m.put("fileName", nz(d.getName()));
            m.put("by", nz(d.getC3()));
            m.put("at", nz(d.getC4()));
            rows.add(m);
        }
        rows.sort(new Comparator<Map<String, Object>>() {
            @Override
            public int compare(Map<String, Object> a, Map<String, Object> b) {
                return String.valueOf(b.get("tahun")).compareTo(String.valueOf(a.get("tahun")));
            }
        });
        model.addAttribute("rows", rows);
        return "blims/qms-pt-cert";
    }

    /* ==================================================================== util */

    /** Ikon material untuk kartu kategori; jatuh ke folder bila tak dikenal. */
    private static String ikonKategori(String kategori) {
        String k = nz(kategori).toUpperCase(Locale.ROOT);
        if (k.startsWith("ILM")) return "science";
        if (k.startsWith("ATCT")) return "biotech";
        if (k.startsWith("ANTAR")) return "groups";
        if (k.startsWith("WET")) return "water_drop";
        if (k.startsWith("GAS")) return "propane_tank";
        if (k.startsWith("ENVIRON")) return "eco";
        return "folder_special";
    }

    /**
     * Teks contoh kolom "Nama Dokumen" pada modal Tambah Hasil Peserta.
     *
     * <p>Modal itu dipakai bersama seluruh kategori Uji Banding, jadi teksnya
     * dipilih menurut kategori folder. Menambah kategori berikutnya cukup satu
     * baris di sini.
     */
    private static String hintNamaDokumen(String kategori) {
        String k = nz(kategori).toUpperCase(Locale.ROOT);
        if (k.startsWith("ILM")) {
            return "cth. Hasil Peserta ILM 128 PT Pupuk Kaltim";
        }
        if (k.startsWith("ATCT")) {
            return "cth. Hasil Peserta ATCT 2026 PT Badak NGL";
        }
        if (k.startsWith("ANTAR")) {
            return "cth. Hasil Peserta Cheryn Ayudya";
        }
        return "mis. Hasil Uji Kadar Air";
    }

    /**
     * Teks contoh kolom "Nama Peserta" pada modal yang sama.
     *
     * <p>ILM dan ATCT pesertanya perusahaan, sedangkan ANTAR ANALIS pesertanya
     * orang - jadi contohnya perlu berbeda. Kategori selain ANTAR ANALIS
     * sengaja memakai teks lama tanpa perubahan.
     */
    private static String hintNamaPeserta(String kategori) {
        if (nz(kategori).toUpperCase(Locale.ROOT).startsWith("ANTAR")) {
            return "cth. Cheryn Ayudya";
        }
        return "mis. PT Pupuk Kaltim (PKT)";
    }

    /** Keterangan singkat pada kartu kategori. */
    private static String ketKategori(String kategori) {
        String k = nz(kategori).toUpperCase(Locale.ROOT);
        if (k.startsWith("ILM")) return "Interlaboratory Comparison antar perusahaan, per peserta";
        if (k.startsWith("ATCT")) return "Analyst Technical Competency Test";
        if (k.startsWith("ANTAR")) return "Uji banding antar analis di dalam laboratorium";
        return "Folder per tahun beserta checklist dokumennya";
    }

    /**
     * Label sebuah slot, dicari pada SELURUH daftar checklist.
     *
     * <p>Kode slot bisa dipakai bersama beberapa kategori (mis. "calculation"),
     * dan label yang dikembalikan hanya dipakai untuk penamaan berkas, jadi
     * pencocokan pertama sudah memadai.
     */
    private static String labelSlot(String slot) {
        String[][][] semua = { SLOTS_UP, SLOTS_ILM, SLOTS_ATCT, SLOTS_ANTAR };
        for (String[][] daftar : semua) {
            for (String[] s : daftar) {
                if (s[0].equalsIgnoreCase(slot)) {
                    return s[1];
                }
            }
        }
        return null;
    }

    private static String simpan(MultipartFile file, String prefix, RedirectAttributes ra) {
        if (file == null || file.isEmpty()) {
            ra.addFlashAttribute("err", "Berkas wajib dipilih.");
            return null;
        }
        if (file.getSize() > MAX_BYTES) {
            ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB.");
            return null;
        }
        String orig = file.getOriginalFilename();
        String fn = orig == null ? "" : orig.toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".doc") || fn.endsWith(".docx")
                || fn.endsWith(".xls") || fn.endsWith(".xlsx")
                || fn.endsWith(".jpg") || fn.endsWith(".jpeg") || fn.endsWith(".png"))) {
            ra.addFlashAttribute("err", "Tipe berkas tidak didukung. Gunakan PDF, DOC(X), XLS(X), atau gambar.");
            return null;
        }
        try {
            Files.createDirectories(Paths.get(DIR));
            String ext = orig != null && orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
            ext = ext.replaceAll("[^A-Za-z0-9.]", "");
            String stored = prefix + "-" + System.currentTimeMillis() + ext;
            file.transferTo(new File(DIR + stored));
            return stored;
        } catch (IOException e) {
            ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage());
            return null;
        }
    }

    private static String nz(String s) {
        return s == null ? "" : s.trim();
    }
}
