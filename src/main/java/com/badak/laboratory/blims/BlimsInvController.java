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
import com.badak.laboratory.service.BarcodeService;
import com.badak.laboratory.service.ai.LabAssistantService;

/**
 * Module Laboratory Inventory - stok bahan, reagen, dan consumable.
 *
 * Module berdiri sendiri di /blims/inv, seperti QMS, MPS, dan Maintenance.
 * Kartunya di halaman Module Selection diaktifkan (sebelumnya "In Development").
 *
 * KEPUTUSAN RANCANGAN YANG PALING PENTING: <b>stok tidak pernah disimpan sebagai
 * angka yang bisa diedit bebas.</b> Stok selalu DIHITUNG dari transaksi
 * (masuk/keluar/penyesuaian/pembuangan). Kalau stok bisa diedit langsung, angka
 * di layar dan riwayatnya bisa berbeda tanpa ada jejak siapa mengubah apa - di
 * laboratorium itu tidak bisa dipertanggungjawabkan. Penyesuaian stok pun harus
 * lewat transaksi berjenis "Penyesuaian" sehingga tetap tercatat.
 *
 * TANPA tabel baru - memakai blims_master_item:
 *   INV_ITEM  : master bahan. code=kode, name=nama, c1=kategori, c2=satuan,
 *               c3=lokasi simpan, c4=merk (pemasok/vendor ada di batch c5), c5=spesifikasi,
 *               c6=penanggung jawab, num1=stok minimum, description=keterangan
 *   INV_BATCH : lot/batch. parentId=item, code=no lot, c1=tanggal terima,
 *               c2=tanggal kedaluwarsa, c3=no CoA, c4=diterima oleh,
 *               num1=jumlah diterima, description=catatan
 *               unit-rfid-30sep: sejak 30-09-2026 SETIAP baris INV_BATCH = SATU
 *               barang fisik ber-chip RFID: num1=1, c7=EPC chip, status
 *               "Habis" bila sudah dihabiskan. Stock In memindai N chip -> N
 *               baris; Stock Out memindai chip -> trx Keluar 1 untuk unit itu +
 *               (self-service-30sep: gerbang RFID dihapus, izin gerbang tak
 *               dibuat lagi). Perhitungan stok/FEFO lama tetap
 *               berlaku apa adanya (stok = jumlah unit yang masih di rak).
 *   INV_TRX   : transaksi. parentId=item, c1=jenis, c2=tanggal, c3=id batch,
 *               c4=oleh, c5=keperluan/sampel terkait, num1=jumlah,
 *               description=catatan
 *   INV_FILE  : lampiran (MSDS, CoA). parentId=induk, code=jenis induk
 *               (ITEM/BATCH), c1=berkas tersimpan, name=berkas asli, c3=oleh,
 *               c4=waktu
 *
 * Semua daftar mulai KOSONG - data bahan milik laboratorium, tidak ada contoh
 * yang dibuat sendiri.
 */
@Controller
public class BlimsInvController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/inv/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    public static final String M_ITEM = "INV_ITEM";
    public static final String M_BATCH = "INV_BATCH";
    public static final String M_TRX = "INV_TRX";
    public static final String M_FILE = "INV_FILE";
    public static final String M_RAK = "INV_RAK";
    public static final String M_SUPPLIER = "INV_SUPPLIER";

    static final List<String> KATEGORI = Arrays.asList(
            "Reagen", "Bahan Kimia", "Gas", "Consumable", "Glassware", "Standar/CRM",
            /* kategori dari LIMS lama (8090) supaya data hasil impor tetap bisa diedit */
            "Bahan Referensi", "Alat Keselamatan", "Kertas Saring & Filter", "Lainnya");
    /** jenis transaksi; tandanya menentukan arah perubahan stok */
    static final List<String> TRX_JENIS = Arrays.asList("Masuk", "Keluar", "Penyesuaian", "Pembuangan", "Rusak");

    private static final DateTimeFormatter ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final BlimsService svc;
    private final BarcodeService barcodeSvc;
    private final LabAssistantService chatBotSvc;
    private final BlimsRfidService rfidSvc;

    public BlimsInvController(BlimsService svc, BarcodeService barcodeSvc, LabAssistantService chatBotSvc,
                              BlimsRfidService rfidSvc) {
        this.svc = svc;
        this.barcodeSvc = barcodeSvc;
        this.chatBotSvc = chatBotSvc;
        this.rfidSvc = rfidSvc;
    }

    /**
     * gerbang-stockout-29sep: Stock Out (jenis "Keluar") yang tercatat di sistem
     * otomatis mengizinkan kemasan bertag RFID milik bahan itu lewat gerbang.
     * Barang yang lewat gerbang TANPA transaksi ini tidak punya izin -> alarm.
     * Kegagalan di sini tidak boleh membatalkan transaksi stok (sudah tersimpan);
     * akibatnya paling jauh gerbang membunyikan alarm, yaitu arah yang aman.
     *
     * @return kalimat tambahan untuk pesan sukses, atau "" bila tak ada tag
     */
    private String izinkanDiGerbang(BlimsMasterItem it, String jenis, double jml, String pembawa,
                                    String keperluan, Principal p) {
        if (!"Keluar".equalsIgnoreCase(nz(jenis))) return "";
        if (true) return "";   /* self-service-30sep: gerbang RFID dihapus -> tidak ada izin gerbang */
        try {
            String oleh = p != null ? p.getName() : "sistem";
            int n = this.rfidSvc.otorisasiKeluarStok(it.getId(), Math.abs(jml), pembawa,
                    "Stock Out " + nz(it.getCode()) + (nz(keperluan).isEmpty() ? "" : " - " + nz(keperluan)), oleh);
            return n > 0 ? " Gerbang RFID: " + n + " kemasan bertag diizinkan keluar." : "";
        } catch (Exception ex) {
            return " (Peringatan: izin gerbang RFID gagal dibuat - kemasan bertag akan membunyikan alarm.)";
        }
    }

    boolean canWrite(Authentication auth) {
        if (auth == null) return false;
        return auth.getAuthorities().stream().anyMatch(a ->
                a.getAuthority().equals("ROLE_ADMIN")
                        || a.getAuthority().equals("ROLE_MANAGER")
                        || a.getAuthority().equals("ROLE_SUPERVISOR")
                        || a.getAuthority().equals("ROLE_REVIEWER"));
    }

    void shell(Model model, Authentication auth, String active) {
        model.addAttribute("active", active);
        model.addAttribute("canWrite", canWrite(auth));
        model.addAttribute("kategori", KATEGORI);
        model.addAttribute("trxJenis", TRX_JENIS);
        model.addAttribute("hariIni", LocalDate.now().format(ISO));
    }

    /* ==================================================================
       pengambilan data
       ================================================================== */

    List<BlimsMasterItem> items() {
        List<BlimsMasterItem> out = new ArrayList<>(this.svc.masters(M_ITEM));
        out.sort(Comparator.comparing(x -> nz(x.getCode()).toUpperCase(Locale.ROOT)));
        return out;
    }

    /** cari bahan lewat kode/barcode yang dipindai; kode bahan DIPAKAI LANGSUNG sebagai barcode */
    BlimsMasterItem cariByKode(String kode) {
        String k = nz(kode);
        for (BlimsMasterItem it : items()) {
            if (k.equalsIgnoreCase(nz(it.getCode()))) return it;
        }
        return null;
    }

    /** kode-sama-12okt: satu kode boleh dipakai beberapa bahan (nama sama, merk beda) -> semua yang cocok */
    List<BlimsMasterItem> semuaByKode(String kode) {
        String k = nz(kode);
        List<BlimsMasterItem> out = new ArrayList<>();
        for (BlimsMasterItem it : items()) {
            if (k.equalsIgnoreCase(nz(it.getCode()))) out.add(it);
        }
        return out;
    }

    /** pilih bahan lewat id bila diberikan dan kodenya cocok (kode kembar beda merk), selain itu lewat kode */
    BlimsMasterItem cariBahan(String kode, Long itemId) {
        if (itemId != null) {
            BlimsMasterItem it = this.svc.master(itemId);
            if (it != null && M_ITEM.equals(it.getModule()) && nz(kode).equalsIgnoreCase(nz(it.getCode()))) return it;
        }
        return cariByKode(kode);
    }

    private List<BlimsMasterItem> suppliers() {
        List<BlimsMasterItem> out = new ArrayList<>(this.svc.masters(M_SUPPLIER));
        out.sort(Comparator.comparing(x -> nz(x.getName()).toUpperCase(Locale.ROOT)));
        return out;
    }

    private List<BlimsMasterItem> trx(Long itemId) {
        List<BlimsMasterItem> out = new ArrayList<>(this.svc.children(M_TRX, itemId));
        out.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC2())).reversed());
        return out;
    }

    /** batch satu bahan, yang kedaluwarsa paling dekat di atas (FEFO) */
    List<BlimsMasterItem> batches(Long itemId) {
        List<BlimsMasterItem> out = new ArrayList<>(this.svc.children(M_BATCH, itemId));
        out.sort(Comparator.comparing(x -> {
            String d = nz(x.getC2());
            return d.isEmpty() ? "9999-99-99" : d;
        }));
        return out;
    }

    /* ==================================================================
       unit-rfid-30sep: unit barang ber-chip
       ================================================================== */

    /** pecah isian pindaian chip (reader USB = keyboard, tiap chip diakhiri Enter) */
    static List<String> daftarEpc(String teks) {
        List<String> out = new ArrayList<>();
        for (String s : nz(teks).split("[\\s,;]+")) {
            String e = s.trim().toUpperCase(Locale.ROOT);
            if (!e.isEmpty()) out.add(e);
        }
        return out;
    }

    private static List<String> kembar(List<String> epcs) {
        List<String> lihat = new ArrayList<>(), dobel = new ArrayList<>();
        for (String e : epcs) {
            if (lihat.contains(e)) { if (!dobel.contains(e)) dobel.add(e); }
            else lihat.add(e);
        }
        return dobel;
    }

    BlimsMasterItem unitByEpc(String epc) {
        String e = nz(epc);
        if (e.isEmpty()) return null;
        for (BlimsMasterItem b : this.svc.masters(M_BATCH)) {
            if (e.equalsIgnoreCase(nz(b.getC7()))) return b;
        }
        return null;
    }

    static boolean unitHabis(BlimsMasterItem b) {
        return "Habis".equalsIgnoreCase(nz(b.getStatus()));
    }

    /** Di Rak / Keluar / Habis */
    String statusUnit(BlimsMasterItem b) {
        if (unitHabis(b)) return "Habis";
        return sisaBatch(b) > 0d ? "Di Rak" : "Keluar";
    }

    /** transaksi terakhir satu unit (untuk info siapa/kapan keluar) */
    /** jumlah yang masih ADA di rak: sisa semua batch aktif (chip maupun tanpa chip) */
    double tersediaRak(Long itemId) {
        double s = 0d;
        for (BlimsMasterItem b : batches(itemId)) {
            if (unitHabis(b)) continue;
            double sisa = sisaBatch(b);
            if (sisa > 0d) s += sisa;
        }
        return s;
    }

    /** jumlah yang sedang DIAMBIL (belum kembali): penerimaan batch dikurangi sisanya, semua batch aktif */
    double sedangKeluar(Long itemId) {
        double s = 0d;
        for (BlimsMasterItem b : batches(itemId)) {
            if (unitHabis(b)) continue;
            double diterima = b.getNum1() == null ? 0d : b.getNum1();
            double out = diterima - sisaBatch(b);
            if (out > 0d) s += out;
        }
        return s;
    }

    BlimsMasterItem trxTerakhirUnit(BlimsMasterItem b) {
        BlimsMasterItem akhir = null;
        String bid = String.valueOf(b.getId());
        for (BlimsMasterItem t : this.svc.children(M_TRX, b.getParentId())) {
            if (!bid.equals(nz(t.getC3()))) continue;
            if (akhir == null || t.getId() > akhir.getId()) akhir = t;
        }
        return akhir;
    }

    BlimsMasterItem trxUnit(BlimsMasterItem unit, String jenis, double jml, String oleh,
                                    String keperluan, String ket) {
        return this.svc.save(BlimsMasterItem.builder()
                .module(M_TRX).parentId(unit.getParentId())
                .c1(jenis).c2(LocalDate.now().format(ISO))
                .c3(String.valueOf(unit.getId()))
                .c4(nz(oleh)).c5(nz(keperluan))
                .num1(jml)
                .description((nz(ket) + " [EPC " + nz(unit.getC7()) + "]").trim())
                .status("Active").build());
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
   perhitungan stok - SELALU dari transaksi, bukan angka tersimpan
   ================================================================== */

    /** arah perubahan stok untuk satu jenis transaksi */
    private static double arah(String jenis, Double jumlah) {
        double j = jumlah == null ? 0d : jumlah;
        String x = nz(jenis);
        if ("Masuk".equalsIgnoreCase(x)) return Math.abs(j);
        if ("Keluar".equalsIgnoreCase(x) || "Pembuangan".equalsIgnoreCase(x) || "Rusak".equalsIgnoreCase(x)) return -Math.abs(j);
        return j;   /* Penyesuaian: dipakai apa adanya, boleh negatif */
    }

    double stok(Long itemId) {
        double s = 0d;
        for (BlimsMasterItem t : this.svc.children(M_TRX, itemId)) s += arah(t.getC1(), t.getNum1());
        return s;
    }

    /** sisa satu batch: jumlah diterima dikurangi yang keluar/dibuang dari batch itu */
    double sisaBatch(BlimsMasterItem b) {
        double s = b.getNum1() == null ? 0d : b.getNum1();
        String bid = String.valueOf(b.getId());
        for (BlimsMasterItem t : this.svc.children(M_TRX, b.getParentId())) {
            if (!bid.equals(nz(t.getC3()))) continue;
            String j = nz(t.getC1());
            if ("Keluar".equalsIgnoreCase(j) || "Pembuangan".equalsIgnoreCase(j) || "Rusak".equalsIgnoreCase(j)) {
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
    Map<String, Object> ringkas(BlimsMasterItem it) {
        Map<String, Object> m = new LinkedHashMap<>();
        double s = stok(it.getId());
        double min = it.getNum1() == null ? 0d : it.getNum1();
        m.put("id", it.getId());
        m.put("kode", nz(it.getCode()));
        m.put("nama", nz(it.getName()));
        m.put("kategori", nz(it.getC1()));
        m.put("satuan", nz(it.getC2()));
        m.put("lokasi", rakLocation(it));
        m.put("merk", nz(it.getC4()));
        m.put("spesifikasi", nz(it.getC5()));
        m.put("pic", nz(it.getC6()));
        m.put("ket", nz(it.getDescription()));
        m.put("stok", fmt(s));
        m.put("stokNum", s);
        m.put("min", fmt(min));
        m.put("minNum", min);
        m.put("adaMin", min > 0d);
        double max = it.getNum2() == null ? 0d : it.getNum2();
        m.put("max", fmt(max));
        m.put("adaMax", max > 0d);
        m.put("habis", s <= 0d);
        m.put("dibawahMin", min > 0d && s < min);
        m.put("statusStok", s <= 0d ? "Habis" : (min > 0d && s < min ? "Di bawah minimum" : "Cukup"));

        List<BlimsMasterItem> bs = batches(it.getId());
        int unitAktif = 0, unitKeluar = 0;
        for (BlimsMasterItem b : bs) {
            if (unitHabis(b)) continue;
            unitAktif++;
            if (sisaBatch(b) <= 0d) unitKeluar++;
        }
        m.put("jumlahBatch", unitAktif);        /* unit ber-chip yang belum habis */
        m.put("unitKeluar", unitKeluar);
        BlimsMasterItem terdekat = null;
        for (BlimsMasterItem b : bs) {
            if (sisaBatch(b) <= 0d) continue;          /* batch kosong tidak diingatkan */
            if (tgl(nz(b.getC2())) == null) continue;
            terdekat = b;
            break;                                     /* sudah urut FEFO */
        }
        m.put("tempo", tempo(terdekat == null ? "" : nz(terdekat.getC2())));
        m.put("lotTerdekat", terdekat == null ? "" : nz(terdekat.getCode()));
        m.put("trxJumlah", new ArrayList<>(this.svc.children(M_TRX, it.getId())).size());
        return m;
    }

    /* ==================================================================
       dashboard
       ================================================================== */
    /* dashboard-gudang-01okt: rute /inv kini dilayani BlimsInvGudangController, yang memanggil
       metode ini lebih dulu untuk mengisi model dasar lalu menambah KPI gudang. */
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
        int dipakai = 0;
        for (Map<String, Object> r : rows) dipakai += (Integer) r.get("unitKeluar");
        k.put("dipakai", dipakai);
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

        /* stock in/out hari ini - meniru dashboard referensi */
        String hariIni = LocalDate.now().format(ISO);
        List<Map<String, Object>> masukHariIni = new ArrayList<>();
        List<Map<String, Object>> keluarHariIni = new ArrayList<>();
        double qtyMasukHariIni = 0d, qtyKeluarHariIni = 0d;
        for (BlimsMasterItem t : semuaTrx) {
            if (!hariIni.equals(nz(t.getC2()))) continue;
            double j = t.getNum1() == null ? 0d : Math.abs(t.getNum1());
            if ("Masuk".equalsIgnoreCase(nz(t.getC1()))) {
                masukHariIni.add(barisTrx(t));
                qtyMasukHariIni += j;
            } else if ("Keluar".equalsIgnoreCase(nz(t.getC1()))) {
                keluarHariIni.add(barisTrx(t));
                qtyKeluarHariIni += j;
            }
        }
        /* unit-rfid-30sep: 1 trx per chip -> tampilkan terkelompok per bahan/lot */
        model.addAttribute("masukHariIni", rekapHariIni("Masuk"));
        model.addAttribute("keluarHariIni", rekapHariIni("Keluar"));
        model.addAttribute("qtyMasukHariIni", fmt(qtyMasukHariIni));
        model.addAttribute("qtyKeluarHariIni", fmt(qtyKeluarHariIni));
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
        m.put("pembawa", nz(t.getC6()));              /* pekerja yang mengambil (Stock Out wizard) */
        m.put("ket", nz(t.getDescription()));
        double j = t.getNum1() == null ? 0d : t.getNum1();
        m.put("jumlah", fmt(Math.abs(j)));
        m.put("efek", fmt(arah(t.getC1(), j)));
        m.put("naik", arah(t.getC1(), j) >= 0d);
        String bid = nz(t.getC3());
        String lot = "", epc = "";
        if (!bid.isEmpty()) {
            try {
                BlimsMasterItem b = this.svc.master(Long.valueOf(bid));
                if (b != null && M_BATCH.equals(b.getModule())) { lot = nz(b.getCode()); epc = nz(b.getC7()); }
            } catch (NumberFormatException ignored) { }
        }
        m.put("lot", lot);
        m.put("epc", epc);
        return m;
    }

    /* ==================================================================
       master rak (Gelombang 3)
       ================================================================== */
    @GetMapping({"/inv/rak"})
    public String rakList(@RequestParam(required = false) Long edit,
                          Model model, Authentication auth) {
        shell(model, auth, "rak");
        List<BlimsMasterItem> allRaks = new ArrayList<>(this.svc.masters(M_RAK));
        allRaks.sort(Comparator.comparing((BlimsMasterItem r) -> nz(r.getCode())));
        List<BlimsMasterItem> allItems = items();

        List<Map<String, Object>> rows = new ArrayList<>();
        BlimsMasterItem sedangEdit = null;
        for (BlimsMasterItem r : allRaks) {
            if (edit != null && edit.equals(r.getId())) sedangEdit = r;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("code", nz(r.getCode()));
            m.put("name", nz(r.getName()));
            m.put("ruangan", nz(r.getC1()));
            m.put("ket", nz(r.getDescription()));
            long count = allItems.stream().filter(it ->
                    String.valueOf(r.getId()).equals(nz(it.getC7())) || nz(r.getCode()).equalsIgnoreCase(nz(it.getC7()))
            ).count();
            m.put("itemCount", count);
            /* kapasitas-rak-01okt: Maksimum Capacity rak (num1, satuan unit) dan keterisiannya,
               yaitu jumlah stok seluruh bahan yang ditempatkan di rak ini */
            double terisi = 0d;
            for (BlimsMasterItem it : allItems) {
                if (String.valueOf(r.getId()).equals(nz(it.getC7())) || nz(r.getCode()).equalsIgnoreCase(nz(it.getC7()))) {
                    terisi += Math.max(0d, stok(it.getId()));
                }
            }
            double kap = r.getNum1() == null ? 0d : r.getNum1();
            m.put("kapasitas", kap);
            m.put("kapasitasTeks", kap > 0d ? fmt(kap) : "");
            m.put("terisi", fmt(terisi));
            m.put("pct", kap > 0d ? (int) Math.round(terisi * 100d / kap) : -1);
            m.put("penuh", kap > 0d && terisi > kap);
            rows.add(m);
        }
        model.addAttribute("rows", rows);
        model.addAttribute("edit", sedangEdit);
        return "blims/inv-rak";
    }

    @PostMapping({"/inv/rak/save"})
    public String rakSave(@RequestParam(required = false) Long id,
                          @RequestParam String kode,
                          @RequestParam String nama,
                          @RequestParam(required = false) String ruangan,
                          @RequestParam(required = false) String kapasitas,
                          @RequestParam(required = false) String ket,
                          Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/inv/rak"; }
        Double kap = angka(kapasitas);
        if (!nz(kapasitas).isEmpty() && (kap == null || kap < 0d)) {
            ra.addFlashAttribute("err", "Maksimum capacity harus berupa angka tidak negatif.");
            return "redirect:/inv/rak";
        }
        if (nz(kode).isEmpty()) { ra.addFlashAttribute("err", "Kode rak wajib diisi."); return "redirect:/inv/rak"; }
        if (nz(nama).isEmpty()) { ra.addFlashAttribute("err", "Nama rak wajib diisi."); return "redirect:/inv/rak"; }

        BlimsMasterItem r;
        if (id != null) {
            r = this.svc.master(id);
            if (r == null || !M_RAK.equals(r.getModule())) {
                ra.addFlashAttribute("err", "Rak tidak ditemukan.");
                return "redirect:/inv/rak";
            }
        } else {
            for (BlimsMasterItem existing : this.svc.masters(M_RAK)) {
                if (nz(kode).equalsIgnoreCase(nz(existing.getCode()))) {
                    ra.addFlashAttribute("err", "Kode rak " + nz(kode) + " sudah terdaftar.");
                    return "redirect:/inv/rak";
                }
            }
            r = BlimsMasterItem.builder().module(M_RAK).status("Active").build();
        }
        r.setCode(nz(kode).toUpperCase(Locale.ROOT));
        r.setName(nz(nama));
        r.setC1(nz(ruangan));
        r.setNum1(kap == null || kap == 0d ? null : kap);
        r.setDescription(nz(ket));
        this.svc.save(r);
        ra.addFlashAttribute("msg", "Rak " + r.getCode() + " - " + r.getName() + " berhasil disimpan.");
        return "redirect:/inv/rak";
    }

    @PostMapping({"/inv/rak/{id}/delete"})
    public String rakDelete(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/inv/rak"; }
        BlimsMasterItem r = this.svc.master(id);
        if (r == null || !M_RAK.equals(r.getModule())) {
            ra.addFlashAttribute("err", "Rak tidak ditemukan.");
            return "redirect:/inv/rak";
        }
        for (BlimsMasterItem it : items()) {
            if (String.valueOf(r.getId()).equals(nz(it.getC7())) || nz(r.getCode()).equalsIgnoreCase(nz(it.getC7()))) {
                ra.addFlashAttribute("err", "Rak tidak dapat dihapus karena masih digunakan oleh bahan " + nz(it.getCode()) + ".");
                return "redirect:/inv/rak";
            }
        }
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Rak " + nz(r.getCode()) + " berhasil dihapus.");
        return "redirect:/inv/rak";
    }

    /* ==================================================================
       master partners (supplier) - selaras dengan halaman Partners referensi
       ================================================================== */
    @GetMapping({"/inv/partner"})
    public String partnerList(Model model, Authentication auth) {
        shell(model, auth, "partner");
        model.addAttribute("rows", suppliers());
        return "blims/inv-partner";
    }

    @PostMapping({"/inv/partner/save"})
    public String partnerSave(@RequestParam(required = false) Long id,
                              @RequestParam String kode,
                              @RequestParam String nama,
                              @RequestParam(required = false) String kontak,
                              @RequestParam(required = false) String telepon,
                              @RequestParam(required = false) String email,
                              @RequestParam(required = false) String alamat,
                              Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/inv/partner"; }
        if (nz(kode).isEmpty()) { ra.addFlashAttribute("err", "Kode supplier wajib diisi."); return "redirect:/inv/partner"; }
        if (nz(nama).isEmpty()) { ra.addFlashAttribute("err", "Nama supplier wajib diisi."); return "redirect:/inv/partner"; }
        for (BlimsMasterItem existing : this.svc.masters(M_SUPPLIER)) {
            if (id != null && id.equals(existing.getId())) continue;
            if (nz(kode).equalsIgnoreCase(nz(existing.getCode()))) {
                ra.addFlashAttribute("err", "Kode supplier " + nz(kode) + " sudah terdaftar.");
                return "redirect:/inv/partner";
            }
        }
        BlimsMasterItem s;
        if (id != null) {
            s = this.svc.master(id);
            if (s == null || !M_SUPPLIER.equals(s.getModule())) {
                ra.addFlashAttribute("err", "Supplier tidak ditemukan.");
                return "redirect:/inv/partner";
            }
        } else {
            s = BlimsMasterItem.builder().module(M_SUPPLIER).status("Active").build();
        }
        s.setCode(nz(kode).toUpperCase(Locale.ROOT));
        s.setName(nz(nama));
        s.setC1(nz(kontak));
        s.setC2(nz(telepon));
        s.setC3(nz(email));
        s.setC4(nz(alamat));
        this.svc.save(s);
        ra.addFlashAttribute("msg", "Supplier " + s.getCode() + " - " + s.getName() + " berhasil disimpan.");
        return "redirect:/inv/partner";
    }

    @PostMapping({"/inv/partner/{id}/delete"})
    public String partnerDelete(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/inv/partner"; }
        BlimsMasterItem s = this.svc.master(id);
        if (s == null || !M_SUPPLIER.equals(s.getModule())) {
            ra.addFlashAttribute("err", "Supplier tidak ditemukan.");
            return "redirect:/inv/partner";
        }
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Supplier " + nz(s.getCode()) + " berhasil dihapus.");
        return "redirect:/inv/partner";
    }

    /* ==================================================================
       master bahan
       ================================================================== */
    @GetMapping({"/inv/item"})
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
        // Load daftar rak untuk formulir simpan bahan
        List<Map<String, Object>> rakList = new ArrayList<>();
        for (BlimsMasterItem r : this.svc.masters("INV_RAK")) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("code", nz(r.getCode()));
            m.put("name", nz(r.getName()));
            rakList.add(m);
        }
        for (BlimsMasterItem it : items()) {
            total++;
            if (edit != null && edit.equals(it.getId())) sedangEdit = it;
            Map<String, Object> r = ringkas(it);
            if (!nz(kat).isEmpty() && !nz(kat).equalsIgnoreCase(nz(it.getC1()))) continue;
            if ("habis".equals(nz(saring)) && !Boolean.TRUE.equals(r.get("habis"))) continue;
            if ("dibawah".equals(nz(saring)) && !Boolean.TRUE.equals(r.get("dibawahMin"))) continue;
            /* kpi-klik-30sep: sama dengan hitungan kartu dashboard (tempo unit terdekat yang masih di rak) */
            String klsTempo = String.valueOf(((Map<?, ?>) r.get("tempo")).get("kelas"));
            if ("kedaluwarsa".equals(nz(saring)) && !"over".equals(klsTempo)) continue;
            if ("segera".equals(nz(saring)) && !"kritis".equals(klsTempo) && !"segera".equals(klsTempo)) continue;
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
        model.addAttribute("rakList", rakList);
        model.addAttribute("supplierList", suppliers());
        return "blims/inv-item";
    }

    @GetMapping({"/inv/item/{id}"})
    public String itemDetail(@PathVariable Long id, Model model, Authentication auth) {
        BlimsMasterItem it = this.svc.master(id);
        if (it == null || !M_ITEM.equals(it.getModule())) return "redirect:/inv/item";
        shell(model, auth, "item");
        model.addAttribute("it", ringkas(it));
        model.addAttribute("berkasItem", berkas("ITEM", id));

        List<Map<String, Object>> bs = new ArrayList<>();
        for (BlimsMasterItem b : batches(id)) {
            Map<String, Object> m = new LinkedHashMap<>();
            double sisa = sisaBatch(b);
            m.put("id", b.getId());
            m.put("lot", nz(b.getCode())); m.put("volume", nz(b.getName()));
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
            m.put("epc", nz(b.getC7()));
            String st = statusUnit(b);
            m.put("status", st);
            m.put("statusKelas", "Di Rak".equals(st) ? "cukup" : ("Keluar".equals(st) ? "dibawahminimum" : "habis"));
            BlimsMasterItem akhir = "Di Rak".equals(st) ? null : trxTerakhirUnit(b);
            m.put("infoAkhir", akhir == null ? ""
                    : nz(akhir.getC1()) + " " + nz(akhir.getC2())
                      + (nz(akhir.getC4()).isEmpty() ? "" : " oleh " + nz(akhir.getC4()))
                      + (nz(akhir.getC5()).isEmpty() ? "" : " - " + nz(akhir.getC5())));
            bs.add(m);
        }
        /* yang habis ditaruh paling bawah */
        bs.sort(Comparator.comparingInt(x -> "Habis".equals(x.get("status")) ? 1 : 0));
        model.addAttribute("batches", bs);
        BlimsMasterItem fefoLot = lotFefo(id);
        model.addAttribute("fefoId", fefoLot != null ? fefoLot.getId() : null);

        List<Map<String, Object>> ts = new ArrayList<>();
        for (BlimsMasterItem t : trx(id)) ts.add(barisTrx(t));
        model.addAttribute("trxs", ts);
        return "blims/inv-item-detail";
    }

    @PostMapping({"/inv/item/save"})
    public String itemSave(@RequestParam(required = false) Long id,
                           @RequestParam String kode,
                           @RequestParam(required = false) String nama,
                           @RequestParam(required = false) String kat,
                           @RequestParam(required = false) String satuan,
                           @RequestParam(required = false) String lokasi,
                           @RequestParam(required = false) String rak,
                           @RequestParam(required = false) String shelf,
                           @RequestParam(required = false) String posisi,
                           @RequestParam(required = false) String merk,
                           @RequestParam(required = false) String spesifikasi,
                           @RequestParam(required = false) String pic,
                           @RequestParam(required = false) String stokMin,
                           @RequestParam(required = false) String stokMax,
                           @RequestParam(required = false) String ket,
                           Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/inv/item";
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return back; }
        if (nz(kode).isEmpty()) { ra.addFlashAttribute("err", "Kode bahan wajib diisi."); return back; }
        BlimsMasterItem it;
        if (id != null) {
            it = this.svc.master(id);
            if (it == null || !M_ITEM.equals(it.getModule())) {
                ra.addFlashAttribute("err", "Bahan tidak ditemukan."); return back;
            }
        } else {
            it = BlimsMasterItem.builder().module(M_ITEM).status("Active").build();
        }
        String salah = cekKodeKembar(id, kode, nama, merk);
        if (salah != null) {
            ra.addFlashAttribute("err", salah);
            return id != null ? "redirect:/inv/item?edit=" + id : back;
        }
        it.setCode(nz(kode));
        it.setName(nz(nama));
        it.setC1(nz(kat));
        it.setC2(nz(satuan));
        it.setC3(nz(lokasi));
        it.setC7(nz(rak));
        it.setC8(nz(shelf));
        it.setC9(nz(posisi));
        it.setC4(nz(merk));
        it.setC5(nz(spesifikasi));
        it.setC6(nz(pic));
        it.setNum1(angka(stokMin));
        it.setNum2(angka(stokMax));
        it.setDescription(nz(ket));
        BlimsMasterItem simpan = this.svc.save(it);
        ra.addFlashAttribute("msg", id != null
                ? "Bahan " + nz(kode) + " diperbarui."
                : "Bahan " + nz(kode) + " ditambahkan. Stoknya masih 0 - catat transaksi Masuk.");
        return id == null && simpan != null ? "redirect:/inv/item/" + simpan.getId() : back;
    }

    /**
     * kode-sama-12okt (permintaan CAA): kode bahan boleh kembar HANYA bila nama bahannya sama
     * dan merknya berbeda - barang sejenis dari merk lain. Kode sama + nama beda ditolak,
     * kode + nama + merk sama juga ditolak (itu bahan yang sama). null = boleh disimpan.
     */
    String cekKodeKembar(Long id, String kode, String nama, String merk) {
        for (BlimsMasterItem x : semuaByKode(kode)) {
            if (id != null && id.equals(x.getId())) continue;
            String kodeX = nz(x.getCode());
            if (!nz(nama).equalsIgnoreCase(nz(x.getName()))) {
                return "Kode " + kodeX + " sudah dipakai bahan \"" + nz(x.getName())
                        + "\". Kode yang sama hanya boleh untuk nama bahan yang sama (beda merk).";
            }
            if (nz(merk).isEmpty() || nz(merk).equalsIgnoreCase(nz(x.getC4()))) {
                return "Bahan " + kodeX + " - " + nz(x.getName())
                        + (nz(x.getC4()).isEmpty() ? " tanpa merk" : " merk " + nz(x.getC4()))
                        + " sudah terdaftar. Kode kembar wajib diisi merk yang berbeda.";
            }
        }
        return null;
    }

    @PostMapping({"/inv/item/{id}/delete"})
    public String itemDelete(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/inv/item";
        BlimsMasterItem it = this.svc.master(id);
        if (it == null || !M_ITEM.equals(it.getModule())) return back;
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return back; }
        String olehHapus = auth.getName();
        for (BlimsMasterItem b : batches(id)) {
            if (!nz(b.getC7()).isEmpty()) this.rfidSvc.lepasTagUnit(b.getC7(), olehHapus);
            hapusBerkas("BATCH", b.getId());
            this.svc.deleteMaster(b.getId());
        }
        for (BlimsMasterItem t : this.svc.children(M_TRX, id)) this.svc.deleteMaster(t.getId());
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
    /* menu dihapus 30-09-2026 atas permintaan user -> kembali ke dashboard */
    @GetMapping({"/inv/stock"})
    public String stockDihapus() {
        return "redirect:/inv";
    }

    @PostMapping({"/inv/batch/save"})
    public String batchSave(@RequestParam(required = false) Long id,
                            @RequestParam Long itemId,
                            @RequestParam(required = false) String lot,
                            @RequestParam(required = false) String terima,
                            @RequestParam(required = false) String kedaluwarsa,
                            @RequestParam(required = false) String coa,
                            @RequestParam(required = false) String jumlah,
                            @RequestParam(required = false) String ket,
                            @RequestParam(required = false) String pemasok,
                            @RequestParam(required = false) String noRef,
                            @RequestParam(required = false) String harga,
                            @RequestParam(required = false) String back,
                            Principal p, Authentication auth, RedirectAttributes ra) {
        String backUrl = kembali(back, itemId, "/inv");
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
        if (pemasok != null) b.setC5(nz(pemasok));
        if (noRef != null) b.setC6(nz(noRef));
        Double hargaNum = angka(harga);
        if (hargaNum != null && hargaNum > 0d) b.setC9(fmt(hargaNum));     /* harga per unit -> Inventory Value */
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

    @PostMapping({"/inv/batch/{id}/delete"})
    public String batchDelete(@PathVariable Long id, @RequestParam(required = false) String back,
                              Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem b = this.svc.master(id);
        if (b == null || !M_BATCH.equals(b.getModule())) return "redirect:/inv";
        String backUrl = kembali(back, b.getParentId(), "/inv");
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        /* transaksi yang menunjuk batch ini ikut dihapus supaya stok tetap konsisten */
        int ikut = 0;
        String bid = String.valueOf(id);
        for (BlimsMasterItem t : this.svc.children(M_TRX, b.getParentId())) {
            if (bid.equals(nz(t.getC3()))) { this.svc.deleteMaster(t.getId()); ikut++; }
        }
        hapusBerkas("BATCH", id);
        if (!nz(b.getC7()).isEmpty()) this.rfidSvc.lepasTagUnit(b.getC7(), auth.getName());
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", nz(b.getC7()).isEmpty()
                ? "Batch " + nz(b.getCode()) + " dihapus beserta " + ikut + " transaksi yang terkait."
                : "Unit dengan chip " + nz(b.getC7()) + " dihapus; chip-nya dilepas dari registry RFID.");
        return backUrl;
    }

    /* ==================================================================
       barcode lot & label
       ================================================================== */
    @GetMapping({"/inv/batch/{id}/label"})
    public String batchLabel(@PathVariable Long id, Model model, Authentication auth) {
        BlimsMasterItem b = this.svc.master(id);
        if (b == null || !M_BATCH.equals(b.getModule())) return "redirect:/inv";
        BlimsMasterItem item = this.svc.master(b.getParentId());
        double sisa = sisaBatch(b);
        Map<String, Object> tp = tempo(nz(b.getC2()));
        model.addAttribute("b", b);
        model.addAttribute("item", item);
        model.addAttribute("sisa", fmt(sisa));
        model.addAttribute("tempo", tp);
        model.addAttribute("barcode", barcodeSvc.generateBarcodeBase64("INVB-" + b.getId()));
        return "blims/inv-label";
    }

    @GetMapping({"/inv/scan"})
    public String scan(@RequestParam String kode, RedirectAttributes ra) {
        kode = nz(kode);
        BlimsMasterItem unit = unitByEpc(kode);
        if (unit != null) return "redirect:/inv/item/" + unit.getParentId() + "?highlight=" + unit.getId();
        List<BlimsMasterItem> sekode = semuaByKode(kode);
        if (sekode.size() > 1) {
            /* kode-sama-12okt: kode kembar beda merk -> tampilkan semuanya di daftar bahan */
            try {
                return "redirect:/inv/item?q=" + java.net.URLEncoder.encode(kode, "UTF-8");
            } catch (java.io.UnsupportedEncodingException e) {
                return "redirect:/inv/item";
            }
        }
        if (sekode.size() == 1) return "redirect:/inv/item/" + sekode.get(0).getId();
        if (kode.matches("INVB-\\d+")) {
            Long batchId = Long.valueOf(kode.substring(5));
            BlimsMasterItem b = this.svc.master(batchId);
            if (b != null && M_BATCH.equals(b.getModule())) {
                Long itemId = b.getParentId();
                return "redirect:/inv/item/" + itemId + "?highlight=" + batchId;
            }
        } else if (kode.matches("INVI-\\d+")) {
            Long itemId = Long.valueOf(kode.substring(5));
            BlimsMasterItem it = this.svc.master(itemId);
            if (it != null && M_ITEM.equals(it.getModule())) {
                return "redirect:/inv/item/" + itemId;
            }
        }
        ra.addFlashAttribute("err", "Kode \"" + kode + "\" tidak dikenali - bukan EPC chip unit, kode bahan, INVB- (label unit), atau INVI- (bahan).");
        return "redirect:/inv";
    }

    /* ==================================================================
       Stock In / Stock Out barcode-first (selaras dengan referensi)
       Keduanya HANYA memanggil ulang batchSave()/trxSave() yang sudah ada -
       tidak menduplikasi logika FEFO / pembentukan transaksi.
       ================================================================== */
    @GetMapping({"/inv/stock-in"})
    public String stockInView(@RequestParam(required = false) String kode, Model model, Authentication auth,
                              Principal p) {
        shell(model, auth, "stockin");
        model.addAttribute("kodePrefill", nz(kode));
        /* stock-in-01okt: PIC default = pengguna yang login; data bahan untuk panel info */
        model.addAttribute("picDefault", p != null ? p.getName() : "");
        List<Map<String, Object>> info = new ArrayList<>();
        for (BlimsMasterItem i : items()) info.add(ringkas(i));
        model.addAttribute("itemInfo", info);
        model.addAttribute("supplierList", suppliers());
        model.addAttribute("itemList", items());
        model.addAttribute("satuanVolume", SATUAN_VOLUME);
        model.addAttribute("hariIniRows", rekapHariIni("Masuk"));
        return "blims/inv-stock-in";
    }

    /** unit-rfid-30sep: transaksi hari ini dikelompokkan per bahan + lot + petugas + keperluan */
    List<Map<String, Object>> rekapHariIni(String jenis) {
        String hariIni = LocalDate.now().format(ISO);
        List<BlimsMasterItem> semua = new ArrayList<>(this.svc.masters(M_TRX));
        semua.sort(Comparator.comparing(BlimsMasterItem::getId).reversed());
        Map<String, Map<String, Object>> grup = new LinkedHashMap<>();
        for (BlimsMasterItem t : semua) {
            if (!jenis.equalsIgnoreCase(nz(t.getC1())) || !hariIni.equals(nz(t.getC2()))) continue;
            Map<String, Object> r = barisTrx(t);
            String kunci = r.get("itemId") + "|" + r.get("lot") + "|" + r.get("oleh") + "|" + r.get("keperluan")
                    + "|" + r.get("pembawa");
            Map<String, Object> g = grup.get(kunci);
            if (g == null) {
                g = new LinkedHashMap<>(r);
                g.put("n", 0d);
                g.put("epcList", new ArrayList<String>());
                grup.put(kunci, g);
            }
            g.put("n", (Double) g.get("n") + Math.abs(t.getNum1() == null ? 0d : t.getNum1()));
            g.put("jumlah", fmt((Double) g.get("n")));
            if (!nz((String) r.get("epc")).isEmpty()) {
                @SuppressWarnings("unchecked") List<String> l = (List<String>) g.get("epcList");
                l.add((String) r.get("epc"));
            }
        }
        return new ArrayList<>(grup.values());
    }

    @PostMapping({"/inv/stock-in/save"})
    public String stockInSave(@RequestParam String kode,
                              @RequestParam(required = false) Long itemId,
                              @RequestParam(required = false) String epcs,
                              @RequestParam(required = false) String lot,
                              @RequestParam(required = false) String kedaluwarsa,
                              @RequestParam(required = false) String pemasok,
                              @RequestParam(required = false) String noRef,
                              @RequestParam(required = false) String coa,
                              @RequestParam(required = false) String ket,
                              @RequestParam(required = false) String merk,
                              @RequestParam(required = false) String harga,
                              @RequestParam(required = false) String pic,
                              @RequestParam(required = false) String jumlah,
                              @RequestParam(required = false) String volume,
                              @RequestParam(required = false) String volSatuan,
                              Principal p, Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/inv/stock-in";
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return back; }
        /* stock-in-01okt: SEMUA kolom wajib diisi (permintaan CAA) */
        List<String> kosong = new ArrayList<>();
        if (nz(kode).isEmpty()) kosong.add("Kode Bahan");
        if (nz(lot).isEmpty()) kosong.add("No. Lot / Batch");
        if (nz(kedaluwarsa).isEmpty()) kosong.add("Tanggal Kedaluwarsa");
        if (nz(pemasok).isEmpty()) kosong.add("Pemasok");
        if (nz(merk).isEmpty()) kosong.add("Merk");
        if (nz(noRef).isEmpty()) kosong.add("No. Referensi / PO");
        if (nz(coa).isEmpty()) kosong.add("No. CoA");
        if (nz(harga).isEmpty()) kosong.add("Harga / Unit");
        if (nz(volume).isEmpty()) kosong.add("Volume");
        if (nz(pic).isEmpty()) kosong.add("PIC");
        if (nz(ket).isEmpty()) kosong.add("Catatan");
        if (!kosong.isEmpty()) {
            ra.addFlashAttribute("err", "Kolom wajib belum diisi: " + String.join(", ", kosong) + ".");
            ra.addFlashAttribute("form", formStockInBaru(kode, epcs, lot, kedaluwarsa, pemasok, noRef, coa, ket,
                    merk, harga, pic, volume, volSatuan));
            return back;
        }
        Double hargaNum = angka(harga);
        if (hargaNum == null || hargaNum <= 0d) {
            ra.addFlashAttribute("err", "Harga / Unit harus berupa angka lebih dari 0.");
            ra.addFlashAttribute("form", formStockInBaru(kode, epcs, lot, kedaluwarsa, pemasok, noRef, coa, ket,
                    merk, harga, pic, volume, volSatuan));
            return back;
        }
        /* volume-09okt: volume per kemasan = angka + satuan; disimpan sebagai teks "500 mL" di kolom NAME batch */
        Double volNum = angka(volume);
        if (volNum == null || volNum <= 0d) {
            ra.addFlashAttribute("err", "Volume harus berupa angka lebih dari 0.");
            ra.addFlashAttribute("form", formStockInBaru(kode, epcs, lot, kedaluwarsa, pemasok, noRef, coa, ket,
                    merk, harga, pic, volume, volSatuan));
            return back;
        }
        String volTeks = fmt(volNum) + " " + satuanVolume(volSatuan);
        BlimsMasterItem it = cariBahan(kode, itemId);
        if (it == null) {
            ra.addFlashAttribute("err", "Bahan dengan kode \"" + nz(kode)
                    + "\" tidak ditemukan. Daftarkan dulu di Master > Bahan.");
            return back;
        }
        /* unit-rfid-30sep: jumlah = banyaknya chip yang dipindai, 1 chip = 1 barang */
        List<String> daftar = daftarEpc(epcs);
        Double jmlTanpaChip = null;
        if (daftar.isEmpty()) {
            /* rfid-opsional-08okt: chip RFID TIDAK wajib; tanpa chip, jumlah diisi manual */
            jmlTanpaChip = angka(jumlah);
            if (jmlTanpaChip == null || jmlTanpaChip <= 0d) {
                ra.addFlashAttribute("err", "Isi Jumlah barang yang diterima (atau pindai chip RFID tiap barang).");
                ra.addFlashAttribute("form", formStockInBaru(kode, epcs, lot, kedaluwarsa, pemasok, noRef, coa, ket,
                        merk, harga, pic, volume, volSatuan));
                return back;
            }
        }
        List<String> masalah = new ArrayList<>();
        for (String e : kembar(daftar)) masalah.add(e + " terpindai lebih dari sekali");
        for (String e : daftar) {
            if (e.length() > 64) masalah.add(e + " terlalu panjang (maks. 64 karakter)");
            BlimsMasterItem u = unitByEpc(e);
            if (u != null && !unitHabis(u)) masalah.add(e + " sudah terpasang di unit lain yang belum habis");
        }
        for (String e : this.rfidSvc.epcSedangDipakai(daftar)) masalah.add(e + " masih aktif di registry RFID");
        if (!masalah.isEmpty()) {
            ra.addFlashAttribute("err", "Stock In dibatalkan, tidak ada yang disimpan: " + String.join("; ", masalah) + ".");
            ra.addFlashAttribute("form", formStockInBaru(kode, epcs, lot, kedaluwarsa, pemasok, noRef, coa, ket,
                    merk, harga, pic, volume, volSatuan));
            return back;
        }
        String oleh = nz(pic);                    /* PIC = penginput yang tercatat di batch dan transaksi */
        if (nz(it.getC4()).isEmpty()) { it.setC4(nz(merk)); this.svc.save(it); }   /* Merk bahan belum ada -> isi */
        String hargaTeks = fmt(hargaNum);
        String lotFinal = nz(lot).isEmpty()
                ? "LOT-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                : nz(lot);
        if (jmlTanpaChip != null) {
            BlimsMasterItem u = this.svc.save(BlimsMasterItem.builder()
                    .module(M_BATCH).parentId(it.getId()).status("Active")
                    .code(lotFinal).name(volTeks)
                    .c1(LocalDate.now().format(ISO)).c2(nz(kedaluwarsa)).c3(nz(coa)).c4(oleh)
                    .c5(nz(pemasok)).c6(nz(noRef)).c7("").c8(nz(merk)).c9(hargaTeks)
                    .num1(jmlTanpaChip).description(nz(ket)).build());
            this.svc.save(BlimsMasterItem.builder()
                    .module(M_TRX).parentId(it.getId())
                    .c1("Masuk").c2(LocalDate.now().format(ISO)).c3(String.valueOf(u.getId()))
                    .c4(oleh).c5("Stock In lot " + lotFinal + (nz(noRef).isEmpty() ? "" : " / " + nz(noRef)))
                    .num1(jmlTanpaChip).description("Penerimaan tanpa chip RFID.").status("Active").build());
            String sat = nz(it.getC2()).isEmpty() ? "unit" : nz(it.getC2());
            ra.addFlashAttribute("msg", "Stock In " + nz(it.getCode()) + ": " + fmt(jmlTanpaChip) + " " + sat
                    + " diterima (tanpa chip RFID). Stok sekarang " + fmt(stok(it.getId())) + " " + sat + ".");
            return back;
        }
        int ok = 0;
        List<String> gagal = new ArrayList<>();
        for (String e : daftar) {
            /* unit habis yang chip-nya dipakai ulang: baris lamanya dilepas dari EPC supaya pencarian EPC tidak ambigu */
            BlimsMasterItem lama = unitByEpc(e);
            if (lama != null) { lama.setC7(nz(lama.getC7()) + "~lepas"); this.svc.save(lama); }
            try {
                this.rfidSvc.pasangTagUnit(e, it.getId(), "Unit " + nz(it.getCode()) + " lot " + lotFinal, oleh);
            } catch (RuntimeException ex) {
                gagal.add(e + " (" + ex.getMessage() + ")");
                continue;
            }
            BlimsMasterItem u = this.svc.save(BlimsMasterItem.builder()
                    .module(M_BATCH).parentId(it.getId()).status("Active")
                    .code(lotFinal).name(volTeks)
                    .c1(LocalDate.now().format(ISO)).c2(nz(kedaluwarsa)).c3(nz(coa)).c4(oleh)
                    .c5(nz(pemasok)).c6(nz(noRef)).c7(e).c8(nz(merk)).c9(hargaTeks)
                    .num1(1d).description(nz(ket)).build());
            trxUnit(u, "Masuk", 1d, oleh, "Stock In lot " + lotFinal
                    + (nz(noRef).isEmpty() ? "" : " / " + nz(noRef)), "Penerimaan unit ber-chip.");
            ok++;
        }
        String satuan = nz(it.getC2()).isEmpty() ? "unit" : nz(it.getC2());
        ra.addFlashAttribute("msg", "Stock In " + nz(it.getCode()) + ": " + ok + " " + satuan
                + " diterima, masing-masing dengan chip RFID sendiri. Stok sekarang "
                + fmt(stok(it.getId())) + " " + satuan + ".");
        if (!gagal.isEmpty()) ra.addFlashAttribute("err", "Chip yang gagal dipasang: " + String.join("; ", gagal));
        return back;
    }

    static final List<String> SATUAN_VOLUME = java.util.Arrays.asList("mL", "L", "g", "kg", "mg", "uL");

    static String satuanVolume(String s) {
        for (String x : SATUAN_VOLUME) if (x.equals(nz(s).trim())) return x;
        return "mL";
    }

    private static Map<String, String> formStockInBaru(String kode, String epcs, String lot, String kedaluwarsa,
                                                       String pemasok, String noRef, String coa, String ket,
                                                       String merk, String harga, String pic,
                                                       String volume, String volSatuan) {
        Map<String, String> f = formStockIn(kode, epcs, lot, kedaluwarsa, pemasok, noRef, coa, ket);
        f.put("volume", nz(volume)); f.put("volSatuan", nz(volSatuan));
        f.put("merk", nz(merk)); f.put("harga", nz(harga)); f.put("pic", nz(pic)); f.put("jumlah", "");
        return f;
    }

    private static Map<String, String> formStockIn(String kode, String epcs, String lot, String kedaluwarsa,
                                                   String pemasok, String noRef, String coa, String ket) {
        Map<String, String> f = new LinkedHashMap<>();
        f.put("kode", nz(kode)); f.put("epcs", nz(epcs)); f.put("lot", nz(lot));
        f.put("kedaluwarsa", nz(kedaluwarsa)); f.put("pemasok", nz(pemasok));
        f.put("noRef", nz(noRef)); f.put("coa", nz(coa)); f.put("ket", nz(ket));
        return f;
    }

    /** cek cepat untuk layar Stock In/Out: status chip yang baru dipindai */
    @GetMapping({"/inv/unit/cek"})
    @org.springframework.web.bind.annotation.ResponseBody
    public Map<String, Object> cekChip(@RequestParam String epc,
                                       @RequestParam(required = false, defaultValue = "out") String mode) {
        Map<String, Object> r = new LinkedHashMap<>();
        String e = nz(epc).toUpperCase(Locale.ROOT);
        r.put("epc", e);
        BlimsMasterItem u = unitByEpc(e);
        if (u == null) {
            /* rfid-opsional-08okt: bukan chip -> coba sebagai KODE / BARCODE bahan (tanpa chip, pakai jumlah) */
            BlimsMasterItem bahan = cariByKode(e);
            if (bahan != null) {
                r.put("status", "Bahan");
                r.put("kode", nz(bahan.getCode()));
                r.put("label", nz(bahan.getCode()) + " - " + nz(bahan.getName()));
                r.put("satuan", nz(bahan.getC2()));
                r.put("tersedia", fmt("return".equals(mode) ? sedangKeluar(bahan.getId()) : tersediaRak(bahan.getId())));
                return r;
            }
            BlimsRfidTag t = this.rfidSvc.tagByEpc(e);
            r.put("status", t != null && t.isActive() ? "Terpakai di registry" : "Baru");
            r.put("label", t != null && t.isActive() ? nz(t.getLabel()) : "");
            return r;
        }
        BlimsMasterItem it = this.svc.master(u.getParentId());
        r.put("status", statusUnit(u));
        r.put("label", it == null ? "" : nz(it.getCode()) + " - " + nz(it.getName()));
        r.put("lot", nz(u.getCode()));
        r.put("kedaluwarsa", nz(u.getC2()));
        return r;
    }

    /* stock-out-wizard-01okt: rute /inv/stock-out kini dilayani BlimsInvGudangController (wizard) */
    public String stockOutView(Model model, Authentication auth) {
        shell(model, auth, "stockout");
        model.addAttribute("hariIniRows", rekapHariIni("Keluar"));
        return "blims/inv-stock-out";
    }

    @PostMapping({"/inv/stock-out/save"})
    public String stockOutSave(@RequestParam(required = false) String epcs,
                               @RequestParam(required = false) String noRef,
                               @RequestParam(required = false) String idLhu,
                               @RequestParam(required = false) String ket,
                               @RequestParam(required = false) String pembawa,
                               Principal p, Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/inv/stock-out";
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return back; }
        /* unit-rfid-30sep: yang dikeluarkan adalah chip yang dipindai, bukan jumlah */
        List<String> daftar = daftarEpc(epcs);
        if (daftar.isEmpty()) {
            ra.addFlashAttribute("err", "Pindai chip RFID barang yang akan dikeluarkan - minimal satu.");
            return back;
        }
        List<String> masalah = new ArrayList<>();
        for (String e : kembar(daftar)) masalah.add(e + " terpindai lebih dari sekali");
        List<BlimsMasterItem> units = new ArrayList<>();
        for (String e : daftar) {
            BlimsMasterItem u = unitByEpc(e);
            if (u == null) { masalah.add(e + " tidak terdaftar sebagai unit barang"); continue; }
            String st = statusUnit(u);
            if (!"Di Rak".equals(st)) { masalah.add(e + " berstatus " + st); continue; }
            if (!units.contains(u)) units.add(u);
        }
        if (!masalah.isEmpty()) {
            ra.addFlashAttribute("err", "Stock Out dibatalkan, tidak ada yang disimpan: " + String.join("; ", masalah) + ".");
            ra.addFlashAttribute("form", formStockIn("", epcs, "", "", "", noRef, idLhu, ket));
            ra.addFlashAttribute("pembawa", nz(pembawa));
            return back;
        }
        String oleh = p != null ? p.getName() : "";
        String keperluan = nz(noRef) + (nz(idLhu).isEmpty() ? "" : " / LHU " + nz(idLhu));
        /* self-service-30sep: tidak ada gerbang lagi -> tanpa izin gerbang, cukup trx Keluar per unit */
        for (BlimsMasterItem u : units) {
            BlimsMasterItem t = trxUnit(u, "Keluar", 1d, oleh, keperluan, ket);
            if (t != null && !nz(pembawa).isEmpty()) { t.setC6(nz(pembawa)); this.svc.save(t); }
        }
        ra.addFlashAttribute("msg", "Stock Out " + units.size() + " barang dicatat.");
        return back;
    }

    /* ==================================================================
       self-service-30sep: stasiun self-service (ala kasir mandiri) +
       monitoring. Barang ditaruh di atas reader, semua chip terbaca sekaligus,
       pengambil mengonfirmasi -> Stock Out per unit. Tiap sesi dicatat sebagai
       INV_KIOSK: code=no sesi, c1=tanggal, c2=jam, c3=mode (AMBIL/KEMBALI),
       c4=nama pengambil, c5=no badge, c6=keperluan, c7=akun stasiun,
       num1=jumlah diproses, num2=jumlah ditolak,
       description="OK: epc,... | DITOLAK: epc (alasan); ..."
       ================================================================== */
    public static final String M_KIOSK = "INV_KIOSK";

    @GetMapping({"/rfid", "/rfid/**"})
    public String rfidDihapus() {
        /* modul RFID Gate dihapus 30-09-2026: tidak ada gerbang, diganti self-service */
        return "redirect:/inv/self-service";
    }

    @GetMapping({"/inv/kiosk"})
    public String kiosk(Model model, Authentication auth) {
        shell(model, auth, "kiosk");
        return "blims/inv-kiosk";
    }

    @PostMapping({"/inv/kiosk/proses"})
    public String kioskProses(@RequestParam(required = false) String mode,
                              @RequestParam(required = false) String epcs,
                              @RequestParam(required = false) String nama,
                              @RequestParam(required = false) String badge,
                              @RequestParam(required = false) String keperluan,
                              Principal p, Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/inv/kiosk";
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Akun stasiun ini tidak memiliki izin mencatat stok."); return back; }
        boolean kembali = "KEMBALI".equalsIgnoreCase(nz(mode));
        if (!kembali && nz(nama).isEmpty()) {
            ra.addFlashAttribute("err", "Isi nama pengambil (atau pindai badge) sebelum mengambil barang.");
            return back;
        }
        List<String> daftar = new ArrayList<>();
        for (String e : daftarEpc(epcs)) if (!daftar.contains(e)) daftar.add(e);   /* reader membaca berulang */
        if (daftar.isEmpty()) {
            ra.addFlashAttribute("err", "Belum ada chip terbaca. Taruh barang di atas reader.");
            return back;
        }
        String akun = p != null ? p.getName() : "";
        String pembawa = nz(nama).isEmpty() ? akun : nz(nama) + (nz(badge).isEmpty() ? "" : " (" + nz(badge) + ")");
        List<String> ok = new ArrayList<>(), tolak = new ArrayList<>();
        for (String e : daftar) {
            BlimsMasterItem u = unitByEpc(e);
            if (u == null) { tolak.add(e + " (chip tidak terdaftar)"); continue; }
            String st = statusUnit(u);
            if (kembali) {
                if (!"Keluar".equals(st)) { tolak.add(e + " (status " + st + ")"); continue; }
                trxUnit(u, "Penyesuaian", 1d, akun, "Stasiun RFID: kembali ke rak", "oleh " + pembawa);
            } else {
                if (!"Di Rak".equals(st)) { tolak.add(e + " (status " + st + ")"); continue; }
                BlimsMasterItem t = trxUnit(u, "Keluar", 1d, akun,
                        "Stasiun RFID" + (nz(keperluan).isEmpty() ? "" : " - " + nz(keperluan)), "");
                if (t != null) { t.setC6(pembawa); this.svc.save(t); }
            }
            ok.add(e);
        }
        LocalDateTime now = LocalDateTime.now();
        this.svc.save(BlimsMasterItem.builder()
                .module(M_KIOSK).status("Selesai")
                .code("SS-" + now.format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")))
                .c1(now.format(ISO)).c2(now.format(DateTimeFormatter.ofPattern("HH:mm:ss")))
                .c3(kembali ? "KEMBALI" : "AMBIL").c4(nz(nama)).c5(nz(badge)).c6(nz(keperluan)).c7(akun)
                .num1((double) ok.size()).num2((double) tolak.size())
                .description(potong("OK: " + String.join(",", ok)
                        + (tolak.isEmpty() ? "" : " | DITOLAK: " + String.join("; ", tolak)), 3900))
                .build());
        if (!ok.isEmpty()) {
            ra.addFlashAttribute("msg", (kembali ? "Terima kasih, " + ok.size() + " barang dikembalikan ke rak."
                    : "Selesai. " + ok.size() + " barang tercatat diambil oleh " + pembawa + "."));
        }
        if (!tolak.isEmpty()) {
            ra.addFlashAttribute("err", tolak.size() + " barang tidak diproses - serahkan ke petugas lab: "
                    + String.join("; ", tolak));
        }
        return back;
    }

    private static String potong(String s, int max) {
        return s == null ? "" : (s.length() <= max ? s : s.substring(0, max - 3) + "...");
    }

    @GetMapping({"/inv/self-service"})
    public String selfService(@RequestParam(required = false) String tgl, Model model, Authentication auth) {
        shell(model, auth, "selfservice");
        String hari = nz(tgl).isEmpty() ? LocalDate.now().format(ISO) : nz(tgl);
        model.addAttribute("tgl", hari);

        /* sesi self-service */
        List<BlimsMasterItem> sesi = new ArrayList<>(this.svc.masters(M_KIOSK));
        sesi.sort(Comparator.comparing(BlimsMasterItem::getId).reversed());
        List<Map<String, Object>> rows = new ArrayList<>();
        int sesiHari = 0, ambilHari = 0, kembaliHari = 0, tolakHari = 0;
        for (BlimsMasterItem s : sesi) {
            boolean hariItu = hari.equals(nz(s.getC1()));
            int n = s.getNum1() == null ? 0 : s.getNum1().intValue();
            int t = s.getNum2() == null ? 0 : s.getNum2().intValue();
            if (hariItu) {
                sesiHari++;
                if ("KEMBALI".equals(nz(s.getC3()))) kembaliHari += n; else ambilHari += n;
                tolakHari += t;
            }
            if (rows.size() >= 200 || !hariItu) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("no", nz(s.getCode()));
            m.put("waktu", nz(s.getC1()) + " " + nz(s.getC2()));
            m.put("mode", "KEMBALI".equals(nz(s.getC3())) ? "Kembali" : "Ambil");
            m.put("nama", nz(s.getC4()).isEmpty() ? "-" : nz(s.getC4()));
            m.put("badge", nz(s.getC5()));
            m.put("keperluan", nz(s.getC6()));
            m.put("akun", nz(s.getC7()));
            m.put("n", n);
            m.put("tolak", t);
            m.put("detail", nz(s.getDescription()));
            m.put("barang", ringkasEpc(nz(s.getDescription())));
            rows.add(m);
        }
        model.addAttribute("sesi", rows);

        /* barang yang sedang di luar rak (status Keluar), paling lama di atas */
        List<Map<String, Object>> dipakai = new ArrayList<>();
        for (BlimsMasterItem it : items()) {
            for (BlimsMasterItem b : batches(it.getId())) {
                if (!"Keluar".equals(statusUnit(b))) continue;
                BlimsMasterItem t = trxTerakhirUnit(b);
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("itemId", it.getId());
                m.put("unitId", b.getId());
                m.put("kode", nz(it.getCode()));
                m.put("nama", nz(it.getName()));
                m.put("epc", nz(b.getC7()));
                m.put("lot", nz(b.getCode())); m.put("volume", nz(b.getName()));
                String sejak = t == null ? "" : nz(t.getC2());
                m.put("sejak", sejak);
                LocalDate d = tgl(sejak);
                long hariKeluar = d == null ? 0 : ChronoUnit.DAYS.between(d, LocalDate.now());
                m.put("hari", hariKeluar);
                m.put("lama", hariKeluar >= 7);
                m.put("pembawa", t == null ? "" : (nz(t.getC6()).isEmpty() ? nz(t.getC4()) : nz(t.getC6())));
                m.put("keperluan", t == null ? "" : nz(t.getC5()));
                dipakai.add(m);
            }
        }
        dipakai.sort(Comparator.comparing(x -> String.valueOf(x.get("sejak"))));
        model.addAttribute("dipakai", dipakai);

        Map<String, Object> k = new LinkedHashMap<>();
        k.put("sesi", sesiHari);
        k.put("ambil", ambilHari);
        k.put("kembali", kembaliHari);
        k.put("tolak", tolakHari);
        k.put("dipakai", dipakai.size());
        model.addAttribute("k", k);
        return "blims/inv-self-service";
    }

    /** "OK: A,B | DITOLAK: ..." -> daftar "KODE nama" barang yang diproses */
    private String ringkasEpc(String detail) {
        String okPart = detail.startsWith("OK: ") ? detail.substring(4) : "";
        int bar = okPart.indexOf(" | ");
        if (bar >= 0) okPart = okPart.substring(0, bar);
        Map<String, Integer> hitung = new LinkedHashMap<>();
        for (String e : okPart.split(",")) {
            if (nz(e).isEmpty()) continue;
            BlimsMasterItem u = unitByEpc(e);
            BlimsMasterItem it = u == null ? null : this.svc.master(u.getParentId());
            String label = it == null ? e : nz(it.getCode()) + " " + nz(it.getName());
            hitung.merge(label, 1, Integer::sum);
        }
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, Integer> en : hitung.entrySet())
            out.add(en.getValue() + "x " + en.getKey());
        return String.join(", ", out);
    }

    /** lonceng header: bahan habis / di bawah minimum / kedaluwarsa */
    @GetMapping({"/inv/api/notifikasi"})
    @org.springframework.web.bind.annotation.ResponseBody
    public Map<String, Object> notifikasi(javax.servlet.http.HttpServletRequest req) {
        String ctx = req.getContextPath();
        List<Map<String, Object>> items = new ArrayList<>();
        for (BlimsMasterItem it : items()) {
            Map<String, Object> r = ringkas(it);
            String kls = String.valueOf(((Map<?, ?>) r.get("tempo")).get("kelas"));
            String judul = r.get("kode") + " - " + r.get("nama");
            String href = ctx + "/inv/item/" + it.getId();
            if (Boolean.TRUE.equals(r.get("habis")))
                items.add(notif(href, judul, "Stok habis", "production_quantity_limits", "#c02626", 0));
            else if (Boolean.TRUE.equals(r.get("dibawahMin")))
                items.add(notif(href, judul, "Stok " + r.get("stok") + " di bawah minimum " + r.get("min"),
                        "trending_down", "#b45309", 1));
            if ("over".equals(kls))
                items.add(notif(href, judul, "Ada unit kedaluwarsa", "event_busy", "#c02626", 0));
            else if ("kritis".equals(kls))
                items.add(notif(href, judul, "Kedaluwarsa " + ((Map<?, ?>) r.get("tempo")).get("label"),
                        "schedule", "#b45309", 2));
        }
        items.sort(Comparator.comparingInt(x -> (Integer) x.get("urut")));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("count", items.size());
        out.put("items", items.size() > 15 ? items.subList(0, 15) : items);
        return out;
    }

    private static Map<String, Object> notif(String href, String title, String meta, String icon, String color, int urut) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("href", href); m.put("title", title); m.put("meta", meta);
        m.put("icon", icon); m.put("color", color); m.put("urut", urut);
        return m;
    }

    /** unit yang sudah keluar dikembalikan ke rak (mis. batal dipakai) */
    @PostMapping({"/inv/unit/{id}/kembali"})
    public String unitKembali(@PathVariable Long id, Principal p, Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem u = this.svc.master(id);
        if (u == null || !M_BATCH.equals(u.getModule())) return "redirect:/inv";
        String back = "redirect:/inv/item/" + u.getParentId() + "?highlight=" + id;
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return back; }
        if (!"Keluar".equals(statusUnit(u))) {
            ra.addFlashAttribute("err", "Hanya unit berstatus Keluar yang bisa dikembalikan ke rak.");
            return back;
        }
        trxUnit(u, "Penyesuaian", 1d, p != null ? p.getName() : "", "Kembali ke rak", "");
        ra.addFlashAttribute("msg", "Unit " + nz(u.getC7()) + " kembali ke rak.");
        return back;
    }

    /** unit dihabiskan/dibuang: keluar dari stok, chip dinonaktifkan (boleh dipakai ulang di Stock In) */
    @PostMapping({"/inv/unit/{id}/habis"})
    public String unitHabisPost(@PathVariable Long id, Principal p, Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem u = this.svc.master(id);
        if (u == null || !M_BATCH.equals(u.getModule())) return "redirect:/inv";
        String back = "redirect:/inv/item/" + u.getParentId() + "?highlight=" + id;
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return back; }
        if (unitHabis(u)) return back;
        String oleh = p != null ? p.getName() : "";
        if (sisaBatch(u) > 0d) trxUnit(u, "Pembuangan", 1d, oleh, "Habis / dibuang", "");
        u.setStatus("Habis");
        this.svc.save(u);
        if (!nz(u.getC7()).isEmpty()) this.rfidSvc.lepasTagUnit(u.getC7(), oleh);
        ra.addFlashAttribute("msg", "Unit " + nz(u.getC7()) + " ditandai habis. Chip-nya dinonaktifkan "
                + "dan bisa dipasang ulang ke barang baru lewat Stock In.");
        return back;
    }

    /* ==================================================================
       Stok Minimum - halaman tersendiri (selaras dengan referensi)
       ================================================================== */
    /* rute /inv/low-stock kini dilayani BlimsInvGudangController (progres PNK / PR) */
    public String lowStock(Model model, Authentication auth) {
        shell(model, auth, "lowstock");
        List<Map<String, Object>> rows = new ArrayList<>();
        for (BlimsMasterItem it : items()) {
            Map<String, Object> r = ringkas(it);
            if (Boolean.TRUE.equals(r.get("habis")) || Boolean.TRUE.equals(r.get("dibawahMin"))) rows.add(r);
        }
        rows.sort(Comparator.comparingDouble(r -> (Double) r.get("stokNum")));
        model.addAttribute("rows", rows);
        return "blims/inv-low-stock";
    }

    /* ==================================================================
       ambil lot FEFO terdekat untuk satu bahan
       ================================================================== */
    private BlimsMasterItem lotFefo(Long itemId) {
        List<BlimsMasterItem> bs = batches(itemId);
        for (BlimsMasterItem b : bs) {
            if (sisaBatch(b) > 0d) return b;
        }
        return null;
    }

    /* ==================================================================
       transaksi
       ================================================================== */
    /* menu dihapus 30-09-2026 atas permintaan user -> kembali ke dashboard */
    @GetMapping({"/inv/trx"})
    public String trxDihapus() {
        return "redirect:/inv";
    }

    @PostMapping({"/inv/trx/save"})
    public String trxSave(@RequestParam Long itemId,
                          @RequestParam String jenis,
                          @RequestParam String jumlah,
                          @RequestParam(required = false) String tanggal,
                          @RequestParam(required = false) Long batchId,
                          @RequestParam(required = false) String keperluan,
                          @RequestParam(required = false) String ket,
                          @RequestParam(required = false) String back,
                          @RequestParam(required = false) String pembawa,
                          Principal p, Authentication auth, RedirectAttributes ra) {
        String backUrl = kembali(back, itemId, "/inv");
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
        /* --- FEFO enforcement (Gelombang 2) --- */
        if ("Keluar".equalsIgnoreCase(nz(jenis)) || "Pembuangan".equalsIgnoreCase(nz(jenis))
                || "Rusak".equalsIgnoreCase(nz(jenis))) {
            double totalStokTersedia = stok(itemId);
            if (jml > totalStokTersedia) {
                ra.addFlashAttribute("err", "Jumlah " + nz(jenis).toLowerCase(Locale.ROOT) + " (" + fmt(jml) + " " + nz(it.getC2())
                        + ") melebihi total stok yang tersedia (" + fmt(totalStokTersedia) + " " + nz(it.getC2()) + ").");
                return backUrl;
            }
            if (batchId == null) {
                BlimsMasterItem lot = lotFefo(itemId);
                if (lot == null) {
                    ra.addFlashAttribute("err", "Bahan " + nz(it.getCode()) + " tidak memiliki batch dengan sisa > 0.");
                    return backUrl;
                }
                batchId = lot.getId();
            } else {
                BlimsMasterItem requestedBatch = this.svc.master(batchId);
                BlimsMasterItem fefoBatch = lotFefo(itemId);
                if (fefoBatch != null && !batchId.equals(fefoBatch.getId())) {
                    String fefoInfo = nz(fefoBatch.getCode()) + " (expired " + nz(fefoBatch.getC2()) + ", remaining " + fmt(sisaBatch(fefoBatch)) + ")";
                    ra.addFlashAttribute("err", "Batch " + nz(requestedBatch.getCode()) + " is not the FEFO lot. Required lot: " + fefoInfo + ".");
                    return backUrl;
                }
            }
        }
        BlimsMasterItem batchCek = null;
        if (batchId != null && batchId > 0) {
            batchCek = this.svc.master(batchId);
            if (batchCek == null || !M_BATCH.equals(batchCek.getModule())) {
                ra.addFlashAttribute("err", "Batch tidak ditemukan."); return backUrl;
            }
            double sisa = sisaBatch(batchCek);
            if (jml > sisa) {
                /*pecah otomatis: ambil sisa batch terdekat, lalu sisanya ke batch berikutnya*/
                double sisaSisa = jml - sisa;
                this.svc.save(BlimsMasterItem.builder()
                        .module(M_TRX).parentId(itemId)
                        .c1(nz(jenis))
                        .c2(nz(tanggal).isEmpty() ? LocalDate.now().format(ISO) : nz(tanggal))
                        .c3(String.valueOf(batchCek.getId()))
                        .c4(p != null ? p.getName() : "")
                        .c5(nz(keperluan))
                        .num1(sisa)
                        .description(nz(ket) + " [FEFO: habiskan batch " + nz(batchCek.getCode()) + " se " + fmt(sisa) + "]")
                        .status("Active").build());
                double sisaSisaSisa = sisaSisa;
while (sisaSisaSisa > 0d) {
                    BlimsMasterItem lotSelanjutnya = lotFefo(itemId);
                    if (lotSelanjutnya != null && !lotSelanjutnya.getId().equals(batchCek.getId())) {
                        double ambil = Math.min(sisaSisaSisa, sisaBatch(lotSelanjutnya));
                        this.svc.save(BlimsMasterItem.builder()
                                .module(M_TRX).parentId(itemId)
                                .c1(nz(jenis))
                                .c2(nz(tanggal).isEmpty() ? LocalDate.now().format(ISO) : nz(tanggal))
                                .c3(String.valueOf(lotSelanjutnya.getId()))
                                .c4(p != null ? p.getName() : "")
                                .c5(nz(keperluan))
                                .num1(ambil)
                                .description(nz(ket) + " [FEFO: sisa " + fmt(ambil) + " dari lot " + nz(lotSelanjutnya.getCode()) + "]")
                                .status("Active").build());
                        sisaSisaSisa -= ambil;
                    } else {
                        break;
                    }
                }
                ra.addFlashAttribute("msg", nz(jenis) + " " + fmt(Math.abs(jml)) + " " + nz(it.getC2())
                        + " untuk " + nz(it.getCode()) + " dicatat (pecah FEFO). Stok sekarang "
                        + fmt(stok(itemId)) + " " + nz(it.getC2()) + "."
                        + izinkanDiGerbang(it, jenis, jml, pembawa, keperluan, p));
                return backUrl;
            }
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
                + fmt(stok(itemId)) + " " + nz(it.getC2()) + "."
                + izinkanDiGerbang(it, jenis, jml, pembawa, keperluan, p));
        return backUrl;
    }

    @PostMapping({"/inv/trx/{id}/delete"})
    public String trxDelete(@PathVariable Long id, @RequestParam(required = false) String back,
                            Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem t = this.svc.master(id);
        if (t == null || !M_TRX.equals(t.getModule())) return "redirect:/inv";
        String backUrl = kembali(back, t.getParentId(), "/inv");
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Transaksi dihapus; stok dihitung ulang dari transaksi yang tersisa.");
        return backUrl;
    }

    /* ==================================================================
       berkas (MSDS / CoA)
       ================================================================== */
    @PostMapping({"/inv/{jenis}/{id}/file"})
    public String fileUpload(@PathVariable String jenis, @PathVariable Long id,
                             @RequestParam("file") MultipartFile file,
                             @RequestParam(required = false) String back,
                             Principal p, Authentication auth, RedirectAttributes ra) {
        String j = nz(jenis).toUpperCase(Locale.ROOT);
        String module = "ITEM".equals(j) ? M_ITEM : ("BATCH".equals(j) ? M_BATCH : null);
        if (module == null) return "redirect:/inv";
        BlimsMasterItem induk = this.svc.master(id);
        if (induk == null || !module.equals(induk.getModule())) return "redirect:/inv";
        Long itemId = "ITEM".equals(j) ? id : induk.getParentId();
        String backUrl = kembali(back, itemId, "/inv/item");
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

    @PostMapping({"/inv/file/{id}/delete"})
    public String fileDelete(@PathVariable Long id, @RequestParam(required = false) String back,
                             Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem f = this.svc.master(id);
        if (f == null || !M_FILE.equals(f.getModule())) return "redirect:/inv";
        Long itemId = null;
        BlimsMasterItem induk = f.getParentId() == null ? null : this.svc.master(f.getParentId());
        if (induk != null) itemId = "ITEM".equalsIgnoreCase(nz(f.getCode())) ? induk.getId() : induk.getParentId();
        String backUrl = kembali(back, itemId, "/inv/item");
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Berkas dihapus.");
        return backUrl;
    }

    /** penyajian berkas module ini - foldernya terpisah dari QMS dan Maintenance */
    @GetMapping({"/inv/file/{id}"})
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
            return "redirect:/inv/item/" + itemId;
        if ("stockin".equalsIgnoreCase(nz(back))) return "redirect:/inv/stock-in";
        if ("stockout".equalsIgnoreCase(nz(back))) return "redirect:/inv/stock-out";
        return "redirect:" + daftar;
    }

    private static String rakLocation(BlimsMasterItem it) {
        String rakId = nz(it.getC7());
        String shelf = nz(it.getC8());
        String posisi = nz(it.getC9());
        if (!rakId.isEmpty()) {
            return rakId + (shelf.isEmpty() ? "" : " - Rak " + shelf) + (posisi.isEmpty() ? "" : " / Posisi " + posisi);
        }
        return nz(it.getC3());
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

    /* ==================================================================
       Lab Assistant / Chatbot AI
       ================================================================== */

    @GetMapping({"/inv/chat"})
    public String chatView(Model model, Authentication auth) {
        shell(model, auth, "chat");
        return "blims/inv-chat";
    }

    @PostMapping({"/inv/chat/send"})
    @org.springframework.web.bind.annotation.ResponseBody
    public ResponseEntity<Map<String, Object>> chatSend(@RequestParam("message") String message,
                                                        Authentication auth) {
        String username = auth != null ? auth.getName() : "Petugas Lab";
        Map<String, Object> resp = this.chatBotSvc.processMessage(message, username);
        return ResponseEntity.ok(resp);
    }

    static String nz(String s) { return s == null ? "" : s.trim(); }
}
