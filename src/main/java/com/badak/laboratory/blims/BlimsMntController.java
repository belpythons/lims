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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
 * Module Maintenance &amp; Calibration — pemeliharaan &amp; kalibrasi peralatan lab.
 *
 * Module BERDIRI SENDIRI seperti QMS dan Manpower &amp; Schedule: bar atas + nav
 * sendiri (mnt-layout.html), dan kartunya di halaman Module Selection diaktifkan
 * (sebelumnya "Coming Soon").
 *
 * Isi (permintaan client, 29 Jul 2026): jadwal PM &amp; kalibrasi, hasil kalibrasi,
 * data kerusakan alat, PM yang terlewat (overdue), dengan status dan informasi
 * pengingat yang cukup rinci — semuanya berpusat pada aset/alat.
 *
 * Semua daftar mulai KOSONG. Register alat, sertifikat kalibrasi, jadwal PM, dan
 * catatan kerusakan adalah data milik client — tidak ada satu baris contoh pun
 * yang dibuat sendiri di sini.
 *
 * TANPA tabel baru — memakai blims_master_item:
 *   MNT_ASSET  : code=kode alat, name=nama alat, c1=merk/tipe, c2=no seri,
 *                c3=lokasi, c4=penanggung jawab, c5=status alat,
 *                c6=tanggal perolehan, description=keterangan
 *   MNT_CAL    : parentId=aset. code=no sertifikat, name=pelaksana kalibrasi,
 *                c1=tanggal kalibrasi, c2=berlaku sampai, c3=hasil,
 *                c4=nilai/ketidakpastian, c5=metode/standar acuan,
 *                c6=status siklus, description=catatan
 *   MNT_PM     : parentId=aset. code=no order, name=uraian pekerjaan,
 *                c1=frekuensi, c2=jadwal berikutnya, c3=tanggal pelaksanaan,
 *                c4=pelaksana, c5=status, c6=hasil, description=catatan
 *   MNT_DAMAGE : parentId=aset. code=no laporan, name=uraian kerusakan,
 *                c1=tanggal lapor, c2=tanggal selesai, c3=status,
 *                c4=pelapor, c5=tindakan perbaikan, c6=teknisi/vendor,
 *                description=catatan
 *   MNT_FILE   : parentId=id rekaman induk, code=jenis induk
 *                (ASSET/CAL/PM/DAMAGE), c1=berkas tersimpan, name=berkas asli,
 *                c3=diunggah oleh, c4=waktu
 */
@Controller
public class BlimsMntController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/mnt/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    static final String M_ASSET = "MNT_ASSET";
    static final String M_CAL = "MNT_CAL";
    static final String M_PM = "MNT_PM";
    static final String M_DMG = "MNT_DAMAGE";
    static final String M_FILE = "MNT_FILE";

    /* revisi51-26sep: empat pilihan status sesuai permintaan. Nilainya padanan
       satu-satu dengan daftar lama yang berbahasa Indonesia, jadi data lama
       dipetakan saat dibaca dan tidak perlu migrasi basis data. */
    static final List<String> STATUS_ASET =
            Arrays.asList("Active", "Under Maintenance", "Out of Service", "Retired");

    /** Status alat lama (Indonesia) -> padanan barunya. */
    static String statusAsetTampil(String raw) {
        String v = nz(raw);
        if (v.isEmpty()) return "Active";
        if (v.equalsIgnoreCase("Aktif")) return "Active";
        if (v.equalsIgnoreCase("Dalam Perbaikan")) return "Under Maintenance";
        if (v.equalsIgnoreCase("Rusak")) return "Out of Service";
        if (v.equalsIgnoreCase("Non-aktif")) return "Retired";
        return v;
    }
    static final List<String> HASIL_CAL = Arrays.asList("Laik Pakai", "Laik dengan Catatan", "Tidak Laik Pakai");
    static final List<String> SIKLUS_CAL = Arrays.asList("Selesai", "Dijadwalkan");
    static final List<String> STATUS_PM = Arrays.asList("Terjadwal", "Selesai", "Ditunda", "Dibatalkan");
    static final List<String> STATUS_DMG = Arrays.asList("Terbuka", "Dalam Perbaikan", "Selesai");

    /** frekuensi PM -> jumlah bulan (0 berarti mingguan / 7 hari) */
    static final Map<String, Integer> FREKUENSI = new LinkedHashMap<>();
    static {
        FREKUENSI.put("Mingguan", 0);
        FREKUENSI.put("Bulanan", 1);
        FREKUENSI.put("2 Bulan", 2);
        FREKUENSI.put("3 Bulan", 3);
        FREKUENSI.put("6 Bulan", 6);
        FREKUENSI.put("Tahunan", 12);
        FREKUENSI.put("2 Tahun", 24);
    }

    private static final DateTimeFormatter ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final BlimsService svc;

    public BlimsMntController(BlimsService svc) {
        this.svc = svc;
    }

    private boolean canWrite(Authentication auth) {
        if (auth == null) return false;
        return auth.getAuthorities().stream().anyMatch(a ->
                a.getAuthority().equals("ROLE_ADMIN")
                        || a.getAuthority().equals("ROLE_MANAGER")
                        || a.getAuthority().equals("ROLE_REVIEWER"));
    }

    private void shell(Model model, Authentication auth, String active) {
        model.addAttribute("menu", BlimsQmsController.menu());
        model.addAttribute("activeCat", "maintenance-manpower");
        model.addAttribute("active", active);
        model.addAttribute("canWrite", canWrite(auth));
        model.addAttribute("statusAset", STATUS_ASET);
        model.addAttribute("hasilCal", HASIL_CAL);
        model.addAttribute("siklusCal", SIKLUS_CAL);
        model.addAttribute("statusPm", STATUS_PM);
        model.addAttribute("statusDmg", STATUS_DMG);
        model.addAttribute("posisiDispo", POSISI_DISPO);
        model.addAttribute("frekuensi", new ArrayList<>(FREKUENSI.keySet()));
        model.addAttribute("lokasiOpsi", new ArrayList<>(BlimsQmsMetodeController.LABS.values()));
    }

    /* ==================================================================
       pengambilan data dasar
       ================================================================== */

    private List<BlimsMasterItem> assets() {
        List<BlimsMasterItem> out = new ArrayList<>(this.svc.masters(M_ASSET));
        out.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getCode()).toUpperCase(Locale.ROOT)));
        return out;
    }

    /** anak satu aset pada module tertentu; kalau assetId null, ambil semua */
    private List<BlimsMasterItem> anak(String module, Long assetId) {
        List<BlimsMasterItem> out = new ArrayList<>();
        for (BlimsMasterItem r : this.svc.masters(module)) {
            if (assetId != null && !assetId.equals(r.getParentId())) continue;
            out.add(r);
        }
        return out;
    }

    /** kalibrasi satu aset, terbaru di atas (berdasarkan tanggal kalibrasi) */
    private List<BlimsMasterItem> kalibrasi(Long assetId) {
        List<BlimsMasterItem> out = anak(M_CAL, assetId);
        out.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC1())).reversed());
        return out;
    }

    /** PM satu aset, jadwal terdekat di atas */
    private List<BlimsMasterItem> pm(Long assetId) {
        List<BlimsMasterItem> out = anak(M_PM, assetId);
        out.sort(Comparator.comparing((BlimsMasterItem x) -> {
            String d = nz(x.getC2());
            return d.isEmpty() ? "9999-99-99" : d;
        }));
        return out;
    }

    /** kerusakan satu aset, laporan terbaru di atas */
    private List<BlimsMasterItem> kerusakan(Long assetId) {
        List<BlimsMasterItem> out = anak(M_DMG, assetId);
        out.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC1())).reversed());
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
       hitung status / pengingat
       ================================================================== */

    /** status jatuh tempo: label yang informatif + kelas warna + sisa hari */
    static Map<String, Object> tempo(String tanggal, String jenis) {
        Map<String, Object> u = new LinkedHashMap<>();
        LocalDate due = tgl(tanggal);
        u.put("tanggal", nz(tanggal));
        if (due == null) {
            u.put("kelas", "belum");
            u.put("sisa", null);
            u.put("label", "kalibrasi".equals(jenis) ? "Belum pernah dikalibrasi" : "Belum dijadwalkan");
            return u;
        }
        /* 15-10: tahun salah ketik di input tanggal (0024, 0018) dulu tampil
           "Kedaluwarsa 731231 hari". Tanggal di luar rentang wajar ditandai saja;
           datanya tidak diubah. */
        if (!tahunWajar(due)) {
            u.put("kelas", "invalid");
            u.put("sisa", null);
            u.put("label", "Tanggal tidak valid");
            return u;
        }
        long sisa = ChronoUnit.DAYS.between(LocalDate.now(), due);
        u.put("sisa", sisa);
        boolean kal = "kalibrasi".equals(jenis);
        /* 15-10 (permintaan Lab): status kalibrasi memakai 4 istilah baku --
           Calibration Valid / Due for Calibration / Calibration Overdue, plus
           Not in Service dari status alat (lihat statusKalibrasi). Kelas warna
           tetap sama supaya hitungan dashboard tidak berubah. */
        if (sisa < 0) {
            u.put("kelas", "over");
            u.put("label", kal ? "Calibration Overdue · " + (-sisa) + " hari" : "Terlewat " + (-sisa) + " hari");
        } else if (sisa == 0) {
            u.put("kelas", "kritis");
            u.put("label", kal ? "Due for Calibration · jatuh tempo hari ini" : "Jatuh tempo hari ini");
        } else if (sisa <= 7) {
            u.put("kelas", "kritis");
            u.put("label", (kal ? "Due for Calibration · " : "") + sisa + " hari lagi");
        } else if (sisa <= HARI_PENGINGAT_KAL) {
            u.put("kelas", "segera");
            u.put("label", (kal ? "Due for Calibration · " : "") + sisa + " hari lagi");
        } else {
            u.put("kelas", "aman");
            u.put("label", (kal ? "Calibration Valid · " : "") + sisa + " hari lagi");
        }
        return u;
    }

    /** Batas "Due for Calibration": sekian hari sebelum jatuh tempo. */
    static final int HARI_PENGINGAT_KAL = 30;

    /** Rentang tahun yang diterima untuk tanggal kalibrasi/PM/kerusakan. */
    static final int TAHUN_MIN = 1990, TAHUN_MAKS = 2100;

    static boolean tahunWajar(LocalDate d) {
        return d == null || (d.getYear() >= TAHUN_MIN && d.getYear() <= TAHUN_MAKS);
    }

    /** Isian tanggal terisi tetapi tak terbaca atau tahunnya di luar rentang wajar. */
    static boolean tanggalSalah(String s) {
        if (nz(s).isEmpty()) return false;
        LocalDate d = tgl(s);
        return d == null || !tahunWajar(d);
    }

    /**
     * Status kalibrasi per alat (satu sumber untuk header detail, katalog, dan
     * jadwal kalibrasi): alat yang tidak Active = "Not in Service", terpisah
     * dari masa berlaku; selain itu label dari {@link #tempo}.
     */
    static Map<String, Object> statusKalibrasi(Map<String, Object> calTempo, String statusAset) {
        String st = statusAsetTampil(statusAset);
        if ("Active".equalsIgnoreCase(st)) return calTempo;
        Map<String, Object> u = new LinkedHashMap<>(calTempo);
        u.put("kelas", "nis");
        u.put("label", "Not in Service · " + st);
        return u;
    }

    /** rangkuman satu aset: kalibrasi terakhir, PM terdekat, kerusakan terbuka */
    /**
     * Ringkasan SELURUH aset (aset + kalibrasi + PM + kerusakan terakhirnya).
     *
     * <p>Dibuka ke level paket supaya tab "Alat &amp; Kalibrasi" pada dashboard QMS
     * ({@code BlimsQmsDashboardTabs}) memakai perhitungan yang sama persis dengan
     * dashboard Maintenance - termasuk {@link #tempo} yang sudah memformat sisa
     * harinya dalam bahasa Indonesia. Menyalin logikanya ke QMS berarti dua
     * salinan yang bisa berbeda diam-diam.
     */
    List<Map<String, Object>> ringkasSemua() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (BlimsMasterItem a : assets()) {
            out.add(ringkas(a));
        }
        return out;
    }

    /**
     * Foto alat: berkas MNT_FILE milik aset yang ditandai c2="FOTO".
     *
     * <p>revisi51-26sep: memakai kembali MNT_FILE yang sudah ada, bukan kolom
     * baru. Penandanya di c2 -- kolom yang masih kosong -- sehingga berkas lain
     * milik aset (manual book, dokumen pendukung) tetap terpisah dari fotonya.
     */
    BlimsMasterItem fotoAset(Long assetId) {
        BlimsMasterItem hasil = null;
        for (BlimsMasterItem f : anak(M_FILE, assetId)) {
            if (!"ASSET".equalsIgnoreCase(nz(f.getCode()))) continue;
            if (!"FOTO".equalsIgnoreCase(nz(f.getC2()))) continue;
            if (hasil == null || nz(f.getC4()).compareTo(nz(hasil.getC4())) > 0) hasil = f;
        }
        return hasil;
    }

    /** Berita acara yang sudah ditandatangani: berkas DAMAGE bertanda c2="TTD". */
    private BlimsMasterItem berkasTtd(Long damageId) {
        for (BlimsMasterItem f : berkas("DAMAGE", damageId))
            if ("TTD".equalsIgnoreCase(nz(f.getC2()))) return f;   /* sudah urut terbaru dulu */
        return null;
    }

    /** Manual book alat: berkas MNT_FILE milik aset yang ditandai c2="MANUAL". */
    BlimsMasterItem manualAset(Long assetId) {
        BlimsMasterItem hasil = null;
        for (BlimsMasterItem f : anak(M_FILE, assetId)) {
            if (!"ASSET".equalsIgnoreCase(nz(f.getCode()))) continue;
            if (!"MANUAL".equalsIgnoreCase(nz(f.getC2()))) continue;
            if (hasil == null || nz(f.getC4()).compareTo(nz(hasil.getC4())) > 0) hasil = f;
        }
        return hasil;
    }

    /* ---------- Tahap 3: penyelarasan kolom PM & Kalibrasi ---------- */

    /** Jenis pekerjaan PM. Admin boleh menambah lewat MNT_REF grup PMTYPE. */
    static final List<String> TIPE_PM_BAKU =
            Arrays.asList("Preventive", "Corrective", "Emergency", "Major Maintenance");

    List<String> tipePm() {
        LinkedHashSet<String> out = new LinkedHashSet<>(TIPE_PM_BAKU);
        for (BlimsMasterItem r : this.svc.masters("MNT_REF")) {
            if ("PMTYPE".equalsIgnoreCase(nz(r.getC1())) && !nz(r.getName()).isEmpty()) {
                out.add(nz(r.getName()));
            }
        }
        return new ArrayList<>(out);
    }

    /**
     * Hasil kalibrasi sebagai PASS/FAIL.
     *
     * <p>Hanya untuk TAMPILAN di halaman detail alat. Nilai aslinya
     * (Laik Pakai / Laik dengan Catatan / Tidak Laik Pakai) tetap tersimpan dan
     * halaman /mnt/calibration tidak disentuh sama sekali.
     */
    static String hasilPassFail(String raw) {
        String v = nz(raw);
        if (v.isEmpty()) return "";
        if (v.equalsIgnoreCase("PASS") || v.equalsIgnoreCase("FAIL")) return v.toUpperCase(Locale.ROOT);
        return v.toLowerCase(Locale.ROOT).startsWith("tidak laik") ? "FAIL" : "PASS";
    }

    /** "Company|PIC" -> {company, pic} */
    static String[] pisahPerusahaanPic(String gabung) {
        String[] bagi = nz(gabung).split("\\|", -1);
        return new String[]{bagi[0].trim(), bagi.length > 1 ? bagi[1].trim() : ""};
    }

    private Map<String, Object> ringkas(BlimsMasterItem a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("kode", nz(a.getCode()));
        m.put("nama", nz(a.getName()));
        m.put("merk", nz(a.getC1()));
        /* revisi51-26sep tahap 2: Model dan Asset Number dulu tergabung di kolom
           "Merk/Tipe". Dipisah ke c7/c8 -- kolom yang masih kosong -- sehingga
           data lama tetap utuh dan tidak ada yang perlu dimigrasi. */
        m.put("model", nz(a.getC7()));
        m.put("assetNo", nz(a.getC8()));
        m.put("seri", nz(a.getC2()));
        m.put("lokasi", nz(a.getC3()));
        m.put("pic", nz(a.getC4()));
        m.put("status", statusAsetTampil(a.getC5()));
        /* foto alat untuk katalog; null berarti kartunya memakai ikon pengganti */
        BlimsMasterItem f = fotoAset(a.getId());
        m.put("fotoId", f == null ? null : f.getId());
        m.put("fotoNama", f == null ? "" : nz(f.getName()));
        m.put("perolehan", nz(a.getC6()));
        m.put("ket", nz(a.getDescription()));

        List<BlimsMasterItem> cs = kalibrasi(a.getId());
        BlimsMasterItem calAkhir = null;
        for (BlimsMasterItem c : cs) {
            if ("Dijadwalkan".equalsIgnoreCase(nz(c.getC6()))) continue;
            calAkhir = c;
            break;
        }
        m.put("calJumlah", cs.size());
        m.put("calAkhir", calAkhir);
        m.put("calTgl", calAkhir == null ? "" : nz(calAkhir.getC1()));
        m.put("calHasil", calAkhir == null ? "" : nz(calAkhir.getC3()));
        m.put("calSertifikat", calAkhir == null ? "" : nz(calAkhir.getCode()));
        m.put("calTempo", tempo(calAkhir == null ? "" : nz(calAkhir.getC2()), "kalibrasi"));
        @SuppressWarnings("unchecked")
        Map<String, Object> ct = (Map<String, Object>) m.get("calTempo");
        m.put("calStatus", statusKalibrasi(ct, a.getC5()));

        BlimsMasterItem pmBerikut = null;
        int pmSelesai = 0;
        List<BlimsMasterItem> ps = pm(a.getId());
        for (BlimsMasterItem p : ps) {
            if ("Selesai".equalsIgnoreCase(nz(p.getC5()))) { pmSelesai++; continue; }
            if ("Dibatalkan".equalsIgnoreCase(nz(p.getC5()))) continue;
            if (pmBerikut == null && !nz(p.getC2()).isEmpty()) pmBerikut = p;
        }
        m.put("pmJumlah", ps.size());
        m.put("pmSelesai", pmSelesai);
        m.put("pmBerikut", pmBerikut);
        m.put("pmUraian", pmBerikut == null ? "" : nz(pmBerikut.getName()));
        m.put("pmTempo", tempo(pmBerikut == null ? "" : nz(pmBerikut.getC2()), "pm"));

        int dmgTerbuka = 0;
        List<BlimsMasterItem> ds = kerusakan(a.getId());
        for (BlimsMasterItem d : ds) if (!"Selesai".equalsIgnoreCase(nz(d.getC3()))) dmgTerbuka++;
        m.put("dmgJumlah", ds.size());
        m.put("dmgTerbuka", dmgTerbuka);
        return m;
    }

    /* ==================================================================
       dashboard
       ================================================================== */
    @GetMapping({"/mnt", "/mnt/"})
    public String dashboard(Model model, Authentication auth, Principal p) {
        shell(model, auth, "dashboard");
        model.addAttribute("displayName", p != null ? p.getName() : "Pengguna");
        model.addAttribute("hariIni", LocalDate.now().format(ISO));

        List<Map<String, Object>> rk = ringkasSemua();

        int aktif = 0, perbaikan = 0, rusak = 0, nonAktif = 0;
        int calBerlaku = 0, calSegera = 0, calKedaluwarsa = 0, calBelum = 0;
        int pmTerjadwal = 0, pmDekat = 0, pmOverdue = 0, pmBelum = 0;
        int dmgTerbuka = 0;
        for (Map<String, Object> r : rk) {
            String st = String.valueOf(r.get("status"));
            if ("Aktif".equalsIgnoreCase(st)) aktif++;
            else if ("Dalam Perbaikan".equalsIgnoreCase(st)) perbaikan++;
            else if ("Rusak".equalsIgnoreCase(st)) rusak++;
            else nonAktif++;

            String ck = String.valueOf(kelas(r.get("calTempo")));
            if ("belum".equals(ck) || "invalid".equals(ck)) calBelum++;
            else if ("over".equals(ck)) calKedaluwarsa++;
            else if ("kritis".equals(ck) || "segera".equals(ck)) calSegera++;
            else calBerlaku++;

            String pk = String.valueOf(kelas(r.get("pmTempo")));
            if ("belum".equals(pk)) pmBelum++;
            else if ("over".equals(pk)) pmOverdue++;
            else if ("kritis".equals(pk)) pmDekat++;
            else pmTerjadwal++;

            dmgTerbuka += (Integer) r.get("dmgTerbuka");
        }
        Map<String, Object> k = new LinkedHashMap<>();
        k.put("aset", rk.size());
        k.put("aktif", aktif);
        k.put("perbaikan", perbaikan);
        k.put("rusak", rusak);
        k.put("nonAktif", nonAktif);
        k.put("calBerlaku", calBerlaku);
        k.put("calSegera", calSegera);
        k.put("calKedaluwarsa", calKedaluwarsa);
        k.put("calBelum", calBelum);
        k.put("pmTerjadwal", pmTerjadwal);
        k.put("pmDekat", pmDekat);
        k.put("pmOverdue", pmOverdue);
        k.put("pmBelum", pmBelum);
        k.put("dmgTerbuka", dmgTerbuka);
        model.addAttribute("k", k);

        /* pengingat: kalibrasi & PM yang sudah terlewat atau jatuh tempo <= 90 hari,
           yang paling mendesak di atas. Aset non-aktif tidak diingatkan. */
        List<Map<String, Object>> ingat = new ArrayList<>();
        for (Map<String, Object> r : rk) {
            if ("Non-aktif".equalsIgnoreCase(String.valueOf(r.get("status")))) continue;
            tambahIngat(ingat, r, "Kalibrasi", "calTempo", String.valueOf(r.get("calSertifikat")));
            tambahIngat(ingat, r, "Preventive Maintenance", "pmTempo", String.valueOf(r.get("pmUraian")));
        }
        ingat.sort(Comparator.comparingLong(x -> (Long) x.get("urut")));
        model.addAttribute("ingat", ingat);

        /* kalibrasi terbaru & kerusakan yang belum selesai */
        List<Map<String, Object>> calBaru = new ArrayList<>();
        for (BlimsMasterItem c : kalibrasi(null)) {
            if (calBaru.size() >= 8) break;
            if ("Dijadwalkan".equalsIgnoreCase(nz(c.getC6()))) continue;
            calBaru.add(barisCal(c));
        }
        model.addAttribute("calBaru", calBaru);

        List<Map<String, Object>> dmgBuka = new ArrayList<>();
        for (BlimsMasterItem d : kerusakan(null))
            if (!"Selesai".equalsIgnoreCase(nz(d.getC3()))) dmgBuka.add(barisDmg(d));
        model.addAttribute("dmgBuka", dmgBuka);

        return "blims/mnt-dashboard";
    }

    /** satu baris pengingat kalau memang perlu diingatkan */
    private void tambahIngat(List<Map<String, Object>> ingat, Map<String, Object> r,
                             String jenis, String kunciTempo, String uraian) {
        Object t = r.get(kunciTempo);
        String kls = String.valueOf(kelas(t));
        Object sisaO = ((Map<?, ?>) t).get("sisa");
        if (sisaO == null) return;                       /* belum ada jadwal: bukan pengingat */
        long sisa = (Long) sisaO;
        if (sisa > 90) return;                           /* masih jauh */
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("assetId", r.get("id"));
        m.put("kode", r.get("kode"));
        m.put("nama", r.get("nama"));
        m.put("lokasi", r.get("lokasi"));
        m.put("pic", r.get("pic"));
        m.put("statusAset", r.get("status"));
        m.put("jenis", jenis);
        m.put("uraian", uraian == null || "null".equals(uraian) ? "" : uraian);
        m.put("tempo", t);
        m.put("kelas", kls);
        m.put("urut", sisa);
        ingat.add(m);
    }

    private Map<String, Object> barisCal(BlimsMasterItem c) {
        BlimsMasterItem a = c.getParentId() == null ? null : this.svc.master(c.getParentId());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("assetId", c.getParentId());
        m.put("asetKode", a == null ? "-" : nz(a.getCode()));
        m.put("asetNama", a == null ? "(aset terhapus)" : nz(a.getName()));
        m.put("lokasi", a == null ? "" : nz(a.getC3()));
        m.put("sertifikat", nz(c.getCode()));
        m.put("pelaksana", nz(c.getName()));
        m.put("tglKal", nz(c.getC1()));
        m.put("berlaku", nz(c.getC2()));
        m.put("hasil", nz(c.getC3()));
        /* PASS/FAIL hanya untuk tampilan; nilai aslinya tetap tersimpan dan
           halaman /mnt/calibration memakainya apa adanya. */
        m.put("passFail", hasilPassFail(c.getC3()));
        m.put("nilai", nz(c.getC4()));
        m.put("acuan", nz(c.getC5()));
        m.put("siklus", nz(c.getC6()).isEmpty() ? "Selesai" : nz(c.getC6()));
        m.put("ket", nz(c.getDescription()));
        m.put("tempo", tempo(nz(c.getC2()), "kalibrasi"));
        m.put("berkas", berkas("CAL", c.getId()));
        return m;
    }

    /* penanda: barisPm diperluas revisi51-26sep */
    private Map<String, Object> barisPm(BlimsMasterItem p) {
        BlimsMasterItem a = p.getParentId() == null ? null : this.svc.master(p.getParentId());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("assetId", p.getParentId());
        m.put("asetKode", a == null ? "-" : nz(a.getCode()));
        m.put("asetNama", a == null ? "(aset terhapus)" : nz(a.getName()));
        m.put("lokasi", a == null ? "" : nz(a.getC3()));
        m.put("order", nz(p.getCode()));
        m.put("uraian", nz(p.getName()));
        m.put("frekuensi", nz(p.getC1()));
        m.put("jadwal", nz(p.getC2()));
        m.put("pelaksanaan", nz(p.getC3()));
        m.put("pelaksana", nz(p.getC4()));
        m.put("status", nz(p.getC5()).isEmpty() ? "Terjadwal" : nz(p.getC5()));
        m.put("hasil", nz(p.getC6()));
        /* revisi51-26sep tahap 3: kolom yang diminta -- End Date, Type,
           Company, dan PIC. Company & PIC berbagi c9 dipisah "|". */
        /* JANGAN pakai kunci "selesai": template dan dasbor PM sudah memakainya
           sebagai boolean (dan meng-cast-nya ke Boolean), jadi menimpanya di sini
           akan menghilangkan End Date atau menjatuhkan halaman PM. */
        m.put("endDate", nz(p.getC7()));
        m.put("tipe", nz(p.getC8()));
        String[] cp = pisahPerusahaanPic(p.getC9());
        m.put("perusahaan", cp[0]);
        m.put("picPm", cp[1]);
        m.put("ket", nz(p.getDescription()));
        boolean selesai = "Selesai".equalsIgnoreCase(nz(p.getC5()))
                || "Dibatalkan".equalsIgnoreCase(nz(p.getC5()));
        m.put("selesai", selesai);
        m.put("tempo", selesai ? tempo("", "pm") : tempo(nz(p.getC2()), "pm"));
        m.put("berkas", berkas("PM", p.getId()));
        return m;
    }

    private Map<String, Object> barisDmg(BlimsMasterItem d) {
        BlimsMasterItem a = d.getParentId() == null ? null : this.svc.master(d.getParentId());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", d.getId());
        m.put("assetId", d.getParentId());
        m.put("asetKode", a == null ? "-" : nz(a.getCode()));
        m.put("asetNama", a == null ? "(aset terhapus)" : nz(a.getName()));
        m.put("lokasi", a == null ? "" : nz(a.getC3()));
        m.put("laporan", nz(d.getCode()));
        m.put("uraian", nz(d.getName()));
        m.put("tglLapor", nz(d.getC1()));
        m.put("tglSelesai", nz(d.getC2()));
        m.put("status", nz(d.getC3()).isEmpty() ? "Terbuka" : nz(d.getC3()));
        m.put("pelapor", nz(d.getC4()));
        m.put("tindakan", nz(d.getC5()));
        m.put("teknisi", nz(d.getC6()));
        m.put("ket", nz(d.getDescription()));
        /* berapa lama alat sudah bermasalah */
        LocalDate mulai = tgl(nz(d.getC1()));
        LocalDate akhir = tgl(nz(d.getC2()));
        Long hari = null;
        if (mulai != null) hari = ChronoUnit.DAYS.between(mulai, akhir == null ? LocalDate.now() : akhir);
        m.put("lamaHari", hari);
        /* revisi54-26sep: Merk dan Nomor Seri TIDAK disalin ke rekaman kerusakan --
           keduanya dibaca langsung dari register alat setiap kali halaman dirender,
           supaya tidak pernah ada dua versi yang isinya berbeda. */
        m.put("merk", a == null ? "" : nz(a.getC1()));
        m.put("seri", a == null ? "" : nz(a.getC2()));
        BlimsMasterItem ttd = berkasTtd(d.getId());
        m.put("ttdId", ttd == null ? null : ttd.getId());
        m.put("ttdNama", ttd == null ? "" : nz(ttd.getName()));
        List<BlimsMasterItem> lampiran = new ArrayList<>();
        for (BlimsMasterItem f : berkas("DAMAGE", d.getId()))
            if (!"TTD".equalsIgnoreCase(nz(f.getC2()))) lampiran.add(f);
        m.put("berkas", lampiran);
        /* #54 disposisi: evidence + penerima disposisi yang sudah tercatat */
        List<Map<String, Object>> ev = evidenceDmg(d, ttd != null);
        boolean lengkap = true;
        List<String> kurang = new ArrayList<>();
        for (Map<String, Object> e : ev)
            if (!Boolean.TRUE.equals(e.get("ok"))) { lengkap = false; kurang.add(String.valueOf(e.get("label"))); }
        m.put("evidence", ev);
        m.put("lengkap", lengkap);
        m.put("kurang", String.join(", ", kurang));
        List<Map<String, Object>> dispo = new ArrayList<>();
        for (BlimsMasterItem x : disposisiDari(d.getId())) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("kode", nz(x.getCode()));
            r.put("posisi", nz(x.getC1()));
            r.put("nama", nz(x.getName()));
            r.put("uid", nz(x.getC2()));
            r.put("email", nz(x.getC3()));
            r.put("waktu", nz(x.getC5()));
            r.put("oleh", nz(x.getC6()));
            r.put("mail", nz(x.getC7()));
            r.put("mailOk", nz(x.getC7()).startsWith("TERKIRIM"));
            dispo.add(r);
        }
        m.put("dispo", dispo);
        return m;
    }

    /* ==================================================================
       register aset
       ================================================================== */
    @GetMapping({"/mnt/asset"})
    public String assetList(@RequestParam(required = false) String q,
                            @RequestParam(required = false) String lokasi,
                            @RequestParam(required = false) String status,
                            @RequestParam(required = false) Long edit,
                            Model model, Authentication auth) {
        shell(model, auth, "asset");
        String cari = nz(q).toLowerCase(Locale.ROOT);
        List<Map<String, Object>> rows = new ArrayList<>();
        List<String> lokasiAda = new ArrayList<>();
        BlimsMasterItem sedangEdit = null;
        for (BlimsMasterItem a : assets()) {
            if (!nz(a.getC3()).isEmpty() && !lokasiAda.contains(nz(a.getC3()))) lokasiAda.add(nz(a.getC3()));
            if (edit != null && edit.equals(a.getId())) sedangEdit = a;
            if (!nz(lokasi).isEmpty() && !nz(lokasi).equalsIgnoreCase(nz(a.getC3()))) continue;
            if (!nz(status).isEmpty()
                    && !nz(status).equalsIgnoreCase(statusAsetTampil(a.getC5()))) continue;
            if (!cari.isEmpty()
                    && !nz(a.getCode()).toLowerCase(Locale.ROOT).contains(cari)
                    && !nz(a.getName()).toLowerCase(Locale.ROOT).contains(cari)
                    && !nz(a.getC1()).toLowerCase(Locale.ROOT).contains(cari)
                    && !nz(a.getC2()).toLowerCase(Locale.ROOT).contains(cari)) continue;
            rows.add(ringkas(a));
        }
        lokasiAda.sort(Comparator.naturalOrder());
        model.addAttribute("rows", rows);
        model.addAttribute("q", nz(q));
        model.addAttribute("lokasi", nz(lokasi));
        model.addAttribute("status", nz(status));
        model.addAttribute("lokasiAda", lokasiAda);
        model.addAttribute("statusAda", STATUS_ASET);
        model.addAttribute("totalAset", this.svc.masters(M_ASSET).size());
        model.addAttribute("edit", sedangEdit);
        return "blims/mnt-asset";
    }

    @GetMapping({"/mnt/asset/{id}"})
    public String assetDetail(@PathVariable Long id, Model model, Authentication auth) {
        BlimsMasterItem a = this.svc.master(id);
        if (a == null || !M_ASSET.equals(a.getModule())) return "redirect:/mnt/asset";
        shell(model, auth, "asset");
        model.addAttribute("a", ringkas(a));
        model.addAttribute("aset", a);
        model.addAttribute("berkasAset", berkas("ASSET", id));
        model.addAttribute("manualAset", manualAset(id));
        model.addAttribute("fotoAset", fotoAset(id));
        model.addAttribute("tipePm", tipePm());

        List<Map<String, Object>> cs = new ArrayList<>();
        for (BlimsMasterItem c : kalibrasi(id)) cs.add(barisCal(c));
        model.addAttribute("cals", cs);

        List<Map<String, Object>> ps = new ArrayList<>();
        for (BlimsMasterItem x : pm(id)) ps.add(barisPm(x));
        model.addAttribute("pms", ps);

        List<Map<String, Object>> ds = new ArrayList<>();
        for (BlimsMasterItem d : kerusakan(id)) ds.add(barisDmg(d));
        model.addAttribute("dmgs", ds);
        return "blims/mnt-asset-detail";
    }

    /* ---------- jenis pekerjaan PM tambahan (admin) ---------- */

    @PostMapping({"/mnt/pmtype/save"})
    public String pmTypeSave(@RequestParam String nama,
                             @RequestParam(required = false) String back,
                             Authentication auth, RedirectAttributes ra) {
        String kembali = nz(back).isEmpty() ? "redirect:/mnt/asset" : "redirect:" + back;
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return kembali; }
        String v = nz(nama);
        if (v.isEmpty()) { ra.addFlashAttribute("err", "Nama jenis pekerjaan wajib diisi."); return kembali; }
        for (String ada : tipePm()) {
            if (ada.equalsIgnoreCase(v)) {
                ra.addFlashAttribute("err", "Jenis pekerjaan \"" + v + "\" sudah ada.");
                return kembali;
            }
        }
        this.svc.save(BlimsMasterItem.builder()
                .module("MNT_REF").c1("PMTYPE").name(v).status("Active").build());
        ra.addFlashAttribute("msg", "Jenis pekerjaan \"" + v + "\" ditambahkan.");
        return kembali;
    }

    @PostMapping({"/mnt/asset/save"})
    public String assetSave(@RequestParam(required = false) Long id,
                            @RequestParam String kode,
                            @RequestParam(required = false) String nama,
                            @RequestParam(required = false) String merk,
                            @RequestParam(required = false) String seri,
                            @RequestParam(required = false) String lokasi,
                            @RequestParam(required = false) String pic,
                            @RequestParam(required = false) String status,
                            @RequestParam(required = false) String perolehan,
                            @RequestParam(required = false) String model,
                            @RequestParam(required = false) String assetNo,
                            @RequestParam(required = false) String ket,
                            @RequestParam(required = false) String back,
                            Authentication auth, RedirectAttributes ra) {
        String backUrl = "redirect:/mnt/asset";
        /* revisi51b-26sep: hasil pengubahan kembali ke halaman asal formulir
           (detail alat) bila dikirim, bukan selalu ke register — keluhan CAA:
           selesai edit dari /mnt/asset/{id} mental ke halaman depan. Nilai back
           dibatasi hanya path /mnt/asset* supaya tidak jadi open redirect. */
        String tujuanEdit = (id != null && nz(back).trim().startsWith("/mnt/asset"))
                ? "redirect:" + nz(back).trim() : backUrl;
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return tujuanEdit; }
        if (nz(kode).isEmpty()) { ra.addFlashAttribute("err", "Kode alat wajib diisi."); return tujuanEdit; }
        BlimsMasterItem a;
        if (id != null) {
            a = this.svc.master(id);
            if (a == null || !M_ASSET.equals(a.getModule())) {
                ra.addFlashAttribute("err", "Aset tidak ditemukan.");
                return backUrl;
            }
        } else {
            for (BlimsMasterItem x : assets())
                if (nz(kode).equalsIgnoreCase(nz(x.getCode()))) {
                    ra.addFlashAttribute("err", "Kode alat " + nz(kode) + " sudah terdaftar.");
                    return backUrl;
                }
            a = BlimsMasterItem.builder().module(M_ASSET).status("Active").build();
        }
        a.setCode(nz(kode));
        a.setName(nz(nama));
        a.setC1(nz(merk));
        a.setC2(nz(seri));
        a.setC3(nz(lokasi));
        a.setC4(nz(pic));
        a.setC5(nz(status).isEmpty() ? "Active" : nz(status));
        a.setC6(nz(perolehan));
        a.setC7(nz(model));
        a.setC8(nz(assetNo));
        a.setDescription(nz(ket));
        BlimsMasterItem tersimpan = this.svc.save(a);
        ra.addFlashAttribute("msg", id != null
                ? "Aset " + nz(kode) + " diperbarui."
                : "Aset " + nz(kode) + " ditambahkan ke register.");
        /* aset baru langsung dibuka detailnya supaya kalibrasi/PM bisa segera diisi;
           hasil pengubahan kembali ke halaman asal formulir (detail alat). */
        return id == null && tersimpan != null
                ? "redirect:/mnt/asset/" + tersimpan.getId()
                : tujuanEdit;
    }

    @PostMapping({"/mnt/asset/{id}/delete"})
    public String assetDelete(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        String backUrl = "redirect:/mnt/asset";
        BlimsMasterItem a = this.svc.master(id);
        if (a == null || !M_ASSET.equals(a.getModule())) return backUrl;
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        /* rekaman anak ikut terhapus supaya tidak ada baris menggantung */
        for (BlimsMasterItem c : kalibrasi(id)) { hapusBerkas("CAL", c.getId()); this.svc.deleteMaster(c.getId()); }
        for (BlimsMasterItem x : pm(id)) { hapusBerkas("PM", x.getId()); this.svc.deleteMaster(x.getId()); }
        for (BlimsMasterItem d : kerusakan(id)) { hapusBerkas("DAMAGE", d.getId()); this.svc.deleteMaster(d.getId()); }
        hapusBerkas("ASSET", id);
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Aset " + nz(a.getCode()) + " beserta rekamannya dihapus.");
        return backUrl;
    }

    private void hapusBerkas(String jenis, Long indukId) {
        for (BlimsMasterItem f : berkas(jenis, indukId)) this.svc.deleteMaster(f.getId());
    }

    /* ==================================================================
       kalibrasi
       ================================================================== */
    @GetMapping({"/mnt/calibration"})
    public String calList(@RequestParam(required = false) String q,
                          @RequestParam(required = false) String kelas,
                          @RequestParam(required = false) String hasil,
                          Model model, Authentication auth) {
        shell(model, auth, "calibration");
        String cari = nz(q).toLowerCase(Locale.ROOT);
        List<Map<String, Object>> rows = new ArrayList<>();
        int over = 0, kritis = 0, segera = 0, aman = 0;
        for (BlimsMasterItem c : kalibrasi(null)) {
            Map<String, Object> m = barisCal(c);
            String kls = String.valueOf(kelas(m.get("tempo")));
            if ("over".equals(kls)) over++;
            else if ("kritis".equals(kls)) kritis++;
            else if ("segera".equals(kls)) segera++;
            else if ("aman".equals(kls)) aman++;
            if (!nz(kelas).isEmpty() && !nz(kelas).equals(kls)) continue;
            if (!nz(hasil).isEmpty() && !nz(hasil).equalsIgnoreCase(String.valueOf(m.get("hasil")))) continue;
            if (!cari.isEmpty()
                    && !String.valueOf(m.get("asetKode")).toLowerCase(Locale.ROOT).contains(cari)
                    && !String.valueOf(m.get("asetNama")).toLowerCase(Locale.ROOT).contains(cari)
                    && !String.valueOf(m.get("sertifikat")).toLowerCase(Locale.ROOT).contains(cari)
                    && !String.valueOf(m.get("pelaksana")).toLowerCase(Locale.ROOT).contains(cari)) continue;
            rows.add(m);
        }
        model.addAttribute("rows", rows);
        model.addAttribute("q", nz(q));
        model.addAttribute("kelas", nz(kelas));
        model.addAttribute("hasil", nz(hasil));
        model.addAttribute("cOver", over);
        model.addAttribute("cKritis", kritis);
        model.addAttribute("cSegera", segera);
        model.addAttribute("cAman", aman);
        model.addAttribute("assets", assets());

        /* revisi52-26sep: Summary Schedule Calibration.
           Dibangun dari rekaman YANG SAMA -- tidak ada salinan data baru yang
           bisa berbeda isinya dengan aslinya.

           SATU BARIS PER ALAT, bukan per sertifikat: permintaannya berbunyi
           "alat mana yang jatuh tempo, kapan, dan statusnya". Mendaftar per
           sertifikat membuat satu alat muncul berkali-kali dan menyulitkan
           membacanya sebagai jadwal.

           Alat yang BELUM PERNAH dikalibrasi ikut ditampilkan. Kalau daftarnya
           diturunkan dari sertifikat saja, alat seperti itu tidak muncul sama
           sekali -- padahal justru itu yang paling perlu ditindak. */
        List<Map<String, Object>> jadwal = new ArrayList<>();
        for (BlimsMasterItem a : assets()) {
            BlimsMasterItem terbaru = null;
            for (BlimsMasterItem c : kalibrasi(a.getId())) {
                if (nz(c.getC2()).isEmpty()) continue;
                if (terbaru == null || nz(c.getC2()).compareTo(nz(terbaru.getC2())) > 0) {
                    terbaru = c;
                }
            }
            Map<String, Object> j = new LinkedHashMap<>();
            j.put("assetId", a.getId());
            j.put("asetKode", nz(a.getCode()));
            j.put("asetNama", nz(a.getName()));
            j.put("lokasi", nz(a.getC3()));
            j.put("adaKalibrasi", terbaru != null);
            j.put("berlaku", terbaru == null ? "" : nz(terbaru.getC2()));
            j.put("sertifikat", terbaru == null ? "" : nz(terbaru.getCode()));
            j.put("tempo", statusKalibrasi(tempo(terbaru == null ? "" : nz(terbaru.getC2()), "kalibrasi"), a.getC5()));
            jadwal.add(j);
        }
        /* Yang paling mendesak di atas: belum pernah dikalibrasi lebih dulu,
           lalu menurut tanggal jatuh temponya. */
        jadwal.sort(Comparator
                .comparing((Map<String, Object> x) -> Boolean.TRUE.equals(x.get("adaKalibrasi")))
                .thenComparing(x -> nz(String.valueOf(x.get("berlaku")))));
        model.addAttribute("jadwal", jadwal);
        return "blims/mnt-calibration";
    }

    @PostMapping({"/mnt/cal/save"})
    public String calSave(@RequestParam(required = false) Long id,
                          @RequestParam Long assetId,
                          @RequestParam(required = false) String sertifikat,
                          @RequestParam(required = false) String pelaksana,
                          @RequestParam(required = false) String tglKal,
                          @RequestParam(required = false) String berlaku,
                          @RequestParam(required = false) String hasil,
                          @RequestParam(required = false) String nilai,
                          @RequestParam(required = false) String acuan,
                          @RequestParam(required = false) String siklus,
                          @RequestParam(required = false) String ket,
                          @RequestParam(required = false) String back,
                          Authentication auth, RedirectAttributes ra) {
        String backUrl = kembali(back, assetId, "/mnt/calibration");
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        BlimsMasterItem a = this.svc.master(assetId);
        if (a == null || !M_ASSET.equals(a.getModule())) {
            ra.addFlashAttribute("err", "Aset tidak ditemukan.");
            return backUrl;
        }
        BlimsMasterItem c;
        if (id != null) {
            c = this.svc.master(id);
            if (c == null || !M_CAL.equals(c.getModule())) {
                ra.addFlashAttribute("err", "Rekaman kalibrasi tidak ditemukan.");
                return backUrl;
            }
        } else {
            c = BlimsMasterItem.builder().module(M_CAL).status("Active").build();
        }
        if (tanggalSalah(tglKal) || tanggalSalah(berlaku)) {
            ra.addFlashAttribute("err", "Tanggal tidak valid (tahun harus " + TAHUN_MIN + "–" + TAHUN_MAKS
                    + "). Periksa Tanggal Kalibrasi dan Berlaku Sampai.");
            return backUrl;
        }
        if (tgl(tglKal) != null && tgl(berlaku) != null && tgl(berlaku).isBefore(tgl(tglKal))) {
            ra.addFlashAttribute("err", "Berlaku Sampai tidak boleh sebelum Tanggal Kalibrasi.");
            return backUrl;
        }
        c.setParentId(assetId);
        c.setCode(nz(sertifikat));
        c.setName(nz(pelaksana));
        c.setC1(nz(tglKal));
        c.setC2(nz(berlaku));
        c.setC3(nz(hasil));
        c.setC4(nz(nilai));
        c.setC5(nz(acuan));
        c.setC6(nz(siklus).isEmpty() ? "Selesai" : nz(siklus));
        c.setDescription(nz(ket));
        this.svc.save(c);
        ra.addFlashAttribute("msg", id != null
                ? "Rekaman kalibrasi diperbarui."
                : "Kalibrasi " + nz(a.getCode()) + " dicatat.");
        return backUrl;
    }

    @PostMapping({"/mnt/cal/{id}/delete"})
    public String calDelete(@PathVariable Long id, @RequestParam(required = false) String back,
                            Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem c = this.svc.master(id);
        if (c == null || !M_CAL.equals(c.getModule())) return "redirect:/mnt/calibration";
        String backUrl = kembali(back, c.getParentId(), "/mnt/calibration");
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        hapusBerkas("CAL", id);
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Rekaman kalibrasi dihapus.");
        return backUrl;
    }

    /* ==================================================================
       preventive maintenance
       ================================================================== */
    @GetMapping({"/mnt/pm"})
    public String pmList(@RequestParam(required = false) String q,
                         @RequestParam(required = false) String kelas,
                         @RequestParam(required = false) String status,
                         Model model, Authentication auth) {
        shell(model, auth, "pm");
        String cari = nz(q).toLowerCase(Locale.ROOT);
        List<Map<String, Object>> rows = new ArrayList<>();
        int over = 0, kritis = 0, segera = 0, aman = 0, selesai = 0;
        for (BlimsMasterItem x : pm(null)) {
            Map<String, Object> m = barisPm(x);
            if ((Boolean) m.get("selesai")) selesai++;
            else {
                String kls = String.valueOf(kelas(m.get("tempo")));
                if ("over".equals(kls)) over++;
                else if ("kritis".equals(kls)) kritis++;
                else if ("segera".equals(kls)) segera++;
                else if ("aman".equals(kls)) aman++;
            }
            if (!nz(kelas).isEmpty()) {
                if ("selesai".equals(nz(kelas))) {
                    if (!(Boolean) m.get("selesai")) continue;
                } else if ((Boolean) m.get("selesai")
                        || !nz(kelas).equals(String.valueOf(kelas(m.get("tempo"))))) continue;
            }
            if (!nz(status).isEmpty() && !nz(status).equalsIgnoreCase(String.valueOf(m.get("status")))) continue;
            if (!cari.isEmpty()
                    && !String.valueOf(m.get("asetKode")).toLowerCase(Locale.ROOT).contains(cari)
                    && !String.valueOf(m.get("asetNama")).toLowerCase(Locale.ROOT).contains(cari)
                    && !String.valueOf(m.get("order")).toLowerCase(Locale.ROOT).contains(cari)
                    && !String.valueOf(m.get("uraian")).toLowerCase(Locale.ROOT).contains(cari)) continue;
            rows.add(m);
        }
        model.addAttribute("rows", rows);
        model.addAttribute("q", nz(q));
        model.addAttribute("kelas", nz(kelas));
        model.addAttribute("status", nz(status));
        model.addAttribute("pOver", over);
        model.addAttribute("pKritis", kritis);
        model.addAttribute("pSegera", segera);
        model.addAttribute("pAman", aman);
        model.addAttribute("pSelesai", selesai);
        model.addAttribute("assets", assets());
        /* revisi53-26sep: Summary Schedule PM.
           Bentuknya sengaja dibuat sama dengan Summary Schedule Calibration
           (#52) supaya kedua halaman seragam, dan alasannya pun sama:

           SATU BARIS PER ALAT, bukan per rekaman PM -- permintaannya berbunyi
           "alat mana yang dijadwalkan, kapan, dan statusnya".

           Alat yang BELUM punya jadwal PM ikut ditampilkan. Kalau daftarnya
           diturunkan dari rekaman PM saja, alat seperti itu tidak muncul sama
           sekali, padahal justru itu yang paling perlu ditindak.

           Dibangun dari rekaman YANG SAMA -- tidak ada salinan data baru. */
        List<Map<String, Object>> jadwalPm = new ArrayList<>();
        for (BlimsMasterItem a : assets()) {
            BlimsMasterItem berikut = null;
            for (BlimsMasterItem x : pm(a.getId())) {
                if (!nz(x.getC3()).isEmpty()) continue;          /* sudah dilaksanakan */
                if (nz(x.getC2()).isEmpty()) continue;           /* tanpa tanggal jadwal */
                if (berikut == null || nz(x.getC2()).compareTo(nz(berikut.getC2())) < 0) {
                    berikut = x;
                }
            }
            Map<String, Object> j = new LinkedHashMap<>();
            j.put("assetId", a.getId());
            j.put("asetKode", nz(a.getCode()));
            j.put("asetNama", nz(a.getName()));
            j.put("lokasi", nz(a.getC3()));
            j.put("adaJadwal", berikut != null);
            j.put("jadwal", berikut == null ? "" : nz(berikut.getC2()));
            j.put("frekuensi", berikut == null ? "" : nz(berikut.getC1()));
            j.put("uraian", berikut == null ? "" : nz(berikut.getName()));
            j.put("tempo", tempo(berikut == null ? "" : nz(berikut.getC2()), "pm"));
            jadwalPm.add(j);
        }
        /* yang paling mendesak di atas: belum punya jadwal lebih dulu */
        jadwalPm.sort(Comparator
                .comparing((Map<String, Object> x) -> Boolean.TRUE.equals(x.get("adaJadwal")))
                .thenComparing(x -> nz(String.valueOf(x.get("jadwal")))));
        model.addAttribute("jadwalPm", jadwalPm);
        model.addAttribute("tipePm", tipePm());
        return "blims/mnt-pm";
    }

    @PostMapping({"/mnt/pm/save"})
    public String pmSave(@RequestParam(required = false) Long id,
                         @RequestParam Long assetId,
                         @RequestParam(required = false) String order,
                         @RequestParam(required = false) String uraian,
                         @RequestParam(required = false) String frek,
                         @RequestParam(required = false) String jadwal,
                         @RequestParam(required = false) String pelaksanaan,
                         @RequestParam(required = false) String pelaksana,
                         @RequestParam(required = false) String status,
                         @RequestParam(required = false) String hasil,
                         @RequestParam(required = false) String selesai,
                         @RequestParam(required = false) String tipe,
                         @RequestParam(required = false) String perusahaan,
                         @RequestParam(required = false) String picPm,
                         @RequestParam(required = false) String ket,
                         @RequestParam(required = false) String back,
                         Authentication auth, RedirectAttributes ra) {
        String backUrl = kembali(back, assetId, "/mnt/pm");
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        BlimsMasterItem a = this.svc.master(assetId);
        if (a == null || !M_ASSET.equals(a.getModule())) {
            ra.addFlashAttribute("err", "Aset tidak ditemukan.");
            return backUrl;
        }
        if (nz(uraian).isEmpty()) {
            ra.addFlashAttribute("err", "Uraian pekerjaan PM wajib diisi.");
            return backUrl;
        }
        BlimsMasterItem p;
        if (id != null) {
            p = this.svc.master(id);
            if (p == null || !M_PM.equals(p.getModule())) {
                ra.addFlashAttribute("err", "Rekaman PM tidak ditemukan.");
                return backUrl;
            }
        } else {
            p = BlimsMasterItem.builder().module(M_PM).status("Active").build();
        }
        if (tanggalSalah(jadwal) || tanggalSalah(pelaksanaan) || tanggalSalah(selesai)) {
            ra.addFlashAttribute("err", "Tanggal tidak valid (tahun harus " + TAHUN_MIN + "–" + TAHUN_MAKS + ").");
            return backUrl;
        }
        p.setParentId(assetId);
        p.setCode(nz(order));
        p.setName(nz(uraian));
        p.setC1(nz(frek));
        p.setC2(nz(jadwal));
        p.setC3(nz(pelaksanaan));
        p.setC4(nz(pelaksana));
        p.setC5(nz(status).isEmpty() ? "Terjadwal" : nz(status));
        p.setC6(nz(hasil));
        /* revisi51-26sep tahap 3: End Date, Type, Company, dan PIC dititipkan ke
           kolom yang masih kosong. Company dan PIC berbagi c9 dipisah "|" --
           pola yang sudah dipakai modul lain (QMS_SUBKEVAL) -- karena hanya
           tersisa tiga kolom untuk empat isian baru. Kolom c1-c6 TIDAK diusik
           supaya halaman /mnt/pm tetap berjalan apa adanya. */
        p.setC7(nz(selesai));
        p.setC8(nz(tipe));
        p.setC9(nz(perusahaan) + "|" + nz(picPm));
        p.setDescription(nz(ket));
        this.svc.save(p);
        ra.addFlashAttribute("msg", id != null ? "Jadwal PM diperbarui." : "Jadwal PM ditambahkan.");
        return backUrl;
    }

    /**
     * Tandai satu PM selesai. Bila diminta, jadwal siklus berikutnya langsung
     * dibuat dari frekuensinya — supaya jadwal PM tidak pernah kosong setelah
     * pekerjaan dikerjakan.
     */
    @PostMapping({"/mnt/pm/{id}/complete"})
    public String pmComplete(@PathVariable Long id,
                             @RequestParam(required = false) String tanggal,
                             @RequestParam(required = false) String pelaksana,
                             @RequestParam(required = false) String hasil,
                             @RequestParam(required = false) String lanjut,
                             @RequestParam(required = false) String back,
                             Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem p = this.svc.master(id);
        if (p == null || !M_PM.equals(p.getModule())) return "redirect:/mnt/pm";
        String backUrl = kembali(back, p.getParentId(), "/mnt/pm");
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }

        String tglSelesai = nz(tanggal).isEmpty() ? LocalDate.now().format(ISO) : nz(tanggal);
        p.setC3(tglSelesai);
        p.setC5("Selesai");
        if (!nz(pelaksana).isEmpty()) p.setC4(nz(pelaksana));
        if (!nz(hasil).isEmpty()) p.setC6(nz(hasil));
        this.svc.save(p);

        String pesan = "PM \"" + nz(p.getName()) + "\" ditandai selesai " + tglSelesai + ".";
        if ("on".equalsIgnoreCase(nz(lanjut)) || "true".equalsIgnoreCase(nz(lanjut))) {
            String berikut = jadwalBerikut(nz(p.getC2()).isEmpty() ? tglSelesai : nz(p.getC2()), nz(p.getC1()));
            if (berikut == null) {
                pesan += " Jadwal berikutnya belum dibuat — frekuensinya belum diisi.";
            } else {
                this.svc.save(BlimsMasterItem.builder()
                        .module(M_PM).status("Active").parentId(p.getParentId())
                        .code(nz(p.getCode())).name(nz(p.getName()))
                        .c1(nz(p.getC1())).c2(berikut).c3("")
                        .c4(nz(p.getC4())).c5("Terjadwal").c6("")
                        .description(nz(p.getDescription()))
                        .build());
                pesan += " Jadwal berikutnya dibuat: " + berikut + ".";
            }
        }
        ra.addFlashAttribute("msg", pesan);
        return backUrl;
    }

    /** tanggal jadwal berikutnya dari tanggal acuan + frekuensi; null bila tak bisa dihitung */
    static String jadwalBerikut(String acuan, String frek) {
        LocalDate d = tgl(acuan);
        Integer bulan = FREKUENSI.get(nz(frek));
        if (d == null || bulan == null) return null;
        LocalDate next = bulan == 0 ? d.plusDays(7L) : d.plusMonths(bulan.longValue());
        return next.format(ISO);
    }

    @PostMapping({"/mnt/pm/{id}/delete"})
    public String pmDelete(@PathVariable Long id, @RequestParam(required = false) String back,
                           Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem p = this.svc.master(id);
        if (p == null || !M_PM.equals(p.getModule())) return "redirect:/mnt/pm";
        String backUrl = kembali(back, p.getParentId(), "/mnt/pm");
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        hapusBerkas("PM", id);
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Jadwal PM dihapus.");
        return backUrl;
    }

    /* ==================================================================
       kerusakan alat
       ================================================================== */
    @GetMapping({"/mnt/damage"})
    public String dmgList(@RequestParam(required = false) String q,
                          @RequestParam(required = false) String status,
                          Model model, Authentication auth) {
        shell(model, auth, "damage");
        String cari = nz(q).toLowerCase(Locale.ROOT);
        List<Map<String, Object>> rows = new ArrayList<>();
        int terbuka = 0, perbaikan = 0, selesai = 0;
        for (BlimsMasterItem d : kerusakan(null)) {
            Map<String, Object> m = barisDmg(d);
            String st = String.valueOf(m.get("status"));
            if ("Terbuka".equalsIgnoreCase(st)) terbuka++;
            else if ("Dalam Perbaikan".equalsIgnoreCase(st)) perbaikan++;
            else selesai++;
            if (!nz(status).isEmpty() && !nz(status).equalsIgnoreCase(st)) continue;
            if (!cari.isEmpty()
                    && !String.valueOf(m.get("asetKode")).toLowerCase(Locale.ROOT).contains(cari)
                    && !String.valueOf(m.get("asetNama")).toLowerCase(Locale.ROOT).contains(cari)
                    && !String.valueOf(m.get("laporan")).toLowerCase(Locale.ROOT).contains(cari)
                    && !String.valueOf(m.get("uraian")).toLowerCase(Locale.ROOT).contains(cari)) continue;
            rows.add(m);
        }
        model.addAttribute("rows", rows);
        model.addAttribute("q", nz(q));
        model.addAttribute("status", nz(status));
        model.addAttribute("dTerbuka", terbuka);
        model.addAttribute("dPerbaikan", perbaikan);
        model.addAttribute("dSelesai", selesai);
        model.addAttribute("assets", assets());
        return "blims/mnt-damage";
    }

    /** Panjang kolom name pada blims_master_item. */
    private static final int BATAS_URAIAN = 250;
    /** Panjang kolom description dan c5. */
    private static final int BATAS_CATATAN = 1000;

    private static String potong(String s, int batas) {
        return s != null && s.length() > batas ? s.substring(0, batas) : s;
    }

    @PostMapping({"/mnt/damage/save"})
    public String dmgSave(@RequestParam(required = false) Long id,
                          @RequestParam Long assetId,
                          @RequestParam(required = false) String laporan,
                          @RequestParam(required = false) String uraian,
                          @RequestParam(required = false) String tglLapor,
                          @RequestParam(required = false) String tglSelesai,
                          @RequestParam(required = false) String status,
                          @RequestParam(required = false) String pelapor,
                          @RequestParam(required = false) String tindakan,
                          @RequestParam(required = false) String teknisi,
                          @RequestParam(required = false) String ket,
                          @RequestParam(required = false) String ubahStatusAset,
                          @RequestParam(required = false) String back,
                          Authentication auth, RedirectAttributes ra) {
        String backUrl = kembali(back, assetId, "/mnt/damage");
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        BlimsMasterItem a = this.svc.master(assetId);
        if (a == null || !M_ASSET.equals(a.getModule())) {
            ra.addFlashAttribute("err", "Aset tidak ditemukan.");
            return backUrl;
        }
        if (nz(uraian).isEmpty()) {
            ra.addFlashAttribute("err", "Uraian kerusakan wajib diisi.");
            return backUrl;
        }
        BlimsMasterItem d;
        if (id != null) {
            d = this.svc.master(id);
            if (d == null || !M_DMG.equals(d.getModule())) {
                ra.addFlashAttribute("err", "Catatan kerusakan tidak ditemukan.");
                return backUrl;
            }
        } else {
            d = BlimsMasterItem.builder().module(M_DMG).status("Active").build();
        }
        if (tanggalSalah(tglLapor) || tanggalSalah(tglSelesai)) {
            ra.addFlashAttribute("err", "Tanggal tidak valid (tahun harus " + TAHUN_MIN + "–" + TAHUN_MAKS + ").");
            return backUrl;
        }
        String st =nz(status).isEmpty() ? "Terbuka" : nz(status);
        /* revisi54-26sep: kolom name hanya 250 karakter -- dipakai bersama 16+ modul,
           jadi melebarkannya bukan perkara halaman ini. Uraian yang kepanjangan dulu
           membuat simpan berakhir di halaman galat 500 tanpa penjelasan apa pun;
           sekarang dipotong dan pengguna diberi tahu, sisanya ditaruh di Catatan. */
        String judul = nz(uraian);
        String sisa = nz(ket);
        if (judul.length() > BATAS_URAIAN) {
            /* mundur ke spasi terdekat supaya potongannya tidak mengiris kata */
            int potong = judul.lastIndexOf(' ', BATAS_URAIAN);
            if (potong < BATAS_URAIAN / 2) potong = BATAS_URAIAN;
            sisa = (judul.substring(potong).trim() + " " + sisa).trim();
            judul = judul.substring(0, potong).trim();
            ra.addFlashAttribute("err", "Uraian kerusakan melebihi " + BATAS_URAIAN
                    + " karakter. Kelebihannya dipindahkan ke kolom Catatan.");
        }
        if (sisa.length() > BATAS_CATATAN) sisa = sisa.substring(0, BATAS_CATATAN);
        d.setParentId(assetId);
        d.setCode(nz(laporan));
        d.setName(judul);
        d.setC1(nz(tglLapor).isEmpty() ? LocalDate.now().format(ISO) : nz(tglLapor));
        d.setC2(nz(tglSelesai));
        d.setC3(st);
        d.setC4(nz(pelapor));
        d.setC5(potong(nz(tindakan), BATAS_CATATAN));
        d.setC6(nz(teknisi));
        d.setDescription(sisa);
        this.svc.save(d);

        String pesan = id != null ? "Catatan kerusakan diperbarui." : "Kerusakan dicatat.";
        /* status alat boleh ikut disesuaikan — dibuat opsional, bukan otomatis,
           supaya tidak mengubah data aset tanpa sepengetahuan pengguna. */
        if ("on".equalsIgnoreCase(nz(ubahStatusAset)) || "true".equalsIgnoreCase(nz(ubahStatusAset))) {
            String stAset = "Selesai".equalsIgnoreCase(st) ? "Aktif"
                    : ("Dalam Perbaikan".equalsIgnoreCase(st) ? "Dalam Perbaikan" : "Rusak");
            a.setC5(stAset);
            this.svc.save(a);
            pesan += " Status alat diubah menjadi " + stAset + ".";
        }
        ra.addFlashAttribute("msg", pesan);
        return backUrl;
    }

    /**
     * Berita Acara Kerusakan Alat sebagai PDF (revisi #54).
     *
     * <p>Disusun dari rekaman kerusakan yang SUDAH tersimpan -- isi formulir dan
     * isi PDF karena itu pasti sama, tidak ada jalur kedua yang bisa berbeda.
     */
    @GetMapping({"/mnt/damage/{id}/pdf"})
    public Object dmgPdf(@PathVariable Long id, RedirectAttributes ra) {
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !M_DMG.equals(d.getModule())) {
            ra.addFlashAttribute("err", "Catatan kerusakan tidak ditemukan.");
            return "redirect:/mnt/damage";
        }
        BlimsMasterItem a = d.getParentId() == null ? null : this.svc.master(d.getParentId());
        byte[] isi;
        try {
            isi = BeritaAcaraPdf.buat(a, d);
        } catch (Exception e) {
            ra.addFlashAttribute("err", "Berkas PDF gagal disusun: " + e.getMessage());
            return "redirect:/mnt/damage";
        }
        String nama = "berita-acara-kerusakan-"
                + (a == null ? "alat" : nz(a.getCode()).replaceAll("[^A-Za-z0-9._-]", "-"))
                + "-" + id + ".pdf";
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_PDF);
        h.setContentLength(isi.length);
        h.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nama + "\"");
        return new ResponseEntity<byte[]>(isi, h, org.springframework.http.HttpStatus.OK);
    }

    @PostMapping({"/mnt/damage/{id}/delete"})
    public String dmgDelete(@PathVariable Long id, @RequestParam(required = false) String back,
                            Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !M_DMG.equals(d.getModule())) return "redirect:/mnt/damage";
        String backUrl = kembali(back, d.getParentId(), "/mnt/damage");
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        hapusBerkas("DAMAGE", id);
        for (BlimsMasterItem x : disposisiDari(id)) this.svc.deleteMaster(x.getId());
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Catatan kerusakan dihapus.");
        return backUrl;
    }


    /* ==================================================================
       disposisi berita acara kerusakan (#54, 28 Sep 2026)

       Begitu evidence berita acara lengkap, catatan kerusakan bisa
       didisposisikan ke TIGA posisi sekaligus: Analyst Daily, Supervisor, dan
       Chemist. Nama pegawai dipilih dari direktori LDAP (konfigurasi ala
       TaskMan v2, BlimsLdapDirektori) - alamat surel diambil ULANG dari LDAP di
       server berdasarkan uid, bukan dipercaya dari isian peramban.

       MNT_DISPO : parentId=kerusakan, code=kode posisi, name=nama pegawai,
                   c1=label posisi, c2=uid LDAP, c3=surel, c4=NIK (badgeUser),
                   c5=waktu disposisi, c6=oleh, c7=status surel,
                   description=catatan disposisi
       ================================================================== */
    static final String M_DISPO = "MNT_DISPO";

    /** {kode, label} - urutan inilah urutan tampil di form dan di tabel. */
    static final String[][] POSISI_DISPO = {
        {"ANALYST_DAILY", "Analyst Daily"},
        {"SUPERVISOR", "Supervisor"},
        {"CHEMIST", "Chemist"},
    };

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private BlimsLdapDirektori direktori;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private BlimsMntDisposisiMail dispoMail;

    /**
     * Daftar evidence berita acara. Disposisi hanya boleh bila SEMUANYA terpenuhi.
     * Diekstrak static supaya bisa diuji tanpa basis data.
     */
    static List<Map<String, Object>> evidenceDmg(BlimsMasterItem d, boolean adaTtd) {
        List<Map<String, Object>> out = new ArrayList<>();
        out.add(bukti("Uraian kerusakan", !nz(d.getName()).isEmpty()));
        out.add(bukti("Tanggal lapor", !nz(d.getC1()).isEmpty()));
        out.add(bukti("Pelapor", !nz(d.getC4()).isEmpty()));
        out.add(bukti("Berita acara bertanda tangan diunggah", adaTtd));
        return out;
    }

    private static Map<String, Object> bukti(String label, boolean ok) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("label", label);
        m.put("ok", ok);
        return m;
    }

    private List<BlimsMasterItem> disposisiDari(Long damageId) {
        List<BlimsMasterItem> out = new ArrayList<>();
        List<BlimsMasterItem> semua = this.svc.children(M_DISPO, damageId);
        if (semua == null) return out;
        for (String[] ps : POSISI_DISPO)
            for (BlimsMasterItem x : semua)
                if (ps[0].equals(nz(x.getCode()))) out.add(x);
        return out;
    }

    @GetMapping({"/mnt/api/ldap/cari"})
    @org.springframework.web.bind.annotation.ResponseBody
    public ResponseEntity<?> ldapCari(@RequestParam(required = false) String q, Authentication auth) {
        if (!canWrite(auth)) return ResponseEntity.status(403).build();
        if (this.direktori == null) return ResponseEntity.ok(new ArrayList<Object>());
        return ResponseEntity.ok(this.direktori.cari(q, 15));
    }

    @PostMapping({"/mnt/damage/{id}/disposisi"})
    public String dmgDisposisi(@PathVariable Long id,
                               @RequestParam Map<String, String> form,
                               Principal p, Authentication auth, RedirectAttributes ra) {
        String backUrl = "redirect:/mnt/damage";
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !M_DMG.equals(d.getModule())) {
            ra.addFlashAttribute("err", "Catatan kerusakan tidak ditemukan.");
            return backUrl;
        }
        BlimsMasterItem ttd = berkasTtd(id);
        List<String> kurang = new ArrayList<>();
        for (Map<String, Object> e : evidenceDmg(d, ttd != null))
            if (!Boolean.TRUE.equals(e.get("ok"))) kurang.add(String.valueOf(e.get("label")));
        if (!kurang.isEmpty()) {
            ra.addFlashAttribute("err", "Disposisi belum bisa: evidence belum lengkap (" + String.join(", ", kurang) + ").");
            return backUrl;
        }
        if (this.direktori == null) {
            ra.addFlashAttribute("err", "Direktori LDAP tidak tersedia.");
            return backUrl;
        }
        /* pastikan ketiga posisi terisi dan setiap uid benar-benar ada di LDAP */
        List<Map<String, String>> pilihan = new ArrayList<>();
        for (String[] ps : POSISI_DISPO) {
            String uid = nz(form.get("uid_" + ps[0]));
            if (uid.isEmpty()) {
                ra.addFlashAttribute("err", "Pilih pegawai untuk posisi " + ps[1] + " dari hasil pencarian LDAP.");
                return backUrl;
            }
            Map<String, String> org = this.direktori.cariUid(uid);
            if (org == null) {
                ra.addFlashAttribute("err", "Pegawai '" + uid + "' untuk posisi " + ps[1]
                        + " tidak ditemukan di LDAP (atau LDAP sedang tidak terjangkau).");
                return backUrl;
            }
            pilihan.add(org);
        }

        String oleh = p != null ? p.getName() : "system";
        String catatan = potong(nz(form.get("catatan")), BATAS_CATATAN);
        String waktu = LocalDateTime.now().format(STAMP);
        Map<String, Object> ba = barisDmg(d);
        File berkasTtd = Paths.get(DIR).resolve(nz(ttd.getC1())).normalize().toFile();

        /* disposisi ulang MENGGANTIKAN yang lama (penerima bisa diganti) */
        for (BlimsMasterItem lama : disposisiDari(id)) this.svc.deleteMaster(lama.getId());

        List<String> ringkas = new ArrayList<>();
        for (int i = 0; i < POSISI_DISPO.length; i++) {
            String[] ps = POSISI_DISPO[i];
            Map<String, String> org = pilihan.get(i);
            String st = this.dispoMail == null ? "MATI (layanan surel tidak ada)"
                    : this.dispoMail.kirim(ps[1], org, ba, berkasTtd, nz(ttd.getName()), oleh, catatan);
            this.svc.save(BlimsMasterItem.builder()
                    .module(M_DISPO).parentId(id).code(ps[0])
                    .name(potong(org.get("nama"), BATAS_URAIAN))
                    .c1(ps[1]).c2(org.get("uid")).c3(org.get("email")).c4(org.get("nik"))
                    .c5(waktu).c6(oleh).c7(potong(st, 200))
                    .description(catatan)
                    .status("Active").build());
            ringkas.add(ps[1] + ": " + org.get("nama") + " [" + st + "]");
        }
        ra.addFlashAttribute("msg", "Disposisi tersimpan. " + String.join(" · ", ringkas));
        return backUrl;
    }

    /* ==================================================================
       berkas lampiran
       ================================================================== */
    @PostMapping({"/mnt/{jenis}/{id}/file"})
    public String fileUpload(@PathVariable String jenis, @PathVariable Long id,
                             @RequestParam("file") MultipartFile file,
                             @RequestParam(required = false) String subjenis,
                             @RequestParam(required = false) String namaDok,
                             @RequestParam(required = false) String back,
                             Principal p, Authentication auth, RedirectAttributes ra) {
        String j = nz(jenis).toUpperCase(Locale.ROOT);
        String module = moduleDari(j);
        if (module == null) return "redirect:/mnt";
        BlimsMasterItem induk = this.svc.master(id);
        if (induk == null || !module.equals(induk.getModule())) return "redirect:/mnt";
        Long assetId = "ASSET".equals(j) ? id : induk.getParentId();
        String backUrl = kembali(back, assetId, halamanDari(j));
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        String stored = simpan(file, "mnt-" + j.toLowerCase(Locale.ROOT), ra);
        if (stored == null) return backUrl;
        this.svc.save(BlimsMasterItem.builder()
                .module(M_FILE).parentId(id).code(j)
                .c2(nz(subjenis).toUpperCase(Locale.ROOT))
                .name(file.getOriginalFilename()).c1(stored)
                .c3(p != null ? p.getName() : "system")
                .c4(LocalDateTime.now().format(STAMP))
                /* 15-10: nama dokumen opsional (Manual Book / Berkas Alat) */
                .description(nz(namaDok).length() > 200 ? nz(namaDok).substring(0, 200) : nz(namaDok))
                .status("Active").build());
        ra.addFlashAttribute("msg", "Berkas diunggah.");
        return backUrl;
    }

    @PostMapping({"/mnt/file/{id}/delete"})
    public String fileDelete(@PathVariable Long id, @RequestParam(required = false) String back,
                             Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem f = this.svc.master(id);
        if (f == null || !M_FILE.equals(f.getModule())) return "redirect:/mnt";
        String j = nz(f.getCode()).toUpperCase(Locale.ROOT);
        Long assetId = null;
        BlimsMasterItem induk = f.getParentId() == null ? null : this.svc.master(f.getParentId());
        if (induk != null) assetId = "ASSET".equals(j) ? induk.getId() : induk.getParentId();
        String backUrl = kembali(back, assetId, halamanDari(j));
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Berkas dihapus.");
        return backUrl;
    }

    /** penyajian berkas module ini — folder unggahannya terpisah dari QMS */
    @GetMapping({"/mnt/file/{id}"})
    public ResponseEntity<?> fileServe(@PathVariable Long id,
                                       @RequestParam(required = false, defaultValue = "false") boolean download,
                                       Authentication auth) {
        if (auth == null) return ResponseEntity.status(401).build();
        BlimsMasterItem f = this.svc.master(id);
        if (f == null || !M_FILE.equals(f.getModule())) return ResponseEntity.notFound().build();
        Path p = Paths.get(DIR).resolve(nz(f.getC1())).normalize();
        /* jangan biarkan nama berkas keluar dari folder unggahan */
        if (!p.startsWith(Paths.get(DIR).normalize()) || !Files.exists(p)) return ResponseEntity.notFound().build();
        String fn = nz(f.getName()).isEmpty() ? p.getFileName().toString() : nz(f.getName());
        /* lihat-foto-08okt: gambar dan PDF disajikan dengan tipe yang benar supaya Preview menampilkannya;
           jenis lain (HTML, dsb.) tidak pernah inline. */
        MediaType langsung = BlimsPreviewKonversi.tipeLangsung(fn);
        MediaType mt = langsung != null ? langsung : MediaType.APPLICATION_OCTET_STREAM;
        String disp = (!download && langsung != null ? "inline" : "attachment")
                + "; filename=\"" + fn.replace("\"", "") + "\"";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disp)
                .contentType(mt)
                .body(new FileSystemResource(p.toFile()));
    }

    private static String moduleDari(String jenis) {
        switch (jenis) {
            case "ASSET":  return M_ASSET;
            case "CAL":    return M_CAL;
            case "PM":     return M_PM;
            case "DAMAGE": return M_DMG;
            default:       return null;
        }
    }

    private static String halamanDari(String jenis) {
        switch (jenis) {
            case "CAL":    return "/mnt/calibration";
            case "PM":     return "/mnt/pm";
            case "DAMAGE": return "/mnt/damage";
            default:       return "/mnt/asset";
        }
    }

    /* ==================================================================
       util
       ================================================================== */

    /** back=asset -> kembali ke halaman detail aset, selain itu ke halaman daftar */
    private static String kembali(String back, Long assetId, String daftar) {
        if ("asset".equalsIgnoreCase(nz(back)) && assetId != null)
            return "redirect:/mnt/asset/" + assetId;
        /* unggah-foto-07okt: unggah dari katalog Register Alat kembali ke saringan
           dan kartu yang sama (?q=..#alat-ID), bukan ke halaman 1. Hanya jalur
           lokal /mnt/asset yang diterima supaya tidak bisa jadi open redirect. */
        String b = nz(back).trim();
        if (b.startsWith("/mnt/asset") && !b.contains("//") && !b.contains("\\")
                && b.indexOf('\r') < 0 && b.indexOf('\n') < 0)
            return "redirect:" + b;
        return "redirect:" + daftar;
    }

    private static Object kelas(Object tempo) {
        return tempo instanceof Map ? ((Map<?, ?>) tempo).get("kelas") : "belum";
    }

    /** terima yyyy-MM-dd (input type=date) maupun dd/MM/yyyy; null bila tidak terbaca */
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
        } catch (RuntimeException e) {
            return null;
        }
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
