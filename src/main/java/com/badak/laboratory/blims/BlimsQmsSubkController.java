package com.badak.laboratory.blims;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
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
 * Laboratorium Subkontrak - rekap per TAHUN (pola sama dengan Kaji Ulang Manajemen).
 *
 * TANPA tabel baru - memakai blims_master_item:
 *   QMS_SUBK     : paket tahun, c1=tahun, orderNo=tahun
 *   QMS_SUBKROW  : parentId=tahun, c1..c6 = kolom tabel (lihat COLS), description=keterangan, orderNo
 *   QMS_SUBKFILE : parentId=baris, code=slot (sow|invoice|ba), name=file asli, c1=file tersimpan,
 *                  c3=oleh, c4=waktu, c6=Y/N versi aktif, status
 *   QMS_SUBKEVAL : parentId=baris, code=No. Rekaman, c1=tanggal, c2=skor CSV 6 kriteria,
 *                  c3=alamat & telp, c4=ruang lingkup, c5=dibuat oleh (nama|jabatan),
 *                  c6=disetujui oleh (nama|jabatan), description=catatan, num1=rata-rata
 * Format cetak evaluasi mengikuti FL/CTR.03 Evaluasi Pemasok Barang.
 */
@Controller
public class BlimsQmsSubkController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    /**
     * Tujuh kolom isian tabel tahunan, disimpan di c1..c7.
     *
     * <p>revisi38-24sep: GAMBAR A tidak pernah terlampir di permintaan. Tujuh
     * kolom di bawah adalah ASUMSI yang dipilih dari lazimnya formulir daftar
     * laboratorium subkontrak. Labelnya cukup diubah di larik ini saja -- tabel,
     * formulir isian, dan halaman detail semuanya membacanya dari sini, jadi
     * mengganti nama kolom tidak menyentuh berkas lain.
     */
    static final String[] COLS = {
            "Nama Perusahaan / Instansi",
            "Alamat",
            "No. Telp/Fax",
            "Ruang Lingkup Pekerjaan",
            "No. Kontrak / PO",
            "Tanggal Kontrak",
            "Nilai Kontrak",
    };

    /**
     * Sepuluh jenis dokumen kelengkapan: {slot, label}.
     *
     * <p>revisi39-24sep: tiap jenis boleh memuat LEBIH DARI SATU berkas --
     * Invoice dan Berita Acara memang biasanya banyak. Unggahan baru karena itu
     * tidak lagi menggugurkan yang lama.
     */
    static final String[][] SLOTS = {
            {"sow",      "Scope of Work (SOW)"},
            {"memo",     "Memo"},
            {"risk",     "Analisis Resiko"},
            {"tra",      "TRA"},
            {"quote",    "Quotation"},
            {"estimasi", "Estimasi Biaya"},
            {"garansi",  "Garansi"},
            {"service",  "Service Report"},
            {"invoice",  "Invoice"},
            {"ba",       "Berita Acara"},
    };

    /** uraian penilaian FL/CTR.03 */
    static final String[] CRITERIA = {
            "Kualitas barang atau kualitas hasil pengujian",
            "Ketepatan waktu",
            "Harga",
            "Kemampuan teknis Laboratorium sub kontrak",
            "Pelayanan",
            "Sarana",
    };

    private final BlimsService svc;

    public BlimsQmsSubkController(BlimsService svc) {
        this.svc = svc;
    }

    /* revisi38-24sep: Konvensi D - pengisian data hanya untuk admin. */
    private boolean canWrite(Authentication auth) {
        if (auth == null) return false;
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    private void shell(Model model, Authentication auth) {
        model.addAttribute("menu", BlimsQmsController.menu());
        model.addAttribute("activeCat", "external-lab");
        model.addAttribute("canWrite", canWrite(auth));
    }

    private BlimsMasterItem get(Long id, String module) {
        BlimsMasterItem d = id == null ? null : this.svc.master(id);
        return d != null && module.equals(d.getModule()) ? d : null;
    }

    private List<BlimsMasterItem> rows(Long yearId) {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.children("QMS_SUBKROW", yearId));
        l.sort(Comparator.comparing(x -> x.getOrderNo() == null ? 0 : x.getOrderNo()));
        return l;
    }

    /**
     * Seluruh berkas aktif pada satu slot, terbaru di atas.
     *
     * <p>revisi39-24sep: sebuah slot kini boleh memuat banyak berkas sekaligus.
     */
    private List<BlimsMasterItem> filesForSlot(Long rowId, String slot) {
        List<BlimsMasterItem> out = new ArrayList<>();
        for (BlimsMasterItem f : this.svc.children("QMS_SUBKFILE", rowId)) {
            if (slot.equalsIgnoreCase(nz(f.getCode())) && !"N".equalsIgnoreCase(nz(f.getC6()))) {
                out.add(f);
            }
        }
        out.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC4())).reversed());
        return out;
    }

    /** Berkas terbaru pada satu slot, atau null kalau slotnya masih kosong. */
    private BlimsMasterItem currentFile(Long rowId, String slot) {
        List<BlimsMasterItem> l = filesForSlot(rowId, slot);
        return l.isEmpty() ? null : l.get(0);
    }

    private BlimsMasterItem eval(Long rowId) {
        List<BlimsMasterItem> l = this.svc.children("QMS_SUBKEVAL", rowId);
        return l.isEmpty() ? null : l.get(0);
    }

    static int[] scores(String csv) {
        int[] s = new int[CRITERIA.length];
        String[] p = nz(csv).split(",");
        for (int i = 0; i < s.length && i < p.length; i++) {
            try { s[i] = Integer.parseInt(p[i].trim()); } catch (Exception ignore) { s[i] = 0; }
        }
        return s;
    }

    static String kategori(double avg) {
        if (avg >= 4.5) return "Sangat Baik & Mampu";
        if (avg >= 3.0) return "Baik & Mampu";
        if (avg >= 2.0) return "Cukup & Mampu";
        return "Kurang & Tidak Mampu";
    }

    /* ---------------- daftar: kartu per TAHUN ---------------- */
    @GetMapping({"/qms/p/subkontrak"})
    public String list(Model model, Authentication auth) {
        shell(model, auth);
        Map<String, BlimsMasterItem> byYear = new LinkedHashMap<>();
        for (BlimsMasterItem d : this.svc.masters("QMS_SUBK")) byYear.putIfAbsent(nz(d.getC1()), d);
        LinkedHashSet<Integer> yset = new LinkedHashSet<>();
        for (String y : byYear.keySet()) { try { yset.add(Integer.parseInt(y)); } catch (Exception ignore) {} }
        yset.add(LocalDate.now().getYear());
        List<Integer> yl = new ArrayList<>(yset);
        yl.sort(Comparator.reverseOrder());

        List<Map<String, Object>> cards = new ArrayList<>();
        for (Integer y : yl) {
            BlimsMasterItem d = byYear.get(String.valueOf(y));
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("year", y);
            m.put("has", d != null);
            if (d != null) {
                m.put("id", d.getId());
                m.put("rows", rows(d.getId()).size());
            }
            cards.add(m);
        }
        model.addAttribute("cards", cards);
        model.addAttribute("nextYear", LocalDate.now().getYear());
        return "blims/qms-subk";
    }

    @PostMapping({"/qms/subk/add-year"})
    public String addYear(@RequestParam String year, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin menambah tahun."); return "redirect:/qms/p/subkontrak"; }
        int yv;
        try { yv = Integer.parseInt(nz(year)); if (yv < 2000 || yv > 2100) throw new NumberFormatException(); }
        catch (Exception e) { ra.addFlashAttribute("err", "Tahun tidak valid."); return "redirect:/qms/p/subkontrak"; }
        for (BlimsMasterItem d : this.svc.masters("QMS_SUBK"))
            if (String.valueOf(yv).equals(nz(d.getC1()))) return "redirect:/qms/subk/" + d.getId();
        BlimsMasterItem d = this.svc.save(BlimsMasterItem.builder()
                .module("QMS_SUBK").name("Laboratorium Subkontrak " + yv)
                .c1(String.valueOf(yv)).orderNo(yv).status("Active").build());
        return "redirect:/qms/subk/" + d.getId();
    }

    /* ---------------- tabel tahun ---------------- */
    @GetMapping({"/qms/subk/{id}"})
    public String year(@PathVariable Long id, Model model, Authentication auth) {
        shell(model, auth);
        BlimsMasterItem d = get(id, "QMS_SUBK");
        if (d == null) return "redirect:/qms/p/subkontrak";
        List<Map<String, Object>> list = new ArrayList<>();
        for (BlimsMasterItem r : rows(id)) {
            int have = 0;
            for (String[] s : SLOTS) if (currentFile(r.getId(), s[0]) != null) have++;
            BlimsMasterItem ev = eval(r.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("no", list.size() + 1);
            m.put("cols", new String[]{nz(r.getC1()), nz(r.getC2()), nz(r.getC3()),
                    nz(r.getC4()), nz(r.getC5()), nz(r.getC6()), nz(r.getC7())});
            m.put("notes", nz(r.getDescription()));
            m.put("have", have);
            m.put("avg", ev == null || ev.getNum1() == null ? null : String.format(Locale.US, "%.1f", ev.getNum1()));
            list.add(m);
        }
        model.addAttribute("d", d);
        model.addAttribute("cols", COLS);
        model.addAttribute("rows", list);
        model.addAttribute("slotCount", SLOTS.length);
        return "blims/qms-subk-year";
    }

    @PostMapping({"/qms/subk/{id}/row"})
    public String saveRow(@PathVariable Long id, @RequestParam(required = false) Long rowId,
                          @RequestParam(required = false) String c1, @RequestParam(required = false) String c2,
                          @RequestParam(required = false) String c3, @RequestParam(required = false) String c4,
                          @RequestParam(required = false) String c5, @RequestParam(required = false) String c6,
                          @RequestParam(required = false) String c7,
                          @RequestParam(required = false) String notes,
                          Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/qms/subk/" + id;
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return back; }
        if (get(id, "QMS_SUBK") == null) return "redirect:/qms/p/subkontrak";
        BlimsMasterItem r;
        if (rowId != null) {
            r = get(rowId, "QMS_SUBKROW");
            if (r == null || !id.equals(r.getParentId())) return back;
        } else {
            r = BlimsMasterItem.builder().module("QMS_SUBKROW").parentId(id)
                    .orderNo(this.svc.children("QMS_SUBKROW", id).size() + 1).build();
        }
        r.setName(nz(c1)); r.setC1(nz(c1)); r.setC2(nz(c2)); r.setC3(nz(c3));
        r.setC4(nz(c4)); r.setC5(nz(c5)); r.setC6(nz(c6)); r.setC7(nz(c7));
        r.setDescription(nz(notes));
        this.svc.save(r);
        ra.addFlashAttribute("msg", rowId != null ? "Baris diperbarui." : "Baris ditambahkan.");
        return back;
    }

    @PostMapping({"/qms/subk/{id}/row/{rowId}/delete"})
    public String deleteRow(@PathVariable Long id, @PathVariable Long rowId, Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/qms/subk/" + id;
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return back; }
        BlimsMasterItem r = get(rowId, "QMS_SUBKROW");
        if (r == null || !id.equals(r.getParentId())) return back;
        for (BlimsMasterItem f : this.svc.children("QMS_SUBKFILE", rowId)) this.svc.deleteMaster(f.getId());
        for (BlimsMasterItem e : this.svc.children("QMS_SUBKEVAL", rowId)) this.svc.deleteMaster(e.getId());
        this.svc.deleteMaster(rowId);
        ra.addFlashAttribute("msg", "Baris dihapus.");
        return back;
    }

    /* ---------------- action: dokumen kelengkapan + vendor evaluation ---------------- */
    @GetMapping({"/qms/subk/row/{rowId}"})
    public String row(@PathVariable Long rowId, Model model, Authentication auth) {
        shell(model, auth);
        BlimsMasterItem r = get(rowId, "QMS_SUBKROW");
        if (r == null) return "redirect:/qms/p/subkontrak";
        BlimsMasterItem d = this.svc.master(r.getParentId());

        List<Map<String, Object>> checklist = new ArrayList<>();
        int have = 0;
        for (String[] s : SLOTS) {
            /* revisi39-24sep: satu slot boleh berisi banyak berkas. Yang
               dihitung "terpenuhi" adalah slotnya, bukan jumlah berkasnya. */
            List<BlimsMasterItem> isi = filesForSlot(rowId, s[0]);
            if (!isi.isEmpty()) have++;
            List<Map<String, Object>> berkas = new ArrayList<>();
            for (BlimsMasterItem f : isi) {
                Map<String, Object> b = new LinkedHashMap<>();
                b.put("id", f.getId());
                b.put("name", nz(f.getName()));
                b.put("by", nz(f.getC3()));
                b.put("at", nz(f.getC4()));
                berkas.add(b);
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("slot", s[0]);
            m.put("label", s[1]);
            m.put("present", !isi.isEmpty());
            m.put("count", isi.size());
            m.put("berkas", berkas);
            checklist.add(m);
        }

        /* revisi38-24sep butir 4: yang ditampilkan adalah nomor urut baris di
           dalam tahunnya, bukan id basis data yang meloncat jauh (mis. 2393). */
        int urut = 0;
        List<BlimsMasterItem> sekandung = rows(r.getParentId());
        for (int i = 0; i < sekandung.size(); i++) {
            if (rowId.equals(sekandung.get(i).getId())) { urut = i + 1; break; }
        }
        List<BlimsMasterItem> files = new ArrayList<>(this.svc.children("QMS_SUBKFILE", rowId));
        files.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC4())).reversed());

        BlimsMasterItem ev = eval(rowId);
        BlimsMasterItem evalFile = currentFile(rowId, "eval");
        String defaultAddress = nz(r.getC2());
        if (!nz(r.getC3()).isEmpty()) {
            defaultAddress = defaultAddress.isEmpty() ? nz(r.getC3()) : defaultAddress + " / " + nz(r.getC3());
        }

        model.addAttribute("d", d);
        model.addAttribute("r", r);
        model.addAttribute("no", urut);
        model.addAttribute("cols", COLS);
        model.addAttribute("colVals", new String[]{nz(r.getC1()), nz(r.getC2()), nz(r.getC3()),
                nz(r.getC4()), nz(r.getC5()), nz(r.getC6()), nz(r.getC7())});
        model.addAttribute("checklist", checklist);
        model.addAttribute("haveCount", have);
        model.addAttribute("slotCount", SLOTS.length);
        model.addAttribute("complete", (int) Math.round(have * 100.0 / SLOTS.length));
        model.addAttribute("files", files);
        model.addAttribute("slotLabels", slotLabels());
        model.addAttribute("criteria", CRITERIA);
        model.addAttribute("ev", ev);
        model.addAttribute("evalFile", evalFile);
        model.addAttribute("defaultAddress", defaultAddress);
        model.addAttribute("scores", scores(ev == null ? "" : ev.getC2()));
        model.addAttribute("made", split(ev == null ? "" : ev.getC5()));
        model.addAttribute("approved", split(ev == null ? "" : ev.getC6()));
        if (ev != null && ev.getNum1() != null) {
            model.addAttribute("avg", String.format(Locale.US, "%.1f", ev.getNum1()));
            model.addAttribute("kategori", kategori(ev.getNum1()));
        }
        return "blims/qms-subk-row";
    }

    private static Map<String, String> slotLabels() {
        Map<String, String> m = new LinkedHashMap<>();
        for (String[] s : SLOTS) m.put(s[0], s[1]);
        m.put("eval", "Vendor Evaluation (bertanda tangan)");
        return m;
    }

    /** "nama|jabatan" -> {nama, jabatan} */
    private static String[] split(String s) {
        String[] p = nz(s).split("\\|", -1);
        return new String[]{p[0].trim(), p.length > 1 ? p[1].trim() : ""};
    }

    /**
     * revisi39b-30sep: satu kali unggah boleh memuat BANYAK berkas (input file
     * bertanda multiple). Invoice dan Berita Acara biasanya lebih dari satu,
     * jadi CAA minta semuanya bisa dipilih sekaligus, tidak satu-satu. Tiap
     * berkas diperiksa sendiri: yang gagal dilaporkan, yang lain tetap tersimpan.
     */
    @PostMapping({"/qms/subk/row/{rowId}/file"})
    public String upload(@PathVariable Long rowId, @RequestParam String slot,
                         @RequestParam("file") MultipartFile[] files,
                         Principal p, Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/qms/subk/row/" + rowId;
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin mengunggah berkas."); return back; }
        if (get(rowId, "QMS_SUBKROW") == null) return "redirect:/qms/p/subkontrak";
        if (!slotLabels().containsKey(slot)) { ra.addFlashAttribute("err", "Slot dokumen tidak dikenal."); return back; }
        int ok = 0;
        List<String> gagal = new ArrayList<>();
        for (MultipartFile file : files == null ? new MultipartFile[0] : files) {
            if (file == null || file.isEmpty()) continue;
            String nama = nz(file.getOriginalFilename());
            if (file.getSize() > MAX_BYTES) { gagal.add(nama + " (lebih dari 25 MB)"); continue; }
            String fn = nama.toLowerCase(Locale.ROOT);
            if (!(fn.endsWith(".pdf") || fn.endsWith(".docx") || fn.endsWith(".xlsx")
                    || fn.endsWith(".jpg") || fn.endsWith(".jpeg") || fn.endsWith(".png"))) {
                gagal.add(nama + " (tipe tidak didukung)");
                continue;
            }
            String stored;
            try {
                Files.createDirectories(Paths.get(DIR));
                String ext = fn.contains(".") ? fn.substring(fn.lastIndexOf('.')).replaceAll("[^a-z0-9.]", "") : "";
                /* nanoTime ikut dalam nama: beberapa berkas dalam satu milidetik tidak boleh saling menimpa */
                stored = "subk-" + System.currentTimeMillis() + "-" + (System.nanoTime() % 100000) + ext;
                file.transferTo(new File(DIR + stored));
            } catch (IOException e) {
                gagal.add(nama + " (gagal disimpan: " + e.getMessage() + ")");
                continue;
            }
            /* revisi39-24sep: unggahan baru DITAMBAHKAN, bukan menggantikan. Kekeliruan
               unggah dihapus lewat tombol hapusnya sendiri, bukan dengan menimpa diam-diam. */
            this.svc.save(BlimsMasterItem.builder()
                    .module("QMS_SUBKFILE").parentId(rowId).code(slot)
                    .name(file.getOriginalFilename()).c1(stored)
                    .c3(p != null ? p.getName() : "system")
                    .c4(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                    .c6("Y").status("Active").build());
            ok++;
        }
        if (ok == 0 && gagal.isEmpty()) {
            ra.addFlashAttribute("err", "Berkas wajib dipilih.");
        } else {
            if (ok > 0) {
                ra.addFlashAttribute("msg", ok + " berkas untuk \"" + slotLabels().get(slot) + "\" diunggah.");
            }
            if (!gagal.isEmpty()) {
                ra.addFlashAttribute("err", "Tidak terunggah: " + String.join("; ", gagal) + ".");
            }
        }
        return back;
    }

    /* ---------------- hapus satu berkas kelengkapan (revisi39-24sep) ---------------- */
    @PostMapping({"/qms/subk/row/{rowId}/file/{fileId}/delete"})
    public String deleteFile(@PathVariable Long rowId, @PathVariable Long fileId,
                             Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/qms/subk/row/" + rowId;
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin menghapus berkas."); return back; }
        BlimsMasterItem f = get(fileId, "QMS_SUBKFILE");
        /* berkas WAJIB milik baris ini: tanpa pemeriksaan itu sebuah id acak
           bisa menghapus lampiran baris mana pun */
        if (f == null || !rowId.equals(f.getParentId())) {
            ra.addFlashAttribute("err", "Berkas tidak ditemukan pada baris ini.");
            return back;
        }
        this.svc.deleteMaster(fileId);
        ra.addFlashAttribute("msg", "Berkas dihapus.");
        return back;
    }

    /* ---------------- alamat berurutan per tahun (revisi38-24sep butir 4) ---------------- */
    @GetMapping({"/qms/subk/{id}/baris/{no}"})
    public String barisKe(@PathVariable Long id, @PathVariable int no) {
        List<BlimsMasterItem> l = rows(id);
        if (no < 1 || no > l.size()) return "redirect:/qms/subk/" + id;
        return "redirect:/qms/subk/row/" + l.get(no - 1).getId();
    }

    @PostMapping({"/qms/subk/row/{rowId}/eval"})
    public String saveEval(@PathVariable Long rowId,
                           @RequestParam(required = false) String code,
                           @RequestParam(required = false) String date,
                           @RequestParam(required = false) String address,
                           @RequestParam(required = false) String scope,
                           @RequestParam Map<String, String> form,
                           @RequestParam(required = false) String madeName,
                           @RequestParam(required = false) String madeRole,
                           @RequestParam(required = false) String apprName,
                           @RequestParam(required = false) String apprRole,
                           @RequestParam(required = false) String notes,
                           Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/qms/subk/row/" + rowId;
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return back; }
        if (get(rowId, "QMS_SUBKROW") == null) return "redirect:/qms/p/subkontrak";
        List<String> s = new ArrayList<>();
        for (int i = 0; i < CRITERIA.length; i++) s.add(nz(form.get("s" + i)));
        int sum = 0;
        for (String v : s) {
            int n;
            try { n = Integer.parseInt(nz(v)); } catch (Exception e) { n = 0; }
            if (n < 1 || n > 5) { ra.addFlashAttribute("err", "Semua " + CRITERIA.length + " uraian penilaian wajib dinilai (1-5)."); return back; }
            sum += n;
        }
        BlimsMasterItem ev = eval(rowId);
        if (ev == null) ev = BlimsMasterItem.builder().module("QMS_SUBKEVAL").parentId(rowId).build();
        ev.setCode(nz(code)); ev.setC1(nz(date)); ev.setC2(String.join(",", s));
        ev.setC3(nz(address)); ev.setC4(nz(scope));
        ev.setC5(nz(madeName) + "|" + nz(madeRole)); ev.setC6(nz(apprName) + "|" + nz(apprRole));
        ev.setDescription(nz(notes));
        ev.setNum1(Math.round(sum * 10.0 / CRITERIA.length) / 10.0);
        ev.setStatus("Active");
        this.svc.save(ev);
        ra.addFlashAttribute("msg", "Vendor evaluation disimpan.");
        return back;
    }

    @GetMapping({"/qms/subk/row/{rowId}/print"})
    public String print(@PathVariable Long rowId, Model model) {
        BlimsMasterItem r = get(rowId, "QMS_SUBKROW");
        if (r == null) return "redirect:/qms/p/subkontrak";
        BlimsMasterItem ev = eval(rowId);
        if (ev == null) return "redirect:/qms/subk/row/" + rowId;
        String tgl = nz(ev.getC1());
        try {
            tgl = LocalDate.parse(tgl).format(DateTimeFormatter.ofPattern("d MMMM yyyy", new Locale("id", "ID")));
        } catch (Exception ignore) {}
        model.addAttribute("r", r);
        model.addAttribute("ev", ev);
        model.addAttribute("tgl", tgl);
        model.addAttribute("criteria", CRITERIA);
        model.addAttribute("scores", scores(ev.getC2()));
        model.addAttribute("made", split(ev.getC5()));
        model.addAttribute("approved", split(ev.getC6()));
        double avg = ev.getNum1() == null ? 0 : ev.getNum1();
        model.addAttribute("avg", String.format(new Locale("id", "ID"), "%.1f", avg));
        model.addAttribute("kategori", kategori(avg));
        return "blims/qms-subk-print";
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
}
