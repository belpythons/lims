package com.badak.laboratory.blims;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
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
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.Arrays;

/**
 * Module Laboratory Inventory — stok bahan, reagen, dan consumable.
 *
 * Module berdiri sendiri di /blims/inv, seperti QMS, MPS, dan Maintenance.
 * Kartunya di halaman Module Selection diaktifkan (sebelumnya "In Development").
 *
 * KEPUTUSAN RANCANGAN YANG PALING PENTING: <b>stok tidak pernah disimpan sebagai
 * angka yang bisa diedit bebas.</b> Stok selalu DIHITUNG dari transaksi
 * (masuk/keluar/penyesuaian/pembuangan). Kalau stok bisa diedit langsung, angka
 * di layar dan riwayatnya bisa berbeda tanpa ada jejak siapa mengubah apa — di
 * laboratorium itu tidak bisa dipertanggungjawabkan. Penyesuaian stok pun harus
 * lewat transaksi berjenis "Penyesuaian" sehingga tetap tercatat.
 *
 * TANPA tabel baru — memakai blims_master_item:
 *   INV_ITEM  : master bahan. code=kode, name=nama, c1=kategori, c2=satuan,
 *               c3=lokasi simpan, c4=pemasok, c5=CAS/spesifikasi,
 *               c6=penanggung jawab, num1=stok minimum, description=keterangan
 *   INV_BATCH : lot/batch. parentId=item, code=no lot, c1=tanggal terima,
 *               c2=tanggal kedaluwarsa, c3=no CoA, c4=diterima oleh,
 *               num1=jumlah diterima, description=catatan
 *   INV_TRX   : transaksi. parentId=item, c1=jenis, c2=tanggal, c3=id batch,
 *               c4=oleh, c5=keperluan/sampel terkait, num1=jumlah,
 *               description=catatan
 *   INV_FILE  : lampiran (MSDS, CoA). parentId=induk, code=jenis induk
 *               (ITEM/BATCH), c1=berkas tersimpan, name=berkas asli, c3=oleh,
 *               c4=waktu
 *
 * Semua daftar mulai KOSONG — data bahan milik laboratorium, tidak ada contoh
 * yang dibuat sendiri.
 */
@Controller
public class BlimsInvController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/inv/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    static final String M_ITEM = "INV_ITEM";
    static final String M_BATCH = "INV_BATCH";
    static final String M_TRX = "INV_TRX";
    static final String M_FILE = "INV_FILE";

    static final List<String> KATEGORI = Arrays.asList(
            "Reagen", "Bahan Kimia", "Gas", "Consumable", "Glassware", "Standar/CRM", "Lainnya");
    /** jenis transaksi; tandanya menentukan arah perubahan stok */
    static final List<String> TRX_JENIS = Arrays.asList("Masuk", "Keluar", "Penyesuaian", "Pembuangan");

    private static final DateTimeFormatter ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final BlimsService svc;

    public BlimsInvController(BlimsService svc) {
        this.svc = svc;
    }

    private boolean canWrite(Authentication auth) {
        if (auth == null) return false;
        return auth.getAuthorities().stream().anyMatch(a ->
                a.getAuthority().equals("ROLE_ADMIN")
                        || a.getAuthority().equals("ROLE_MANAGER")
                        || a.getAuthority().equals("ROLE_SUPERVISOR")
                        || a.getAuthority().equals("ROLE_REVIEWER"));
    }

    private void shell(Model model, Authentication auth, String active) {
        model.addAttribute("active", active);
        model.addAttribute("canWrite", canWrite(auth));
        model.addAttribute("kategori", KATEGORI);
        model.addAttribute("trxJenis", TRX_JENIS);
        model.addAttribute("hariIni", LocalDate.now().format(ISO));
    }

    /* ==================================================================
       pengambilan data
       ================================================================== */

    private List<BlimsMasterItem> items() {
        List<BlimsMasterItem> out = new ArrayList<>(this.svc.masters(M_ITEM));
        out.sort(Comparator.comparing(x -> nz(x.getCode()).toUpperCase(Locale.ROOT)));
        return out;
    }

    private List<BlimsMasterItem> anak(String module, Long itemId) {
        List<BlimsMasterItem> out = new ArrayList<>();
        for (BlimsMasterItem r : this.svc.masters(module)) {
            if (itemId != null && !itemId.equals(r.getParentId())) continue;
            out.add(r);
        }
        return out;
    }

    /** transaksi satu bahan, terbaru di atas */
    private List<BlimsMasterItem> trx(Long itemId) {
        List<BlimsMasterItem> out = anak(M_TRX, itemId);
        out.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC2())).reversed());
        return out;
    }

    /** batch satu bahan, yang kedaluwarsa paling dekat di atas (FEFO) */
    private List<BlimsMasterItem> batches(Long itemId) {
        List<BlimsMasterItem> out = anak(M_BATCH, itemId);
        out.sort(Comparator.comparing(x -> {
            String d = nz(x.getC2());
            return d.isEmpty() ? "9999-99-99" : d;
        }));
        return out;
    }

    private List<BlimsMasterItem> berkas(String jenis, Long indukId) {
        List<BlimsMasterItem> out = new ArrayList<>();
        for (BlimsMasterItem f : this.svc.masters(M_FILE)) {
            if (jenis != null && !jenis.equalsIgnoreCase(nz(f.getCode()))) continue;
            if (indukId != null && !indukId.equals(f.getParentId())) continue;
            out.add(f);
        }
        out.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC4())).reversed());
        return out;
    }

    /* ==================================================================
       perhitungan stok — SELALU dari transaksi, bukan angka tersimpan
       ================================================================== */

    /** arah perubahan stok untuk satu jenis transaksi */
    private static double arah(String jenis, Double jumlah) {
        double j = jumlah == null ? 0d : jumlah;
        String x = nz(jenis);
        if ("Masuk".equalsIgnoreCase(x)) return Math.abs(j);
        if ("Keluar".equalsIgnoreCase(x) || "Pembuangan".equalsIgnoreCase(x)) return -Math.abs(j);
        return j;   /* Penyesuaian: dipakai apa adanya, boleh negatif */
    }

    private double stok(Long itemId) {
        double s = 0d;
        for (BlimsMasterItem t : anak(M_TRX, itemId)) s += arah(t.getC1(), t.getNum1());
        return s;
    }

    /** sisa satu batch: jumlah diterima dikurangi yang keluar/dibuang dari batch itu */
    private double sisaBatch(BlimsMasterItem b) {
        double s = b.getNum1() == null ? 0d : b.getNum1();
        String bid = String.valueOf(b.getId());
        for (BlimsMasterItem t : anak(M_TRX, b.getParentId())) {
            if (!bid.equals(nz(t.getC3()))) continue;
            String j = nz(t.getC1());
            if ("Keluar".equalsIgnoreCase(j) || "Pembuangan".equalsIgnoreCase(j)) {
                s -= Math.abs(t.getNum1() == null ? 0d : t.getNum1());
            } else if ("Penyesuaian".equalsIgnoreCase(j)) {
                s += (t.getNum1() == null ? 0d : t.getNum1());
            }
        }
        return s;
    }

    /** status kedaluwarsa dengan kata-kata yang informatif */
    static Map<String, Object> tempo(String tanggal) {
        Map<String, Object> u = new LinkedHashMap<>();
        LocalDate d = tgl(tanggal);
        u.put("tanggal", nz(tanggal));
        if (d == null) {
            u.put("kelas", "belum"); u.put("sisa", null);
            u.put("label", "Tanpa tanggal kedaluwarsa");
            return u;
        }
        long sisa = ChronoUnit.DAYS.between(LocalDate.now(), d);
        u.put("sisa", sisa);
        if (sisa < 0)        { u.put("kelas", "over");   u.put("label", "Kedaluwarsa " + (-sisa) + " hari"); }
        else if (sisa == 0)  { u.put("kelas", "kritis"); u.put("label", "Kedaluwarsa hari ini"); }
        else if (sisa <= 30) { u.put("kelas", "kritis"); u.put("label", sisa + " hari lagi"); }
        else if (sisa <= 90) { u.put("kelas", "segera"); u.put("label", sisa + " hari lagi"); }
        else                 { u.put("kelas", "aman");   u.put("label", sisa + " hari lagi"); }
        return u;
    }

    /** rangkuman satu bahan: stok, status minimum, batch, kedaluwarsa terdekat */
    private Map<String, Object> ringkas(BlimsMasterItem it) {
        Map<String, Object> m = new LinkedHashMap<>();
        double s = stok(it.getId());
        double min = it.getNum1() == null ? 0d : it.getNum1();
        m.put("id", it.getId());
        m.put("kode", nz(it.getCode()));
        m.put("nama", nz(it.getName()));
        m.put("kategori", nz(it.getC1()));
        m.put("satuan", nz(it.getC2()));
        m.put("lokasi", nz(it.getC3()));
        m.put("pemasok", nz(it.getC4()));
        m.put("spesifikasi", nz(it.getC5()));
        m.put("pic", nz(it.getC6()));
        m.put("ket", nz(it.getDescription()));
        m.put("stok", fmt(s));
        m.put("stokNum", s);
        m.put("min", fmt(min));
        m.put("minNum", min);
        m.put("adaMin", min > 0d);
        m.put("habis", s <= 0d);
        m.put("dibawahMin", min > 0d && s < min);
        m.put("statusStok", s <= 0d ? "Habis" : (min > 0d && s < min ? "Di bawah minimum" : "Cukup"));

        List<BlimsMasterItem> bs = batches(it.getId());
        m.put("jumlahBatch", bs.size());
        BlimsMasterItem terdekat = null;
        for (BlimsMasterItem b : bs) {
            if (sisaBatch(b) <= 0d) continue;          /* batch kosong tidak diingatkan */
            if (tgl(nz(b.getC2())) == null) continue;
            terdekat = b;
            break;                                     /* sudah urut FEFO */
        }
        m.put("tempo", tempo(terdekat == null ? "" : nz(terdekat.getC2())));
        m.put("lotTerdekat", terdekat == null ? "" : nz(terdekat.getCode()));
        m.put("trxJumlah", anak(M_TRX, it.getId()).size());
        return m;
    }

    /* ==================================================================
       dashboard
       ================================================================== */
    @GetMapping({"/blims/inv", "/blims/inv/"})
    public String dashboard(Model model, Authentication auth, Principal p) {
        shell(model, auth, "dashboard");
        model.addAttribute("displayName", p != null ? p.getName() : "Pengguna");

        List<Map<String, Object>> rows = new ArrayList<>();
        for (BlimsMasterItem it : items()) rows.add(ringkas(it));

        int habis = 0, dibawah = 0, cukup = 0, tanpaMin = 0;
        int kedaluwarsa = 0, segera = 0;
        for (Map<String, Object> r : rows) {
            if (Boolean.TRUE.equals(r.get("habis"))) habis++;
            else if (Boolean.TRUE.equals(r.get("dibawahMin"))) dibawah++;
            else cukup++;
            if (!Boolean.TRUE.equals(r.get("adaMin"))) tanpaMin++;
            String k = String.valueOf(((Map<?, ?>) r.get("tempo")).get("kelas"));
            if ("over".equals(k)) kedaluwarsa++;
            else if ("kritis".equals(k) || "segera".equals(k)) segera++;
        }
        Map<String, Object> k = new LinkedHashMap<>();
        k.put("bahan", rows.size());
        k.put("habis", habis);
        k.put("dibawah", dibawah);
        k.put("cukup", cukup);
        k.put("tanpaMin", tanpaMin);
        k.put("kedaluwarsa", kedaluwarsa);
        k.put("segera", segera);
        model.addAttribute("k", k);

        /* pengingat: yang habis / di bawah minimum / kedaluwarsa / segera kedaluwarsa */
        List<Map<String, Object>> ingat = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            String kls = String.valueOf(((Map<?, ?>) r.get("tempo")).get("kelas"));
            boolean stokMasalah = Boolean.TRUE.equals(r.get("habis")) || Boolean.TRUE.equals(r.get("dibawahMin"));
            boolean tempoMasalah = "over".equals(kls) || "kritis".equals(kls) || "segera".equals(kls);
            if (!stokMasalah && !tempoMasalah) continue;
            Map<String, Object> m = new LinkedHashMap<>(r);
            m.put("urut", Boolean.TRUE.equals(r.get("habis")) ? 0
                    : ("over".equals(kls) ? 1
                    : (Boolean.TRUE.equals(r.get("dibawahMin")) ? 2 : 3)));
            ingat.add(m);
        }
        ingat.sort(Comparator.comparingInt(x -> (Integer) x.get("urut")));
        model.addAttribute("ingat", ingat);

        /* transaksi terakhir */
        List<BlimsMasterItem> semuaTrx = new ArrayList<>(this.svc.masters(M_TRX));
        semuaTrx.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC2())).reversed());
        List<Map<String, Object>> trxBaru = new ArrayList<>();
        for (BlimsMasterItem t : semuaTrx) {
            if (trxBaru.size() >= 10) break;
            trxBaru.add(barisTrx(t));
        }
        model.addAttribute("trxBaru", trxBaru);
        return "blims/inv-dashboard";
    }

    private Map<String, Object> barisTrx(BlimsMasterItem t) {
        BlimsMasterItem it = t.getParentId() == null ? null : this.svc.master(t.getParentId());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("itemId", t.getParentId());
        m.put("kode", it == null ? "-" : nz(it.getCode()));
        m.put("nama", it == null ? "(bahan terhapus)" : nz(it.getName()));
        m.put("satuan", it == null ? "" : nz(it.getC2()));
        m.put("jenis", nz(t.getC1()));
        m.put("tanggal", nz(t.getC2()));
        m.put("oleh", nz(t.getC4()));
        m.put("keperluan", nz(t.getC5()));
        m.put("ket", nz(t.getDescription()));
        double j = t.getNum1() == null ? 0d : t.getNum1();
        m.put("jumlah", fmt(Math.abs(j)));
        m.put("efek", fmt(arah(t.getC1(), j)));
        m.put("naik", arah(t.getC1(), j) >= 0d);
        String bid = nz(t.getC3());
        String lot = "";
        if (!bid.isEmpty()) {
            try {
                BlimsMasterItem b = this.svc.master(Long.valueOf(bid));
                if (b != null && M_BATCH.equals(b.getModule())) lot = nz(b.getCode());
            } catch (NumberFormatException ignored) { }
        }
        m.put("lot", lot);
        return m;
    }

    /* ==================================================================
       master bahan
       ================================================================== */
    @GetMapping({"/blims/inv/item"})
    public String itemList(@RequestParam(required = false) String q,
                           @RequestParam(required = false) String kat,
                           @RequestParam(required = false) String saring,
                           @RequestParam(required = false) Long edit,
                           Model model, Authentication auth) {
        shell(model, auth, "item");
        String cari = nz(q).toLowerCase(Locale.ROOT);
        List<Map<String, Object>> rows = new ArrayList<>();
        BlimsMasterItem sedangEdit = null;
        int total = 0;
        for (BlimsMasterItem it : items()) {
            total++;
            if (edit != null && edit.equals(it.getId())) sedangEdit = it;
            Map<String, Object> r = ringkas(it);
            if (!nz(kat).isEmpty() && !nz(kat).equalsIgnoreCase(nz(it.getC1()))) continue;
            if ("habis".equals(nz(saring)) && !Boolean.TRUE.equals(r.get("habis"))) continue;
            if ("dibawah".equals(nz(saring)) && !Boolean.TRUE.equals(r.get("dibawahMin"))) continue;
            if (!cari.isEmpty()
                    && !nz(it.getCode()).toLowerCase(Locale.ROOT).contains(cari)
                    && !nz(it.getName()).toLowerCase(Locale.ROOT).contains(cari)
                    && !nz(it.getC5()).toLowerCase(Locale.ROOT).contains(cari)) continue;
            rows.add(r);
        }
        model.addAttribute("rows", rows);
        model.addAttribute("q", nz(q));
        model.addAttribute("kat", nz(kat));
        model.addAttribute("saring", nz(saring));
        model.addAttribute("total", total);
        model.addAttribute("edit", sedangEdit);
        return "blims/inv-item";
    }

    @GetMapping({"/blims/inv/item/{id}"})
    public String itemDetail(@PathVariable Long id, Model model, Authentication auth) {
        BlimsMasterItem it = this.svc.master(id);
        if (it == null || !M_ITEM.equals(it.getModule())) return "redirect:/blims/inv/item";
        shell(model, auth, "item");
        model.addAttribute("it", ringkas(it));
        model.addAttribute("berkasItem", berkas("ITEM", id));

        List<Map<String, Object>> bs = new ArrayList<>();
        for (BlimsMasterItem b : batches(id)) {
            Map<String, Object> m = new LinkedHashMap<>();
            double sisa = sisaBatch(b);
            m.put("id", b.getId());
            m.put("lot", nz(b.getCode()));
            m.put("terima", nz(b.getC1()));
            m.put("kedaluwarsa", nz(b.getC2()));
            m.put("coa", nz(b.getC3()));
            m.put("diterimaOleh", nz(b.getC4()));
            m.put("masuk", fmt(b.getNum1() == null ? 0d : b.getNum1()));
            m.put("sisa", fmt(sisa));
            m.put("kosong", sisa <= 0d);
            m.put("ket", nz(b.getDescription()));
            m.put("tempo", tempo(nz(b.getC2())));
            m.put("berkas", berkas("BATCH", b.getId()));
            bs.add(m);
        }
        model.addAttribute("batches", bs);

        List<Map<String, Object>> ts = new ArrayList<>();
        for (BlimsMasterItem t : trx(id)) ts.add(barisTrx(t));
        model.addAttribute("trxs", ts);
        return "blims/inv-item-detail";
    }

    @PostMapping({"/blims/inv/item/save"})
    public String itemSave(@RequestParam(required = false) Long id,
                           @RequestParam String kode,
                           @RequestParam(required = false) String nama,
                           @RequestParam(required = false) String kat,
                           @RequestParam(required = false) String satuan,
                           @RequestParam(required = false) String lokasi,
                           @RequestParam(required = false) String pemasok,
                           @RequestParam(required = false) String spesifikasi,
                           @RequestParam(required = false) String pic,
                           @RequestParam(required = false) String stokMin,
                           @RequestParam(required = false) String ket,
                           Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/blims/inv/item";
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return back; }
        if (nz(kode).isEmpty()) { ra.addFlashAttribute("err", "Kode bahan wajib diisi."); return back; }
        BlimsMasterItem it;
        if (id != null) {
            it = this.svc.master(id);
            if (it == null || !M_ITEM.equals(it.getModule())) {
                ra.addFlashAttribute("err", "Bahan tidak ditemukan."); return back;
            }
        } else {
            for (BlimsMasterItem x : items())
                if (nz(kode).equalsIgnoreCase(nz(x.getCode()))) {
                    ra.addFlashAttribute("err", "Kode bahan " + nz(kode) + " sudah terdaftar.");
                    return back;
                }
            it = BlimsMasterItem.builder().module(M_ITEM).status("Active").build();
        }
        it.setCode(nz(kode));
        it.setName(nz(nama));
        it.setC1(nz(kat));
        it.setC2(nz(satuan));
        it.setC3(nz(lokasi));
        it.setC4(nz(pemasok));
        it.setC5(nz(spesifikasi));
        it.setC6(nz(pic));
        it.setNum1(angka(stokMin));
        it.setDescription(nz(ket));
        BlimsMasterItem simpan = this.svc.save(it);
        ra.addFlashAttribute("msg", id != null
                ? "Bahan " + nz(kode) + " diperbarui."
                : "Bahan " + nz(kode) + " ditambahkan. Stoknya masih 0 — catat transaksi Masuk.");
        return id == null && simpan != null ? "redirect:/blims/inv/item/" + simpan.getId() : back;
    }

    @PostMapping({"/blims/inv/item/{id}/delete"})
    public String itemDelete(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/blims/inv/item";
        BlimsMasterItem it = this.svc.master(id);
        if (it == null || !M_ITEM.equals(it.getModule())) return back;
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return back; }
        for (BlimsMasterItem b : batches(id)) { hapusBerkas("BATCH", b.getId()); this.svc.deleteMaster(b.getId()); }
        for (BlimsMasterItem t : anak(M_TRX, id)) this.svc.deleteMaster(t.getId());
        hapusBerkas("ITEM", id);
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Bahan " + nz(it.getCode()) + " beserta batch dan transaksinya dihapus.");
        return back;
    }

    private void hapusBerkas(String jenis, Long indukId) {
        for (BlimsMasterItem f : berkas(jenis, indukId)) this.svc.deleteMaster(f.getId());
    }

    /* ==================================================================
       batch / lot penerimaan
       ================================================================== */
    @GetMapping({"/blims/inv/stock"})
    public String stock(@RequestParam(required = false) String kelas, Model model, Authentication auth) {
        shell(model, auth, "stock");
        List<Map<String, Object>> rows = new ArrayList<>();
        int over = 0, kritis = 0, segera = 0, aman = 0, kosong = 0;
        for (BlimsMasterItem it : items()) {
            for (BlimsMasterItem b : batches(it.getId())) {
                double sisa = sisaBatch(b);
                Map<String, Object> tp = tempo(nz(b.getC2()));
                String kls = String.valueOf(tp.get("kelas"));
                if (sisa <= 0d) kosong++;
                else if ("over".equals(kls)) over++;
                else if ("kritis".equals(kls)) kritis++;
                else if ("segera".equals(kls)) segera++;
                else aman++;
                if (!nz(kelas).isEmpty()) {
                    if ("kosong".equals(nz(kelas))) { if (sisa > 0d) continue; }
                    else if (sisa <= 0d || !nz(kelas).equals(kls)) continue;
                }
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("itemId", it.getId());
                m.put("kode", nz(it.getCode()));
                m.put("nama", nz(it.getName()));
                m.put("satuan", nz(it.getC2()));
                m.put("lokasi", nz(it.getC3()));
                m.put("lot", nz(b.getCode()));
                m.put("terima", nz(b.getC1()));
                m.put("masuk", fmt(b.getNum1() == null ? 0d : b.getNum1()));
                m.put("sisa", fmt(sisa));
                m.put("kosong", sisa <= 0d);
                m.put("coa", nz(b.getC3()));
                m.put("tempo", tp);
                rows.add(m);
            }
        }
        model.addAttribute("rows", rows);
        model.addAttribute("kelas", nz(kelas));
        model.addAttribute("sOver", over);
        model.addAttribute("sKritis", kritis);
        model.addAttribute("sSegera", segera);
        model.addAttribute("sAman", aman);
        model.addAttribute("sKosong", kosong);
        model.addAttribute("items", items());
        return "blims/inv-stock";
    }

    @PostMapping({"/blims/inv/batch/save"})
    public String batchSave(@RequestParam(required = false) Long id,
                            @RequestParam Long itemId,
                            @RequestParam(required = false) String lot,
                            @RequestParam(required = false) String terima,
                            @RequestParam(required = false) String kedaluwarsa,
                            @RequestParam(required = false) String coa,
                            @RequestParam(required = false) String jumlah,
                            @RequestParam(required = false) String ket,
                            @RequestParam(required = false) String back,
                            Principal p, Authentication auth, RedirectAttributes ra) {
        String backUrl = kembali(back, itemId, "/blims/inv/stock");
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        BlimsMasterItem it = this.svc.master(itemId);
        if (it == null || !M_ITEM.equals(it.getModule())) {
            ra.addFlashAttribute("err", "Bahan tidak ditemukan."); return backUrl;
        }
        Double jml = angka(jumlah);
        if (id == null && (jml == null || jml <= 0d)) {
            ra.addFlashAttribute("err", "Jumlah diterima harus lebih dari 0.");
            return backUrl;
        }
        BlimsMasterItem b;
        boolean isNew = id == null;
        if (isNew) {
            b = BlimsMasterItem.builder().module(M_BATCH).status("Active").build();
        } else {
            b = this.svc.master(id);
            if (b == null || !M_BATCH.equals(b.getModule())) {
                ra.addFlashAttribute("err", "Batch tidak ditemukan."); return backUrl;
            }
        }
        b.setParentId(itemId);
        b.setCode(nz(lot));
        b.setC1(nz(terima).isEmpty() ? LocalDate.now().format(ISO) : nz(terima));
        b.setC2(nz(kedaluwarsa));
        b.setC3(nz(coa));
        b.setC4(p != null ? p.getName() : "");
        if (jml != null) b.setNum1(jml);
        b.setDescription(nz(ket));
        BlimsMasterItem simpan = this.svc.save(b);

        /* Batch baru otomatis mencatat transaksi Masuk sejumlah yang diterima.
           Ini penting: stok dihitung dari transaksi, jadi kalau penerimaan tidak
           ikut jadi transaksi, batch-nya ada tapi stoknya tetap nol. */
        if (isNew && simpan != null) {
            this.svc.save(BlimsMasterItem.builder()
                    .module(M_TRX).parentId(itemId)
                    .c1("Masuk").c2(nz(b.getC1()))
                    .c3(String.valueOf(simpan.getId()))
                    .c4(p != null ? p.getName() : "")
                    .c5("Penerimaan batch " + nz(lot))
                    .num1(jml)
                    .description("Dicatat otomatis dari penerimaan batch.")
                    .status("Active").build());
        }
        ra.addFlashAttribute("msg", isNew
                ? "Penerimaan batch " + nz(lot) + " dicatat (" + fmt(jml == null ? 0d : jml)
                  + " " + nz(it.getC2()) + ") beserta transaksi Masuk-nya."
                : "Batch " + nz(lot) + " diperbarui.");
        return backUrl;
    }

    @PostMapping({"/blims/inv/batch/{id}/delete"})
    public String batchDelete(@PathVariable Long id, @RequestParam(required = false) String back,
                              Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem b = this.svc.master(id);
        if (b == null || !M_BATCH.equals(b.getModule())) return "redirect:/blims/inv/stock";
        String backUrl = kembali(back, b.getParentId(), "/blims/inv/stock");
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        /* transaksi yang menunjuk batch ini ikut dihapus supaya stok tetap konsisten */
        int ikut = 0;
        String bid = String.valueOf(id);
        for (BlimsMasterItem t : anak(M_TRX, b.getParentId())) {
            if (bid.equals(nz(t.getC3()))) { this.svc.deleteMaster(t.getId()); ikut++; }
        }
        hapusBerkas("BATCH", id);
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Batch " + nz(b.getCode()) + " dihapus beserta "
                + ikut + " transaksi yang terkait, supaya stoknya tetap konsisten.");
        return backUrl;
    }

    /* ==================================================================
       transaksi
       ================================================================== */
    @GetMapping({"/blims/inv/trx"})
    public String trxList(@RequestParam(required = false) String q,
                          @RequestParam(required = false) String jenis,
                          Model model, Authentication auth) {
        shell(model, auth, "trx");
        String cari = nz(q).toLowerCase(Locale.ROOT);
        List<BlimsMasterItem> semua = new ArrayList<>(this.svc.masters(M_TRX));
        semua.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC2())).reversed());
        List<Map<String, Object>> rows = new ArrayList<>();
        Map<String, Integer> perJenis = new LinkedHashMap<>();
        for (String j : TRX_JENIS) perJenis.put(j, 0);
        for (BlimsMasterItem t : semua) {
            Map<String, Object> m = barisTrx(t);
            perJenis.merge(String.valueOf(m.get("jenis")), 1, Integer::sum);
            if (!nz(jenis).isEmpty() && !nz(jenis).equalsIgnoreCase(String.valueOf(m.get("jenis")))) continue;
            if (!cari.isEmpty()
                    && !String.valueOf(m.get("kode")).toLowerCase(Locale.ROOT).contains(cari)
                    && !String.valueOf(m.get("nama")).toLowerCase(Locale.ROOT).contains(cari)
                    && !String.valueOf(m.get("keperluan")).toLowerCase(Locale.ROOT).contains(cari)
                    && !String.valueOf(m.get("oleh")).toLowerCase(Locale.ROOT).contains(cari)) continue;
            rows.add(m);
        }
        model.addAttribute("rows", rows);
        model.addAttribute("q", nz(q));
        model.addAttribute("jenis", nz(jenis));
        model.addAttribute("perJenis", perJenis);
        model.addAttribute("items", items());
        return "blims/inv-trx";
    }

    @PostMapping({"/blims/inv/trx/save"})
    public String trxSave(@RequestParam Long itemId,
                          @RequestParam String jenis,
                          @RequestParam String jumlah,
                          @RequestParam(required = false) String tanggal,
                          @RequestParam(required = false) Long batchId,
                          @RequestParam(required = false) String keperluan,
                          @RequestParam(required = false) String ket,
                          @RequestParam(required = false) String back,
                          Principal p, Authentication auth, RedirectAttributes ra) {
        String backUrl = kembali(back, itemId, "/blims/inv/trx");
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        BlimsMasterItem it = this.svc.master(itemId);
        if (it == null || !M_ITEM.equals(it.getModule())) {
            ra.addFlashAttribute("err", "Bahan tidak ditemukan."); return backUrl;
        }
        if (!TRX_JENIS.contains(nz(jenis))) {
            ra.addFlashAttribute("err", "Jenis transaksi tidak dikenal."); return backUrl;
        }
        Double jml = angka(jumlah);
        if (jml == null || jml == 0d) {
            ra.addFlashAttribute("err", "Jumlah wajib diisi dan tidak boleh 0.");
            return backUrl;
        }
        if (!"Penyesuaian".equalsIgnoreCase(nz(jenis)) && jml < 0d) {
            ra.addFlashAttribute("err", "Jumlah negatif hanya boleh untuk jenis Penyesuaian.");
            return backUrl;
        }
        /* pengeluaran tidak boleh melebihi stok yang ada — supaya stok tidak minus */
        double sekarang = stok(itemId);
        double efek = arah(jenis, jml);
        if (efek < 0d && Math.abs(efek) > sekarang) {
            ra.addFlashAttribute("err", "Stok " + nz(it.getCode()) + " hanya " + fmt(sekarang) + " "
                    + nz(it.getC2()) + ", tidak bisa mengeluarkan " + fmt(Math.abs(efek))
                    + ". Kalau memang selisih fisik, pakai jenis Penyesuaian dengan catatan.");
            return backUrl;
        }
        this.svc.save(BlimsMasterItem.builder()
                .module(M_TRX).parentId(itemId)
                .c1(nz(jenis))
                .c2(nz(tanggal).isEmpty() ? LocalDate.now().format(ISO) : nz(tanggal))
                .c3(batchId == null ? "" : String.valueOf(batchId))
                .c4(p != null ? p.getName() : "")
                .c5(nz(keperluan))
                .num1(jml)
                .description(nz(ket))
                .status("Active").build());
        ra.addFlashAttribute("msg", nz(jenis) + " " + fmt(Math.abs(jml)) + " " + nz(it.getC2())
                + " untuk " + nz(it.getCode()) + " dicatat. Stok sekarang "
                + fmt(stok(itemId)) + " " + nz(it.getC2()) + ".");
        return backUrl;
    }

    @PostMapping({"/blims/inv/trx/{id}/delete"})
    public String trxDelete(@PathVariable Long id, @RequestParam(required = false) String back,
                            Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem t = this.svc.master(id);
        if (t == null || !M_TRX.equals(t.getModule())) return "redirect:/blims/inv/trx";
        String backUrl = kembali(back, t.getParentId(), "/blims/inv/trx");
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Transaksi dihapus; stok dihitung ulang dari transaksi yang tersisa.");
        return backUrl;
    }

    /* ==================================================================
       berkas (MSDS / CoA)
       ================================================================== */
    @PostMapping({"/blims/inv/{jenis}/{id}/file"})
    public String fileUpload(@PathVariable String jenis, @PathVariable Long id,
                             @RequestParam("file") MultipartFile file,
                             @RequestParam(required = false) String back,
                             Principal p, Authentication auth, RedirectAttributes ra) {
        String j = nz(jenis).toUpperCase(Locale.ROOT);
        String module = "ITEM".equals(j) ? M_ITEM : ("BATCH".equals(j) ? M_BATCH : null);
        if (module == null) return "redirect:/blims/inv";
        BlimsMasterItem induk = this.svc.master(id);
        if (induk == null || !module.equals(induk.getModule())) return "redirect:/blims/inv";
        Long itemId = "ITEM".equals(j) ? id : induk.getParentId();
        String backUrl = kembali(back, itemId, "/blims/inv/item");
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        String stored = simpan(file, "inv-" + j.toLowerCase(Locale.ROOT), ra);
        if (stored == null) return backUrl;
        this.svc.save(BlimsMasterItem.builder()
                .module(M_FILE).parentId(id).code(j)
                .name(file.getOriginalFilename()).c1(stored)
                .c3(p != null ? p.getName() : "system")
                .c4(LocalDateTime.now().format(STAMP))
                .status("Active").build());
        ra.addFlashAttribute("msg", "Berkas diunggah.");
        return backUrl;
    }

    @PostMapping({"/blims/inv/file/{id}/delete"})
    public String fileDelete(@PathVariable Long id, @RequestParam(required = false) String back,
                             Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem f = this.svc.master(id);
        if (f == null || !M_FILE.equals(f.getModule())) return "redirect:/blims/inv";
        Long itemId = null;
        BlimsMasterItem induk = f.getParentId() == null ? null : this.svc.master(f.getParentId());
        if (induk != null) itemId = "ITEM".equalsIgnoreCase(nz(f.getCode())) ? induk.getId() : induk.getParentId();
        String backUrl = kembali(back, itemId, "/blims/inv/item");
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Berkas dihapus.");
        return backUrl;
    }

    /** penyajian berkas module ini — foldernya terpisah dari QMS dan Maintenance */
    @GetMapping({"/blims/inv/file/{id}"})
    public ResponseEntity<?> fileServe(@PathVariable Long id,
                                       @RequestParam(required = false, defaultValue = "false") boolean download,
                                       Authentication auth) {
        if (auth == null) return ResponseEntity.status(401).build();
        BlimsMasterItem f = this.svc.master(id);
        if (f == null || !M_FILE.equals(f.getModule())) return ResponseEntity.notFound().build();
        Path p = Paths.get(DIR).resolve(nz(f.getC1())).normalize();
        if (!p.startsWith(Paths.get(DIR).normalize()) || !Files.exists(p)) return ResponseEntity.notFound().build();
        String fn = nz(f.getName()).isEmpty() ? p.getFileName().toString() : nz(f.getName());
        MediaType mt = fn.toLowerCase(Locale.ROOT).endsWith(".pdf")
                ? MediaType.APPLICATION_PDF : MediaType.APPLICATION_OCTET_STREAM;
        String disp = (download ? "attachment" : "inline") + "; filename=\"" + fn.replace("\"", "") + "\"";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disp)
                .contentType(mt)
                .body(new FileSystemResource(p.toFile()));
    }

    /* ==================================================================
       util
       ================================================================== */

    private static String kembali(String back, Long itemId, String daftar) {
        if ("item".equalsIgnoreCase(nz(back)) && itemId != null)
            return "redirect:/blims/inv/item/" + itemId;
        return "redirect:" + daftar;
    }

    /** terima koma maupun titik sebagai pemisah desimal; null kalau tidak terbaca */
    static Double angka(String s) {
        String v = nz(s).replace(",", ".");
        if (v.isEmpty()) return null;
        try { return Double.valueOf(v); } catch (NumberFormatException e) { return null; }
    }

    /** tampilkan angka tanpa ekor desimal yang tidak perlu */
    static String fmt(double d) {
        if (d == Math.rint(d) && !Double.isInfinite(d)) return String.valueOf((long) d);
        return String.valueOf(Math.round(d * 1000d) / 1000d);
    }

    static LocalDate tgl(String s) {
        String v = nz(s);
        if (v.isEmpty()) return null;
        try {
            if (v.length() >= 10 && v.charAt(4) == '-') return LocalDate.parse(v.substring(0, 10));
            if (v.contains("/")) {
                String[] b = v.split("/");
                if (b.length == 3) return LocalDate.of(Integer.parseInt(b[2].trim()),
                        Integer.parseInt(b[1].trim()), Integer.parseInt(b[0].trim()));
            }
        } catch (RuntimeException e) { return null; }
        return null;
    }

    private static String simpan(MultipartFile file, String prefix, RedirectAttributes ra) {
        if (file == null || file.isEmpty()) { ra.addFlashAttribute("err", "Berkas wajib dipilih."); return null; }
        if (file.getSize() > MAX_BYTES) { ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB."); return null; }
        String orig = file.getOriginalFilename();
        String fn = orig == null ? "" : orig.toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".docx") || fn.endsWith(".xlsx")
                || fn.endsWith(".doc") || fn.endsWith(".xls")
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

    private static String nz(String s) { return s == null ? "" : s.trim(); }
}
