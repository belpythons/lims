package com.badak.laboratory.blims;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Master Parameter Uji (Administration &rarr; Master Parameter).
 *
 * KENAPA HALAMAN INI ADA
 * ---------------------
 * Master parameter uji (blims_master_item module "TEST") masih memuat sisa data
 * contoh dari vendor aplikasi asli - CANNABINOIDS, BLOOD-CBC, MASTITIS, dan
 * sederet nama pestisida - yang jelas bukan parameter Laboratorium Badak LNG.
 * Baris-baris itu ikut tampil di daftar Validasi &amp; Verifikasi, Estimasi
 * Ketidakpastian, dan dropdown Runsheet.
 *
 * MENGHAPUSNYA TIDAK DILAKUKAN. Yang dipakai adalah menonaktifkan: barisnya
 * tetap ada di database, hanya disembunyikan dari daftar pilihan, dan bisa
 * diaktifkan lagi kapan saja dari halaman ini. Alasannya:
 *
 *   - Pencarian nama/satuan parameter di seluruh aplikasi bekerja dengan
 *     mencocokkan KODE (`masters("TEST")` lalu filter by code). Baris yang
 *     dinonaktifkan tetap ditemukan pencarian itu, sehingga sampel lama tetap
 *     menampilkan nama, satuan, dan batas spesifikasinya seperti semula.
 *   - Kalau dihapus, informasi itu hilang permanen dan tidak bisa dikembalikan.
 *
 * Halaman ini juga memperlihatkan PEMAKAIAN tiap parameter - berapa hasil uji
 * sampel yang memakainya dan substance mana yang mendaftarkannya - supaya
 * terlihat jelas mana yang aman dinonaktifkan dan mana yang tidak boleh
 * disentuh. Hanya untuk ROLE_ADMIN.
 *
 * 13 Okt 2026: halaman ini juga jadi tempat TERPUSAT mendaftarkan sample point
 * + parameter + spesifikasi + TAT (tab "Daftar Parameter", tombol New Register).
 * Endpoint master generik menolak SUBSTANCE/TEST/SPSPEC
 * (BlimsController.masterTerpusat), jadi hanya admin lewat sini yang bisa.
 */
@Controller
public class BlimsParamAdminController {

    static final String MOD = "TEST";

    private final BlimsService svc;
    private final BlimsSpecTitik specTitik;

    public BlimsParamAdminController(BlimsService svc, BlimsSpecTitik specTitik) {
        this.svc = svc;
        this.specTitik = specTitik;
    }

    /** Penanda SUBSTANCE.c8: sample point didaftarkan lewat Master Parameter (New Register). */
    static final String TANDA_MP = "MP";

    /** Pilihan Sample Area bawaan (sama dengan pilihan lama di pemilih Substance). */
    static final List<String> AREA_BAWAAN = java.util.Arrays.asList(
            "Process Train", "Utilities", "Storage, Loading & Marine", "Others");

    /* =====================================================================
       DAFTAR TERPUSAT (13 Okt 2026)
       Satu baris = satu parameter pada satu sample point. Kolom sample point
       (Sample Type, Sample Area, Plant, Train, Unit, Sub Unit) ada di master
       SUBSTANCE (c1, c6, c3, c7, c4, c5), daftar parameter titik di c2,
       nama & satuan parameter di master TEST, spesifikasi & TAT per titik di
       SPSPEC (BlimsSpecTitik).
       ===================================================================== */
    private void isiDaftar(Model model, boolean tampilLama) {
        Map<String, BlimsMasterItem> testPerKode = new LinkedHashMap<>();
        for (BlimsMasterItem x : this.svc.masters(MOD)) {
            if (!nz(x.getCode()).isEmpty()) testPerKode.put(nz(x.getCode()).toUpperCase(Locale.ROOT), x);
        }
        Map<String, BlimsMasterItem> spec = this.specTitik.peta();
        /* 14-10: tautan Method (QMS_METODE), Verifikasi/Validasi (QMS_VV),
           Ketidakpastian (QMS_KP) per baris master. */
        Map<String, String> labelVv = new LinkedHashMap<>(), labelKp = new LinkedHashMap<>();
        List<Map<String, String>> opsiVv = new ArrayList<>(), opsiKp = new ArrayList<>(), opsiMetode = new ArrayList<>();
        for (BlimsMasterItem v : this.svc.masters("QMS_VV")) {
            String lbl = nz(v.getC1()).isEmpty() ? nz(v.getName()) : nz(v.getC1()) + " - " + nz(v.getName());
            labelVv.put(String.valueOf(v.getId()), lbl);
            opsiVv.add(opsi(String.valueOf(v.getId()), lbl, nz(v.getCode())));
        }
        for (BlimsMasterItem k : this.svc.masters("QMS_KP")) {
            String u = nz(k.getC4()).isEmpty() ? "" : " (U = " + nz(k.getC4()) + (nz(k.getC6()).isEmpty() ? "" : " " + nz(k.getC6())) + ")";
            labelKp.put(String.valueOf(k.getId()), nz(k.getName()) + u);
            opsiKp.add(opsi(String.valueOf(k.getId()), nz(k.getName()) + u, nz(k.getCode())));
        }
        for (BlimsMasterItem m : this.svc.masters(BlimsParamMapping.MODUL_SUMBER_METODE)) {
            if (nz(m.getCode()).isEmpty() || "Inactive".equalsIgnoreCase(nz(m.getStatus()))) continue;
            opsiMetode.add(opsi(nz(m.getCode()), nz(m.getCode()) + " - " + nz(m.getName()), nz(m.getC1())));
        }
        List<BlimsMasterItem> titik = new ArrayList<>(this.svc.masters("SUBSTANCE"));
        titik.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC1()).toUpperCase(Locale.ROOT))
                .thenComparing(x -> nz(x.getC6()).toUpperCase(Locale.ROOT))
                .thenComparing(x -> nz(x.getC3()).toUpperCase(Locale.ROOT))
                .thenComparing(x -> nz(x.getCode()).toUpperCase(Locale.ROOT)));

        List<Map<String, Object>> daftar = new ArrayList<>();
        Set<String> area = new LinkedHashSet<>(AREA_BAWAAN);
        Set<String> plant = new java.util.TreeSet<>(), train = new java.util.TreeSet<>(),
                unit = new java.util.TreeSet<>(), subUnit = new java.util.TreeSet<>();
        int jmlTitik = 0, jmlSpecTitik = 0, jmlLama = 0;
        for (BlimsMasterItem s : titik) {
            String kodeTitik = nz(s.getCode());
            if (kodeTitik.isEmpty()) continue;
            jmlTitik++;
            if (!nz(s.getC6()).isEmpty()) area.add(nz(s.getC6()));
            if (!nz(s.getC3()).isEmpty()) plant.add(nz(s.getC3()));
            if (!nz(s.getC7()).isEmpty()) train.add(nz(s.getC7()));
            if (!nz(s.getC4()).isEmpty()) unit.add(nz(s.getC4()));
            if (!nz(s.getC5()).isEmpty()) subUnit.add(nz(s.getC5()));
            /* "Dikosongkan dulu" (permintaan Lab 13-10): bawaan hanya titik yang
               didaftarkan lewat New Register (c8 = MP). Titik lama TIDAK dihapus --
               dipakai sample lama & jadwal rutin -- hanya disembunyikan (?lama=1). */
            if (!tampilLama && !TANDA_MP.equals(nz(s.getC8()))) {
                jmlLama++;
                jmlTitik--;
                continue;
            }
            List<String> kodeParam = new ArrayList<>();
            for (String raw : nz(s.getC2()).split(",")) {
                String c = nz(raw);
                if (!c.isEmpty() && !kodeParam.contains(c)) kodeParam.add(c);
            }
            if (kodeParam.isEmpty()) kodeParam.add("");   // titik tanpa parameter tetap tampil
            for (String kp : kodeParam) {
                BlimsMasterItem tm = kp.isEmpty() ? null : testPerKode.get(kp.toUpperCase(Locale.ROOT));
                BlimsMasterItem sp = kp.isEmpty() ? null : spec.get(BlimsSpecTitik.kunci(kodeTitik, kp));
                boolean specSendiri = sp != null && (sp.getNum1() != null || sp.getNum2() != null);
                Map<String, Object> r = new LinkedHashMap<>();
                r.put("subId", s.getId());
                r.put("sampleType", nz(s.getC1()));
                r.put("area", nz(s.getC6()));
                r.put("plant", nz(s.getC3()));
                r.put("train", nz(s.getC7()));
                r.put("unit", nz(s.getC4()));
                r.put("code", kodeTitik);
                r.put("namaTitik", nz(s.getName()));
                r.put("subUnit", nz(s.getC5()));
                r.put("paramCode", kp);
                r.put("paramName", tm == null ? "" : nz(tm.getName()));
                r.put("satuan", tm == null ? "" : nz(tm.getC4()));
                r.put("min", specSendiri ? trim(sp.getNum1()) : "");
                r.put("max", specSendiri ? trim(sp.getNum2()) : "");
                r.put("spec", specSendiri ? spec(sp.getNum1(), sp.getNum2())
                        : (tm == null ? "" : spec(tm.getNum1(), tm.getNum2())));
                r.put("specUmum", !specSendiri && tm != null && (tm.getNum1() != null || tm.getNum2() != null));
                r.put("tat", sp == null ? "" : jamKeMenit(nz(sp.getC2())));   // 16-10: tampil dalam menit
                List<String> mt = BlimsSpecTitik.daftarMetode(sp);
                r.put("metode", String.join("; ", mt));
                r.put("metodeLabel", String.join("; ", mt));
                r.put("vv", sp == null ? "" : nz(sp.getC4()));
                r.put("spId", sp == null ? "" : String.valueOf(sp.getId()));
                r.put("vvLabel", sp == null ? "" : namaBerkas(sp.getC4()));
                r.put("kp", sp == null ? "" : nz(sp.getC5()));
                r.put("kpLabel", sp == null ? "" : namaBerkas(sp.getC5()));
                r.put("loq", sp == null ? "" : nz(sp.getC6()));
                r.put("titikAktif", !"Inactive".equalsIgnoreCase(nz(s.getStatus())));
                if (specSendiri) jmlSpecTitik++;
                daftar.add(r);
            }
        }
        /* Saran isian Sample Type: master SAMPLETYPE aktif + nilai yang sudah
           dipakai sample point (isian bebas admin sejak 13-10). */
        Set<String> tipe = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (BlimsMasterItem st : this.svc.masters("SAMPLETYPE")) {
            if (!nz(st.getName()).isEmpty() && aktif(st)) tipe.add(nz(st.getName()));
        }
        for (BlimsMasterItem s : titik) {
            if (!nz(s.getC1()).isEmpty() && !"Inactive".equalsIgnoreCase(nz(s.getStatus()))) tipe.add(nz(s.getC1()));
        }
        List<String> sampleTypes = new ArrayList<>(tipe);
        List<Map<String, String>> pilihanParam = new ArrayList<>();
        for (BlimsMasterItem x : testPerKode.values()) {
            if (!aktif(x)) continue;
            Map<String, String> p = new LinkedHashMap<>();
            p.put("kode", nz(x.getCode()));
            p.put("nama", nz(x.getName()));
            p.put("satuan", nz(x.getC4()));
            pilihanParam.add(p);
        }
        pilihanParam.sort(Comparator.comparing(p -> p.get("kode").toUpperCase(Locale.ROOT)));
        model.addAttribute("daftar", daftar);
        model.addAttribute("jmlTitik", jmlTitik);
        model.addAttribute("jmlBarisDaftar", daftar.size());
        model.addAttribute("jmlSpecTitik", jmlSpecTitik);
        model.addAttribute("jmlLama", jmlLama);
        model.addAttribute("tampilLama", tampilLama);
        model.addAttribute("opsiSampleType", sampleTypes);
        model.addAttribute("opsiArea", new ArrayList<>(area));
        model.addAttribute("opsiPlant", new ArrayList<>(plant));
        model.addAttribute("opsiTrain", new ArrayList<>(train));
        model.addAttribute("opsiUnit", new ArrayList<>(unit));
        model.addAttribute("opsiSubUnit", new ArrayList<>(subUnit));
        model.addAttribute("opsiParam", pilihanParam);
        model.addAttribute("opsiMetode", opsiMetode);
        model.addAttribute("opsiVv", opsiVv);
        model.addAttribute("opsiKp", opsiKp);
    }

    /**
     * New Register / ubah satu baris daftar terpusat (sample point + parameter).
     * Sample point dibuat bila kodenya belum ada; parameter (TEST) dibuat bila
     * kodenya belum ada; parameter ditambahkan ke daftar parameter titik; lalu
     * spesifikasi & TAT titik disimpan (kosong = pakai spesifikasi umum).
     */
    @PostMapping({"/laboratory/access/parameter/daftar"})
    public String daftarSimpan(@RequestParam(required = false) String sampleType,
                               @RequestParam(required = false) String area,
                               @RequestParam(required = false) String plant,
                               @RequestParam(required = false) String train,
                               @RequestParam(required = false) String unit,
                               @RequestParam(required = false) String code,
                               @RequestParam(required = false) String namaTitik,
                               @RequestParam(required = false) String subUnit,
                               @RequestParam(required = false) String paramCode,
                               @RequestParam(required = false) String paramName,
                               @RequestParam(required = false) String satuan,
                               @RequestParam(required = false) String specMin,
                               @RequestParam(required = false) String specMax,
                               @RequestParam(required = false) String tat,
                               @RequestParam(required = false) String mode,
                               @RequestParam(required = false) String metode,
                               @RequestParam(required = false) org.springframework.web.multipart.MultipartFile berkasVv,
                               @RequestParam(required = false) org.springframework.web.multipart.MultipartFile berkasKp,
                               @RequestParam(required = false) String hapusVv,
                               @RequestParam(required = false) String hapusKp,
                               @RequestParam(required = false) String loq,
                               @RequestParam(required = false) String codeLama,
                               Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/laboratory/access/parameter";
        if (!editor(auth)) { ra.addFlashAttribute("flashError", PESAN_BUKAN_EDITOR); return "redirect:/laboratory/access/parameter"; }
        /* 14-10: Nama Parameter bisa diubah saat Ubah. Nama diganti -> baris ini
           pindah ke parameter dengan nama (+ satuan) itu; kode lama dilepas dari
           titik INI saja, titik lain yang memakai parameter lama tidak berubah. */
        String kodeLama = null;
        if ("ubah".equals(mode) && !nz(paramCode).isEmpty() && !nz(paramName).isEmpty()) {
            BlimsMasterItem lama = cariKode(MOD, paramCode);
            if (lama != null && !nz(lama.getName()).equalsIgnoreCase(nz(paramName))) {
                List<BlimsMasterItem> tests = this.svc.masters(MOD);
                BlimsMasterItem t = BlimsParamImporter.cariNamaSatuan(tests, paramName, satuan);
                String baru;
                if (t != null) {
                    baru = nz(t.getCode());
                } else {
                    Set<String> dipakai = new java.util.HashSet<>();
                    for (BlimsMasterItem x : tests) dipakai.add(nz(x.getCode()).toUpperCase(Locale.ROOT));
                    baru = BlimsParamImporter.kodeBaru(paramName, satuan, dipakai);
                }
                if (!baru.equalsIgnoreCase(nz(lama.getCode()))) {
                    kodeLama = nz(lama.getCode());
                    paramCode = baru;
                }
            }
        }
        /* 16-10: CODE sample point boleh diganti saat Ubah - berlaku untuk SELURUH
           titik itu (semua parameternya, spesifikasi titik, dan sample terdaftar). */
        String infoKode = "";
        if ("ubah".equals(mode) && !nz(codeLama).isEmpty() && !nz(code).isEmpty()
                && !nz(code).equals(nz(codeLama))) {
            String g = gantiKodeTitik(nz(codeLama), nz(code));
            if (g != null) { ra.addFlashAttribute("flashError", g); return back; }
            infoKode = " CODE sample point " + nz(codeLama) + " diganti menjadi " + nz(code) + ".";
        }
        /* 16-10: TAT diisi dalam MENIT di form; disimpan tetap dalam JAM (SPSPEC c2)
           supaya Target Completion & importer Excel tidak berubah. */
        tat = menitKeJam(tat);
        String[] pesan = new String[1];
        String gagal = daftarkan(sampleType, area, plant, train, unit, code, namaTitik, subUnit,
                paramCode, paramName, satuan, specMin, specMax, tat, mode, pesan,
                new String[]{metode == null ? "" : metode,
                        "1".equals(hapusVv) ? "" : simpanBerkas(berkasVv, "vv"),
                        "1".equals(hapusKp) ? "" : simpanBerkas(berkasKp, "kp"), loq});
        if (gagal == null && kodeLama != null) {
            BlimsMasterItem spLama = cariSpec(code, kodeLama), spBaru = cariSpec(code, paramCode);
            if (spLama != null && spBaru != null) {   // berkas VV/Uncertainty ikut pindah bila tidak diganti
                if (nz(spBaru.getC4()).isEmpty() && !"1".equals(hapusVv)) spBaru.setC4(spLama.getC4());
                if (nz(spBaru.getC5()).isEmpty() && !"1".equals(hapusKp)) spBaru.setC5(spLama.getC5());
                this.svc.save(spBaru);
            }
            lepaskanParam(code, kodeLama);
            pesan[0] = pesan[0] + " Parameter baris ini diganti menjadi " + nz(paramName) + ".";
        }
        if (gagal != null) {
            ra.addFlashAttribute("flashError", infoKode.isEmpty() ? gagal : gagal + infoKode);
        } else {
            ra.addFlashAttribute("flash", pesan[0] + infoKode);
        }
        return back;
    }

    /** Ganti CODE sample point lama -> baru: SUBSTANCE, SPSPEC titik itu, dan
        substanceCode sample. Mengembalikan pesan galat, atau null bila berhasil. */
    String gantiKodeTitik(String lama, String baru) {
        if (!baru.matches("[A-Za-z0-9][A-Za-z0-9 ._/()#&+-]{0,59}")) {
            return "CODE baru tidak valid (huruf, angka, - . _ / spasi; maks. 60 karakter).";
        }
        BlimsMasterItem titik = cariKode("SUBSTANCE", lama);
        if (titik == null) return "Sample point " + lama + " tidak ditemukan - muat ulang halaman.";
        BlimsMasterItem bentrok = cariKode("SUBSTANCE", baru);
        if (bentrok != null && !bentrok.getId().equals(titik.getId())) {
            return "CODE " + baru + " sudah dipakai sample point lain (" + nz(bentrok.getName()) + ").";
        }
        titik.setCode(baru);
        if (nz(titik.getName()).equals(lama)) titik.setName(baru);
        this.svc.save(titik);
        for (BlimsMasterItem sp : this.svc.masters(BlimsSpecTitik.MOD)) {
            if (lama.equals(nz(sp.getCode()))) { sp.setCode(baru); this.svc.save(sp); }
        }
        int n = this.svc.gantiSubstanceSample(lama, baru);
        this.specTitik.segarkan();
        System.out.println("[master-param] CODE titik " + lama + " -> " + baru + " (" + n + " sample ikut)");
        return null;
    }

    /**
     * Inti New Register / ubah, dipakai form di atas DAN importer Excel
     * (BlimsParamImporter). Mengembalikan pesan galat, atau null bila berhasil
     * (pesan sukses di pesan[0]).
     */
    String daftarkan(String sampleType, String area, String plant, String train, String unit,
                     String code, String namaTitik, String subUnit, String paramCode, String paramName,
                     String satuan, String specMin, String specMax, String tat, String mode, String[] pesan) {
        return daftarkan(sampleType, area, plant, train, unit, code, namaTitik, subUnit, paramCode, paramName,
                satuan, specMin, specMax, tat, mode, pesan, null);
    }

    /** tautan = {metode CSV, id VV, id Ketidakpastian, LoQ}; null = tidak diubah. */
    String daftarkan(String sampleType, String area, String plant, String train, String unit,
                     String code, String namaTitik, String subUnit, String paramCode, String paramName,
                     String satuan, String specMin, String specMax, String tat, String mode, String[] pesan,
                     String[] tautan) {
        String kodeTitik = nz(code);
        String kodeParam = nz(paramCode);
        /* 14-10: form tidak lagi menampilkan CODE & Kode Parameter (permintaan
           Lab). CODE kosong -> pakai titik dengan kombinasi Sample Type/Area/
           Plant/Train/Unit/Sub Unit yang sama, atau buat kode baru dengan aturan
           yang sama dengan impor Excel. Kode parameter kosong -> cari menurut
           nama + satuan, atau buat baru. */
        if (kodeTitik.isEmpty()) {
            if ("ubah".equals(mode)) return "CODE sample point tidak terbaca - muat ulang halaman.";
            if (nz(subUnit).isEmpty() && nz(namaTitik).isEmpty()) {
                return "Isi minimal Sub Unit atau Nama Sample Point.";
            }
            BlimsMasterItem ada = cariTitikKombinasi(sampleType, area, plant, train, unit, subUnit);
            kodeTitik = ada != null ? nz(ada.getCode())
                    : kodeTitikOtomatis(sampleType, plant, unit, nz(subUnit).isEmpty() ? namaTitik : subUnit);
        }
        if (kodeParam.isEmpty() && !nz(paramName).isEmpty()) {
            List<BlimsMasterItem> tests = this.svc.masters(MOD);
            BlimsMasterItem t = BlimsParamImporter.cariNamaSatuan(tests, paramName, satuan);
            if (t != null) {
                kodeParam = nz(t.getCode());
            } else {
                Set<String> dipakai = new java.util.HashSet<>();
                for (BlimsMasterItem x : tests) dipakai.add(nz(x.getCode()).toUpperCase(Locale.ROOT));
                kodeParam = BlimsParamImporter.kodeBaru(paramName, satuan, dipakai);
            }
        }
        Double min, max, jamTat;
        try {
            min = angka(specMin);
            max = angka(specMax);
            jamTat = angka(tat);
        } catch (NumberFormatException e) {
            return ("Spesifikasi dan TAT harus berupa angka (contoh 6,5 atau 8.5).");
        }
        if (min != null && max != null && min > max) {
            return ("Spesifikasi minimum lebih besar dari maksimum.");
        }
        if (jamTat != null && jamTat < 0) {
            return ("TAT tidak boleh negatif.");
        }

        /* ---- sample point ---- */
        BlimsMasterItem titik = cariKode("SUBSTANCE", kodeTitik);
        boolean titikBaru = titik == null;
        if (titikBaru) {
            if ("ubah".equals(mode)) {
                return ("Sample point " + kodeTitik + " tidak ditemukan.");
            }
            titik = new BlimsMasterItem();
            titik.setModule("SUBSTANCE");
            titik.setCode(kodeTitik);
            titik.setStatus("Active");
        }
        if (!nz(namaTitik).isEmpty()) titik.setName(nz(namaTitik));
        if (nz(titik.getName()).isEmpty()) titik.setName(kodeTitik);
        /* Mode ubah (form terisi data lama) menimpa semua kolom titik. New Register
           untuk titik yang SUDAH ada hanya mengisi kolom yang diisi, supaya
           menambah parameter tidak mengosongkan Plant/Unit titik itu. */
        boolean timpa = titikBaru || "ubah".equals(mode);
        if (timpa || !nz(sampleType).isEmpty()) titik.setC1(kosongNull(sampleType));
        if (timpa || !nz(area).isEmpty()) titik.setC6(kosongNull(area));
        if (timpa || !nz(plant).isEmpty()) titik.setC3(kosongNull(plant));
        if (timpa || !nz(train).isEmpty()) titik.setC7(kosongNull(train));
        if (timpa || !nz(unit).isEmpty()) titik.setC4(kosongNull(unit));
        if (timpa || !nz(subUnit).isEmpty()) titik.setC5(kosongNull(subUnit));

        /* ---- parameter ---- */
        String pesanParam = "";
        if (!kodeParam.isEmpty()) {
            BlimsMasterItem tm = cariKode(MOD, kodeParam);
            if (tm == null) {
                if (nz(paramName).isEmpty()) {
                    return ("Parameter " + kodeParam
                            + " belum terdaftar - isi juga Nama Parameter untuk mendaftarkannya.");
                }
                tm = new BlimsMasterItem();
                tm.setModule(MOD);
                tm.setCode(kodeParam);
                tm.setName(nz(paramName));
                tm.setC4(kosongNull(satuan));
                tm.setStatus("Active");
                this.svc.save(tm);
                pesanParam = " Parameter baru " + kodeParam + " didaftarkan.";
            } else {
                kodeParam = nz(tm.getCode());   // pakai ejaan kode yang tersimpan
                boolean ubah = false;
                if (!nz(satuan).isEmpty() && !nz(satuan).equals(nz(tm.getC4()))) {
                    tm.setC4(nz(satuan));
                    ubah = true;
                }
                if (!nz(paramName).isEmpty() && !nz(paramName).equals(nz(tm.getName()))) {
                    tm.setName(nz(paramName));
                    ubah = true;
                }
                if (ubah) this.svc.save(tm);
            }
            List<String> daftarKode = new ArrayList<>();
            boolean sudahAda = false;
            for (String raw : nz(titik.getC2()).split(",")) {
                String c = nz(raw);
                if (c.isEmpty()) continue;
                if (c.equalsIgnoreCase(kodeParam)) sudahAda = true;
                daftarKode.add(c);
            }
            if (!sudahAda) daftarKode.add(kodeParam);
            titik.setC2(String.join(",", daftarKode));
        }
        titik.setC8(TANDA_MP);   // didaftarkan lewat Master Parameter
        this.svc.save(titik);

        /* ---- spesifikasi & TAT titik ---- */
        if (!kodeParam.isEmpty()) {
            BlimsMasterItem sp = cariSpec(kodeTitik, kodeParam);
            /* tautan == null: form lama / importer, kolom tautan tidak disentuh. */
            String tMetode = tautan == null || tautan[0] == null ? (sp == null ? null : sp.getC3()) : kosongNull(tautan[0]);
            String tVv = tautan == null || tautan[1] == null ? (sp == null ? null : sp.getC4()) : kosongNull(tautan[1]);
            String tKp = tautan == null || tautan[2] == null ? (sp == null ? null : sp.getC5()) : kosongNull(tautan[2]);
            String tLoq = tautan == null || tautan[3] == null ? (sp == null ? null : sp.getC6()) : kosongNull(tautan[3]);
            boolean adaTautan = tMetode != null || tVv != null || tKp != null || tLoq != null;
            if (min == null && max == null && jamTat == null && !adaTautan) {
                if (sp != null) this.svc.deleteMaster(sp.getId());
            } else {
                if (sp == null) {
                    sp = new BlimsMasterItem();
                    sp.setModule(BlimsSpecTitik.MOD);
                    sp.setCode(kodeTitik);
                    sp.setC1(kodeParam);
                    sp.setName(kodeTitik + " / " + kodeParam);
                    sp.setStatus("Active");
                }
                sp.setNum1(min);
                sp.setNum2(max);
                sp.setC2(jamTat == null ? null : trim(jamTat));
                sp.setC3(tMetode);
                sp.setC4(tVv);
                sp.setC5(tKp);
                sp.setC6(tLoq);
                this.svc.save(sp);
            }
            this.specTitik.segarkan();
        }
        pesan[0] = (titikBaru ? "Sample point baru " : "Sample point ") + kodeTitik
                + (kodeParam.isEmpty() ? " disimpan." : " / " + kodeParam + " disimpan.") + pesanParam;
        return null;
    }

    /**
     * Melepas satu parameter dari sample point: kodenya dikeluarkan dari daftar
     * parameter titik dan spesifikasi titiknya dihapus. Master parameter (TEST)
     * dan hasil uji lama TIDAK disentuh.
     */
    @PostMapping({"/laboratory/access/parameter/lepas"})
    public String lepas(@RequestParam String code, @RequestParam String paramCode,
                        Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/laboratory/access/parameter";
        if (!editor(auth)) { ra.addFlashAttribute("flashError", PESAN_BUKAN_EDITOR); return "redirect:/laboratory/access/parameter"; }
        BlimsMasterItem titik = cariKode("SUBSTANCE", code);
        if (titik == null) {
            ra.addFlashAttribute("flashError", "Sample point tidak ditemukan.");
            return back;
        }
        List<String> sisa = new ArrayList<>();
        for (String raw : nz(titik.getC2()).split(",")) {
            String c = nz(raw);
            if (!c.isEmpty() && !c.equalsIgnoreCase(nz(paramCode))) sisa.add(c);
        }
        titik.setC2(sisa.isEmpty() ? null : String.join(",", sisa));
        this.svc.save(titik);
        BlimsMasterItem sp = cariSpec(nz(titik.getCode()), paramCode);
        if (sp != null) this.svc.deleteMaster(sp.getId());
        this.specTitik.segarkan();
        ra.addFlashAttribute("flash", "Parameter " + nz(paramCode) + " dilepas dari sample point "
                + nz(titik.getCode()) + ". Master parameter dan hasil uji lama tidak berubah.");
        return back;
    }

    /**
     * Tabel Kode Sampel (14 Okt 2026): jenis sample -> kode 3 digit yang dipakai
     * kode sample B{yy}-{kode}-{nnnn}. Nama dicocokkan dengan Sample Type sample
     * point (abaikan besar-kecil). hapus=1 menghapus baris.
     */
    @PostMapping({"/laboratory/access/parameter/kode-sampel"})
    public String kodeSampelSimpan(@RequestParam(required = false) Long id,
                                   @RequestParam(required = false) String nama,
                                   @RequestParam(required = false) String kode,
                                   @RequestParam(required = false) String hapus,
                                   Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/laboratory/access/parameter?tab=kodesampel";
        if (!editor(auth)) { ra.addFlashAttribute("flashError", PESAN_BUKAN_EDITOR); return "redirect:/laboratory/access/parameter"; }
        BlimsMasterItem m = id == null ? null : this.svc.master(id);
        if (m != null && !BlimsService.MOD_KODE_SAMPEL.equals(m.getModule())) m = null;
        if ("1".equals(hapus)) {
            if (m != null) {
                this.svc.deleteMaster(m.getId());
                ra.addFlashAttribute("flash", "Kode sampel " + nz(m.getName()) + " dihapus.");
            }
            return back;
        }
        if (nz(nama).isEmpty()) {
            ra.addFlashAttribute("flashError", "Nama jenis sample wajib diisi.");
            return back;
        }
        if (!nz(kode).isEmpty() && !nz(kode).matches("[0-9A-Za-z]{1,6}")) {
            ra.addFlashAttribute("flashError", "Kode sampel hanya huruf/angka, maksimal 6 karakter (mis. 304).");
            return back;
        }
        for (BlimsMasterItem x : this.svc.masters(BlimsService.MOD_KODE_SAMPEL)) {
            if (nz(x.getName()).equalsIgnoreCase(nz(nama)) && (m == null || !x.getId().equals(m.getId()))) {
                ra.addFlashAttribute("flashError", "Jenis sample " + nz(nama) + " sudah ada.");
                return back;
            }
        }
        if (m == null) {
            m = new BlimsMasterItem();
            m.setModule(BlimsService.MOD_KODE_SAMPEL);
            m.setStatus("Active");
        }
        m.setName(nz(nama));
        m.setC1(kosongNull(kode));
        this.svc.save(m);
        ra.addFlashAttribute("flash", "Kode sampel " + nz(nama) + " = " + (nz(kode).isEmpty() ? "(kosong, dipakai 000)" : nz(kode)) + " disimpan.");
        return back;
    }

    /** Sample point dengan kombinasi Sample Type/Area/Plant/Train/Unit/Sub Unit yang sama (abaikan besar-kecil). */
    private BlimsMasterItem cariTitikKombinasi(String tipe, String area, String plant, String train,
                                               String unit, String subUnit) {
        for (BlimsMasterItem s : this.svc.masters("SUBSTANCE")) {
            if (sama(s.getC1(), tipe) && sama(s.getC6(), area) && sama(s.getC3(), plant)
                    && sama(s.getC7(), train) && sama(s.getC4(), unit) && sama(s.getC5(), subUnit)
                    && !nz(s.getCode()).isEmpty()) {
                return s;
            }
        }
        return null;
    }

    private static boolean sama(String a, String b) {
        return nz(a).equalsIgnoreCase(nz(b));
    }

    static final Map<String, String> PREFIX_TIPE = new LinkedHashMap<>();
    static final Map<String, String> SINGKAT_UNIT = new LinkedHashMap<>();
    static {
        PREFIX_TIPE.put("GAS", "G");
        PREFIX_TIPE.put("WATER", "WL");
        PREFIX_TIPE.put("AMINE", "AM");
        PREFIX_TIPE.put("CONDENSATE", "CD");
        SINGKAT_UNIT.put("COMMUNITY WATER", "CW");
        SINGKAT_UNIT.put("CONDENSATE WATER", "CDW");
        SINGKAT_UNIT.put("COOLING WATER", "CLW");
    }

    /**
     * Kode sample point otomatis, aturan SAMA dengan skrip pembersih impor Excel
     * (import/bersih-master-parameter.py): PREFIX-P{no plant}-{singkatan unit}-
     * {singkatan sub unit}, mis. WL-P31-BW-B1. Diberi akhiran -2, -3 bila terpakai.
     */
    String kodeTitikOtomatis(String tipe, String plant, String unit, String subUnit) {
        String t = nz(tipe).toUpperCase(Locale.ROOT);
        String pfx = PREFIX_TIPE.containsKey(t) ? PREFIX_TIPE.get(t)
                : t.replaceAll("[^A-Z0-9]", "").substring(0, Math.min(2, t.replaceAll("[^A-Z0-9]", "").length()));
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)").matcher(nz(plant));
        List<String> bag = new ArrayList<>();
        for (String b : new String[]{pfx, m.find() ? "P" + m.group(1) : "", singkat(unit), singkat(subUnit)}) {
            if (!b.isEmpty()) bag.add(b);
        }
        String dasar = bag.isEmpty() ? "SP" : String.join("-", bag);
        Set<String> ada = new java.util.HashSet<>();
        for (BlimsMasterItem s : this.svc.masters("SUBSTANCE")) ada.add(nz(s.getCode()).toUpperCase(Locale.ROOT));
        String k = dasar;
        int i = 2;
        while (ada.contains(k.toUpperCase(Locale.ROOT))) k = dasar + "-" + (i++);
        return k;
    }

    static String singkat(String s) {
        String x = nz(s);
        if (SINGKAT_UNIT.containsKey(x.toUpperCase(Locale.ROOT))) return SINGKAT_UNIT.get(x.toUpperCase(Locale.ROOT));
        x = x.replace("/", "").replace(",", " ").replace("(", " ").replace(")", " ");
        String[] kata = x.trim().isEmpty() ? new String[0] : x.trim().split("\\s+");
        if (kata.length == 0) return "";
        if (kata.length == 1) {
            String w = kata[0].replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
            return w.length() > 10 ? w.substring(0, 10) : w;
        }
        StringBuilder out = new StringBuilder();
        for (String k : kata) {
            if (k.matches(".*\\d.*")) out.append(k.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT));
            else out.append(Character.toUpperCase(k.charAt(0)));
        }
        return out.toString();
    }

    /* ---- berkas Verifikasi/Validasi & Uncertainty (14-10: upload, bukan pilih register) ----
       Disimpan di uploads/master-parameter (direktori kerja aplikasi); kolom SPSPEC
       c4/c5 berisi "path|nama asli". */
    static final java.nio.file.Path DIR_BERKAS = java.nio.file.Paths.get("uploads", "master-parameter");

    /** null bila tidak ada berkas diunggah (kolom tidak diubah). */
    String simpanBerkas(org.springframework.web.multipart.MultipartFile f, String jenis) {
        if (f == null || f.isEmpty()) return null;
        try {
            java.nio.file.Path dir = DIR_BERKAS.toAbsolutePath();
            java.nio.file.Files.createDirectories(dir);
            String asli = f.getOriginalFilename() == null ? jenis : f.getOriginalFilename().replaceAll(".*[/\\\\]", "");
            String bersih = asli.replaceAll("[^A-Za-z0-9._-]", "_");
            java.nio.file.Path dest = dir.resolve(System.currentTimeMillis() + "_" + jenis + "_" + bersih);
            java.nio.file.Files.copy(f.getInputStream(), dest);
            return dest.getFileName().toString() + "|" + asli.replace("|", "_");
        } catch (java.io.IOException e) {
            return null;
        }
    }

    static String namaBerkas(String nilai) {
        String v = nz(nilai);
        if (v.isEmpty()) return "";
        int i = v.indexOf('|');
        return i < 0 ? "(berkas lama)" : v.substring(i + 1);
    }

    /** Unduh berkas VV/Uncertainty sebuah baris master (semua pengguna yang login). */
    @GetMapping({"/laboratory/access/parameter/berkas/{id}/{jenis}"})
    public org.springframework.http.ResponseEntity<org.springframework.core.io.Resource> unduhBerkas(
            @PathVariable Long id, @PathVariable String jenis) {
        BlimsMasterItem sp = this.svc.master(id);
        if (sp == null || !BlimsSpecTitik.MOD.equals(sp.getModule())) return org.springframework.http.ResponseEntity.notFound().build();
        String v = nz("vv".equals(jenis) ? sp.getC4() : sp.getC5());
        int i = v.indexOf('|');
        if (i <= 0) return org.springframework.http.ResponseEntity.notFound().build();
        String simpan = v.substring(0, i);
        if (simpan.contains("/") || simpan.contains("\\") || simpan.contains("..")) return org.springframework.http.ResponseEntity.notFound().build();
        java.nio.file.Path p = DIR_BERKAS.toAbsolutePath().resolve(simpan);
        if (!java.nio.file.Files.exists(p)) return org.springframework.http.ResponseEntity.notFound().build();
        String asli = v.substring(i + 1);
        return org.springframework.http.ResponseEntity.ok()
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION,
                        org.springframework.http.ContentDisposition.inline().filename(asli, java.nio.charset.StandardCharsets.UTF_8).build().toString())
                .contentType(org.springframework.http.MediaTypeFactory.getMediaType(asli)
                        .orElse(org.springframework.http.MediaType.APPLICATION_OCTET_STREAM))
                .body(new org.springframework.core.io.FileSystemResource(p));
    }

    private static Map<String, String> opsi(String nilai, String label, String info) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("nilai", nilai);
        m.put("label", label);
        m.put("info", info);
        return m;
    }

    /** Keluarkan satu parameter dari daftar parameter titik + hapus baris SPSPEC-nya. */
    void lepaskanParam(String kodeTitik, String kodeParam) {
        BlimsMasterItem titik = cariKode("SUBSTANCE", kodeTitik);
        if (titik == null) return;
        List<String> sisa = new ArrayList<>();
        for (String raw : nz(titik.getC2()).split(",")) {
            String c = nz(raw);
            if (!c.isEmpty() && !c.equalsIgnoreCase(nz(kodeParam))) sisa.add(c);
        }
        titik.setC2(sisa.isEmpty() ? null : String.join(",", sisa));
        this.svc.save(titik);
        BlimsMasterItem sp = cariSpec(nz(titik.getCode()), kodeParam);
        if (sp != null) this.svc.deleteMaster(sp.getId());
        this.specTitik.segarkan();
    }

    private BlimsMasterItem cariKode(String module, String kode) {
        String k = nz(kode);
        if (k.isEmpty()) return null;
        for (BlimsMasterItem x : this.svc.masters(module)) {
            if (nz(x.getCode()).equalsIgnoreCase(k)) return x;
        }
        return null;
    }

    private BlimsMasterItem cariSpec(String kodeTitik, String kodeParam) {
        for (BlimsMasterItem x : this.svc.masters(BlimsSpecTitik.MOD)) {
            if (nz(x.getCode()).equalsIgnoreCase(nz(kodeTitik)) && nz(x.getC1()).equalsIgnoreCase(nz(kodeParam))) {
                return x;
            }
        }
        return null;
    }

    /** Angka dari isian form; koma desimal (gaya Indonesia) diterima. Kosong = null. */
    static Double angka(String s) {
        String x = nz(s).replace(" ", "");
        if (x.isEmpty()) return null;
        if (x.indexOf(',') >= 0 && x.indexOf('.') < 0) x = x.replace(',', '.');
        return Double.valueOf(x);
    }

    private static String kosongNull(String s) {
        return nz(s).isEmpty() ? null : nz(s);
    }

    /* 14-10 (permintaan Lab): Master Parameter hanya boleh DIISI oleh akun LDAP
       tertentu (bawaan cherynayudya; ubah lewat blims.master-param.editor,
       dipisah koma). Admin lain tetap bisa melihat, tidak bisa mengubah. */
    static volatile Set<String> EDITOR = new LinkedHashSet<>(java.util.Arrays.asList("cherynayudya"));
    static final String PESAN_BUKAN_EDITOR = "Master Parameter hanya bisa diubah oleh akun yang ditunjuk Lab.";

    @org.springframework.beans.factory.annotation.Value("${blims.master-param.editor:cherynayudya}")
    void setEditor(String daftar) {
        Set<String> s = new LinkedHashSet<>();
        for (String x : nz(daftar).split(",")) {
            if (!nz(x).isEmpty()) s.add(nz(x).toLowerCase(Locale.ROOT));
        }
        EDITOR = s;
    }

    static boolean editor(Authentication auth) {
        if (auth == null || auth.getName() == null) return false;
        String u = auth.getName().trim().toLowerCase(Locale.ROOT);
        int at = u.indexOf('@');
        return EDITOR.contains(u) || (at > 0 && EDITOR.contains(u.substring(0, at)));
    }

    /** Untuk navigasi: user yang sedang login termasuk editor Master Parameter? */
    public static boolean editorSekarang() {
        return editor(org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication());
    }

    private boolean bolehLihat(Authentication auth) {
        return isAdmin(auth) || editor(auth);
    }

    private boolean isAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    /**
     * Parameter dianggap aktif kecuali statusnya memang "Inactive".
     * Baris lama yang statusnya kosong/null tetap dihitung aktif - jadi
     * menambahkan penyaringan ini tidak mengubah apa pun sampai ada yang
     * benar-benar dinonaktifkan dari halaman ini.
     */
    public static boolean aktif(BlimsMasterItem t) {
        return t == null || !"Inactive".equalsIgnoreCase(nz(t.getStatus()));
    }

    @GetMapping({"/laboratory/access/parameter"})
    public String index(@RequestParam(required = false) String q,
                        @RequestParam(required = false) String saring,
                        @RequestParam(required = false) String tab,
                        @RequestParam(required = false) String lama,
                        Model model, Authentication auth) {
        if (!bolehLihat(auth)) return "redirect:/laboratory";
        model.addAttribute("active", "access-parameter");
        model.addAttribute("bolehUbah", editor(auth));
        model.addAttribute("editorList", String.join(", ", EDITOR));
        /* Dua tab: "daftar" (bawaan) = daftar terpusat sample point x parameter
           lengkap dengan spesifikasi & TAT per titik (13 Okt 2026); "kode" =
           layar lama pengelolaan kode parameter (nonaktif/induk). */
        String tabDipakai = "kode".equals(tab) || !nz(saring).isEmpty() ? "kode"
                : ("kodesampel".equals(tab) ? "kodesampel" : "daftar");
        model.addAttribute("kodeSampel", this.svc.masters(BlimsService.MOD_KODE_SAMPEL));
        model.addAttribute("tab", tabDipakai);
        isiDaftar(model, "1".equals(nz(lama)));

        /* berapa hasil uji sampel memakai tiap kode parameter */
        Map<String, Integer> pakaiSampel = new LinkedHashMap<>();
        for (BlimsSampleTest t : this.svc.allTestsSemua()) {
            String c = nz(t.getTestCode()).toUpperCase(Locale.ROOT);
            if (c.isEmpty()) continue;
            pakaiSampel.merge(c, 1, Integer::sum);
        }

        /* substance mana yang mendaftarkan tiap kode parameter (kolom c2) */
        Map<String, Set<String>> pakaiSubstance = new LinkedHashMap<>();
        for (BlimsMasterItem s : this.svc.masters("SUBSTANCE")) {
            String c2 = nz(s.getC2());
            if (c2.isEmpty()) continue;
            for (String raw : c2.split(",")) {
                String c = nz(raw).toUpperCase(Locale.ROOT);
                if (c.isEmpty()) continue;
                pakaiSubstance.computeIfAbsent(c, k -> new LinkedHashSet<>())
                        .add(nz(s.getCode()).isEmpty() ? nz(s.getName()) : nz(s.getCode()));
            }
        }

        /* kode induk menurut id, dan berapa sub-parameter yang dipunyai tiap induk */
        Map<Long, String> kodeMenurutId = new LinkedHashMap<>();
        Map<Long, Integer> anakPerInduk = new LinkedHashMap<>();
        for (BlimsMasterItem x : this.svc.masters(MOD)) {
            if (x.getId() != null) {
                kodeMenurutId.put(x.getId(), nz(x.getCode()));
            }
            if (x.getParentId() != null) {
                anakPerInduk.merge(x.getParentId(), 1, Integer::sum);
            }
        }

        String cari = nz(q).toLowerCase(Locale.ROOT);
        String f = nz(saring);
        List<Map<String, Object>> rows = new ArrayList<>();
        int total = 0, jmlAktif = 0, jmlNonaktif = 0, jmlTerpakai = 0, jmlBebas = 0;

        List<BlimsMasterItem> semua = new ArrayList<>(this.svc.masters(MOD));
        semua.sort(Comparator.comparing(x -> nz(x.getCode()).toUpperCase(Locale.ROOT)));
        for (BlimsMasterItem t : semua) {
            String kode = nz(t.getCode());
            if (kode.isEmpty()) continue;
            total++;
            boolean ak = aktif(t);
            int ps = pakaiSampel.getOrDefault(kode.toUpperCase(Locale.ROOT), 0);
            Set<String> sub = pakaiSubstance.getOrDefault(kode.toUpperCase(Locale.ROOT), new LinkedHashSet<>());
            boolean terpakai = ps > 0 || !sub.isEmpty();
            if (ak) jmlAktif++; else jmlNonaktif++;
            if (terpakai) jmlTerpakai++; else jmlBebas++;

            if ("aktif".equals(f) && !ak) continue;
            if ("nonaktif".equals(f) && ak) continue;
            if ("terpakai".equals(f) && !terpakai) continue;
            if ("bebas".equals(f) && terpakai) continue;
            if (!cari.isEmpty()
                    && !kode.toLowerCase(Locale.ROOT).contains(cari)
                    && !nz(t.getName()).toLowerCase(Locale.ROOT).contains(cari)) continue;

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId());
            m.put("kode", kode);
            m.put("nama", nz(t.getName()));
            m.put("satuan", nz(t.getC4()));
            m.put("spec", spec(t.getNum1(), t.getNum2()));
            m.put("aktif", ak);
            m.put("pakaiSampel", ps);
            m.put("substance", new ArrayList<>(sub));
            m.put("terpakai", terpakai);
            /* Sub-parameter (26 Agu 2026). SEMUA key di-put walau kosong:
               Map yang key-nya kadang ada kadang tidak membuat SpEL jatuh ke
               ReflectivePropertyAccessor dan melempar EL1008E saat render. */
            m.put("indukId", t.getParentId());
            m.put("induk", t.getParentId() == null ? "" : nz(kodeMenurutId.get(t.getParentId())));
            m.put("jmlAnak", Integer.valueOf(anakPerInduk.getOrDefault(t.getId(), Integer.valueOf(0))));
            rows.add(m);
        }
        /* Calon induk: parameter yang BUKAN sub-parameter. Pengelompokan sengaja
           dibatasi satu tingkat, jadi yang sudah punya induk tidak boleh jadi
           induk lagi. */
        List<Map<String, Object>> calonInduk = new ArrayList<>();
        for (BlimsMasterItem x : semua) {
            if (x.getParentId() != null || nz(x.getCode()).isEmpty()) continue;
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("id", x.getId());
            c.put("kode", nz(x.getCode()));
            c.put("nama", nz(x.getName()));
            calonInduk.add(c);
        }
        model.addAttribute("calonInduk", calonInduk);
        model.addAttribute("rows", rows);
        model.addAttribute("q", nz(q));
        model.addAttribute("saring", f);
        model.addAttribute("total", total);
        model.addAttribute("jmlAktif", jmlAktif);
        model.addAttribute("jmlNonaktif", jmlNonaktif);
        model.addAttribute("jmlTerpakai", jmlTerpakai);
        model.addAttribute("jmlBebas", jmlBebas);
        return "blims/access-parameter";
    }

    /**
     * Nonaktifkan / aktifkan satu parameter. TIDAK ADA aksi hapus di controller
     * ini - itu memang disengaja, supaya tidak ada jalan untuk menghilangkan
     * data master milik client dari halaman ini.
     */
    @PostMapping({"/laboratory/access/parameter/{id}/toggle"})
    public String toggle(@PathVariable Long id, @RequestParam(required = false) String ke,
                         Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/laboratory/access/parameter";
        if (!editor(auth)) { ra.addFlashAttribute("flashError", PESAN_BUKAN_EDITOR); return "redirect:/laboratory/access/parameter"; }
        BlimsMasterItem t = this.svc.master(id);
        if (t == null || !MOD.equals(t.getModule())) {
            ra.addFlashAttribute("flashError", "Parameter tidak ditemukan.");
            return back;
        }
        boolean jadiAktif = "aktif".equalsIgnoreCase(nz(ke));
        t.setStatus(jadiAktif ? "Active" : "Inactive");
        this.svc.save(t);
        ra.addFlashAttribute("flash", "Parameter " + nz(t.getCode()) + " sekarang "
                + (jadiAktif ? "AKTIF dan kembali muncul di daftar pilihan."
                             : "NONAKTIF - disembunyikan dari daftar pilihan, datanya tetap tersimpan."));
        return back;
    }

    /**
     * Menetapkan atau melepas induk sebuah parameter (sub-parameter).
     *
     * <p>Yang menentukan senyawa mana milik pengujian mana adalah Lab, bukan
     * IT: dari judul "Nitrogen" saja tidak ada cara mengetahui ia bagian dari
     * komposisi gas GC atau pengujian lain. Jadi yang dibangun mekanismenya,
     * dan layar ini tempat Lab mengisinya.
     */
    @PostMapping({"/laboratory/access/parameter/{id}/induk"})
    public String induk(@PathVariable Long id, @RequestParam(required = false) String indukId,
                        Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/laboratory/access/parameter";
        if (!editor(auth)) { ra.addFlashAttribute("flashError", PESAN_BUKAN_EDITOR); return "redirect:/laboratory/access/parameter"; }
        Long target = null;
        if (indukId != null && !indukId.trim().isEmpty()) {
            try {
                target = Long.valueOf(indukId.trim());
            } catch (NumberFormatException e) {
                ra.addFlashAttribute("flashError", "Induk tidak dikenali.");
                return back;
            }
        }
        String gagal = this.svc.setIndukParameter(id, target);
        if (gagal != null) {
            ra.addFlashAttribute("flashError", gagal);
            return back;
        }
        BlimsMasterItem t = this.svc.master(id);
        ra.addFlashAttribute("flash", target == null
                ? "Parameter " + nz(t == null ? null : t.getCode()) + " sekarang berdiri sendiri."
                : "Parameter " + nz(t == null ? null : t.getCode()) + " sekarang jadi sub-parameter.");
        return back;
    }

    private static String spec(Double min, Double max) {
        if (min != null && max != null) return trim(min) + " – " + trim(max);
        if (min != null) return "≥ " + trim(min);
        if (max != null) return "≤ " + trim(max);
        return "";
    }

    /** "90" (menit) -> "1.5" (jam); kosong / bukan angka dibiarkan (divalidasi di daftarkan). */
    static String menitKeJam(String menit) {
        if (menit == null || menit.trim().isEmpty()) return menit;
        try {
            double m = Double.parseDouble(menit.trim().replace(',', '.'));
            return trim(Math.round(m / 60.0 * 1e6) / 1e6);
        } catch (NumberFormatException e) {
            return menit;
        }
    }

    /** "1.5" (jam) -> "90" (menit), dibulatkan ke menit. */
    static String jamKeMenit(String jam) {
        if (jam == null || jam.trim().isEmpty()) return "";
        try {
            return String.valueOf(Math.round(Double.parseDouble(jam.trim().replace(',', '.')) * 60.0));
        } catch (NumberFormatException e) {
            return jam;
        }
    }

    private static String trim(Double d) {
        if (d == null) return "";
        if (d == Math.floor(d) && !d.isInfinite()) return String.valueOf(d.longValue());
        return String.valueOf(d);
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
}
