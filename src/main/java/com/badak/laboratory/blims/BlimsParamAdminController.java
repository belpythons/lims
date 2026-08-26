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
 * contoh dari vendor aplikasi asli — CANNABINOIDS, BLOOD-CBC, MASTITIS, dan
 * sederet nama pestisida — yang jelas bukan parameter Laboratorium Badak LNG.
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
 * Halaman ini juga memperlihatkan PEMAKAIAN tiap parameter — berapa hasil uji
 * sampel yang memakainya dan substance mana yang mendaftarkannya — supaya
 * terlihat jelas mana yang aman dinonaktifkan dan mana yang tidak boleh
 * disentuh. Hanya untuk ROLE_ADMIN.
 */
@Controller
public class BlimsParamAdminController {

    static final String MOD = "TEST";

    private final BlimsService svc;

    public BlimsParamAdminController(BlimsService svc) {
        this.svc = svc;
    }

    private boolean isAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    /**
     * Parameter dianggap aktif kecuali statusnya memang "Inactive".
     * Baris lama yang statusnya kosong/null tetap dihitung aktif — jadi
     * menambahkan penyaringan ini tidak mengubah apa pun sampai ada yang
     * benar-benar dinonaktifkan dari halaman ini.
     */
    public static boolean aktif(BlimsMasterItem t) {
        return t == null || !"Inactive".equalsIgnoreCase(nz(t.getStatus()));
    }

    @GetMapping({"/laboratory/access/parameter"})
    public String index(@RequestParam(required = false) String q,
                        @RequestParam(required = false) String saring,
                        Model model, Authentication auth) {
        if (!isAdmin(auth)) return "redirect:/laboratory";
        model.addAttribute("active", "access-parameter");

        /* berapa hasil uji sampel memakai tiap kode parameter */
        Map<String, Integer> pakaiSampel = new LinkedHashMap<>();
        for (BlimsSampleTest t : this.svc.allTests()) {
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
     * ini — itu memang disengaja, supaya tidak ada jalan untuk menghilangkan
     * data master milik client dari halaman ini.
     */
    @PostMapping({"/laboratory/access/parameter/{id}/toggle"})
    public String toggle(@PathVariable Long id, @RequestParam(required = false) String ke,
                         Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/laboratory/access/parameter";
        if (!isAdmin(auth)) return "redirect:/laboratory";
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
                             : "NONAKTIF — disembunyikan dari daftar pilihan, datanya tetap tersimpan."));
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
        if (!isAdmin(auth)) return "redirect:/laboratory";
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

    private static String trim(Double d) {
        if (d == null) return "";
        if (d == Math.floor(d) && !d.isInfinite()) return String.valueOf(d.longValue());
        return String.valueOf(d);
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
}
