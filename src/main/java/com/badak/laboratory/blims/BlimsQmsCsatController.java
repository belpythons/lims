package com.badak.laboratory.blims;

import java.security.Principal;
import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Aksi tulis Survei Kepuasan Pelanggan (Customer Related).
 *
 * <p>Perhitungannya ada di {@link BlimsQmsCsat}; kelas ini hanya rute + penjaga
 * izin. Dipisah dari {@code BlimsQmsFeedbackController} (271 baris) dan
 * {@code BlimsQmsSurveyController} (448 baris) karena menambahkan sepuluh rute
 * lagi ke salah satunya melahirkan kelas 900 baris.
 *
 * <p>Semua rute kembali ke {@code /qms/p/customer-feedback} dengan tab yang
 * relevan, supaya pengguna mendarat tepat di tempat aksinya dilakukan.
 */
@Controller
public class BlimsQmsCsatController {

    private final BlimsService svc;
    private final BlimsQmsCsat csat;

    public BlimsQmsCsatController(BlimsService svc, BlimsQmsCsat csat) {
        this.svc = svc;
        this.csat = csat;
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

    private String back(Long surveyId, int tab) {
        if (surveyId != null) {
            BlimsMasterItem sv = this.svc.master(surveyId);
            if (sv != null && !nz(sv.getC1()).isEmpty()) {
                return "redirect:/qms/p/customer-feedback/year/" + sv.getC1();
            }
        }
        return "redirect:/qms/p/customer-feedback" + (surveyId == null ? "" : "?survey=" + surveyId + "&tab=" + tab);
    }

    /* ============================================================== impor */

    @PostMapping({"/qms/csat/{sid}/import"})
    public String importSheet(@PathVariable Long sid,
                              @RequestParam(required = false) Long sheetId,
                              Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin.");
            return back(sid, 1);
        }
        java.util.Map<String, Object> hasil = this.csat.importSheet(sid, sheetId, p);
        if (Boolean.TRUE.equals(hasil.get("ok"))) {
            ra.addFlashAttribute("msg", String.valueOf(hasil.get("msg")));
            /* Label dan departemen yang tidak dikenali TIDAK dibuang diam-diam -
               keduanya dilaporkan supaya bisa dibetulkan. */
            @SuppressWarnings("unchecked")
            List<String> dept = (List<String>) hasil.get("unmappedDepts");
            if (dept != null && !dept.isEmpty()) {
                ra.addFlashAttribute("warn", dept.size() + " departemen belum punya aturan "
                        + "normalisasi dan masuk kelompok Lainnya: " + String.join(", ", dept));
            }
            @SuppressWarnings("unchecked")
            List<String> label = (List<String>) hasil.get("unknownLabels");
            if (label != null && !label.isEmpty()) {
                ra.addFlashAttribute("err", label.size() + " label jawaban tidak dikenali dan "
                        + "tidak ikut dihitung: " + String.join(", ", label));
            }
        } else {
            ra.addFlashAttribute("err", String.valueOf(hasil.get("msg")));
        }
        return back(sid, 1);
    }

    /* ================================================ pengecualian responden */

    /**
     * Menandai / membatalkan pengecualian satu responden.
     *
     * <p>Alasannya WAJIB diisi saat mengecualikan: angka yang masuk memo
     * bertandatangan harus bisa dipertanggungjawabkan, dan baris yang
     * dikecualikan tetap terlihat di layar lengkap dengan alasannya.
     */
    @PostMapping({"/qms/csat/resp/{rid}/exclude"})
    public String toggleExclude(@PathVariable Long rid,
                                @RequestParam(required = false) String reason,
                                Principal p, Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem r = this.svc.master(rid);
        if (r == null || !"QMS_CSRESP".equals(r.getModule())) {
            return "redirect:/qms/p/customer-feedback";
        }
        Long sid = r.getParentId();
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin.");
            return back(sid, 1);
        }
        boolean sedangDikecualikan = "Excluded".equalsIgnoreCase(nz(r.getStatus()));
        if (!sedangDikecualikan && nz(reason).isEmpty()) {
            ra.addFlashAttribute("err", "Alasan pengecualian wajib diisi.");
            return back(sid, 1);
        }
        r.setStatus(sedangDikecualikan ? "Included" : "Excluded");
        r.setC8(sedangDikecualikan ? "" : BlimsQmsCsat.cut(nz(reason), 255));
        this.svc.save(r);
        ra.addFlashAttribute("msg", sedangDikecualikan
                ? "Responden " + nz(r.getCode()) + " diikutkan kembali."
                : "Responden " + nz(r.getCode()) + " dikecualikan dari perhitungan.");
        return back(sid, 1);
    }

    /* ====================================================== klasifikasi suara */

    @PostMapping({"/qms/csat/voice/{vid}"})
    public String saveVoice(@PathVariable Long vid,
                            @RequestParam(required = false) String klas,
                            @RequestParam(required = false) String sub,
                            @RequestParam(required = false) String pic,
                            @RequestParam(required = false) String rtl,
                            @RequestParam(required = false) String wajibRtl,
                            @RequestParam(required = false) String status,
                            Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem v = this.svc.master(vid);
        if (v == null || !"QMS_CSVOICE".equals(v.getModule())) {
            return "redirect:/qms/p/customer-feedback";
        }
        Long sid = v.getParentId();
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin.");
            return back(sid, 3);
        }
        v.setC1(nz(klas));
        v.setC2("Korektif".equalsIgnoreCase(nz(klas)) ? nz(sub) : "");
        v.setC3(nz(pic));
        v.setC5(nz(rtl));
        v.setStatus("Manual");
        this.svc.save(v);

        // Jika dicentang wajib tindak lanjut dan ada nomor form / deskripsi, pastikan ada item RTL
        if (("Y".equalsIgnoreCase(wajibRtl) || "true".equalsIgnoreCase(wajibRtl) || "on".equalsIgnoreCase(wajibRtl))
                && !nz(rtl).isEmpty()) {
            boolean rtlAda = false;
            for (BlimsMasterItem rt : this.svc.children("QMS_CSRTL", sid)) {
                if (nz(rt.getName()).equalsIgnoreCase(nz(rtl)) || nz(rt.getC5()).equalsIgnoreCase(nz(rtl))) {
                    rtlAda = true;
                    break;
                }
            }
            if (!rtlAda) {
                int n = this.svc.children("QMS_CSRTL", sid).size();
                this.svc.save(BlimsMasterItem.builder()
                        .module("QMS_CSRTL").parentId(sid)
                        .code("RTL-" + (n + 1))
                        .name(BlimsQmsCsat.cut("Tindak Lanjut " + nz(v.getCode()) + ": " + nz(v.getC2()), 250))
                        .c1(nz(pic))
                        .c5(BlimsQmsCsat.cut(nz(rtl), 255))
                        .orderNo(Integer.valueOf(n + 1))
                        .status("Baru")
                        .build());
            }
        }

        ra.addFlashAttribute("msg", "Klasifikasi umpan balik diperbarui.");
        return back(sid, 3);
    }

    /* ================================================== tindak lanjut (RTL) */

    @PostMapping({"/qms/csat/{sid}/rtl"})
    public String saveRtl(@PathVariable Long sid,
                          @RequestParam(required = false) Long id,
                          @RequestParam String nama,
                          @RequestParam(required = false) String pic,
                          @RequestParam(required = false) String target,
                          @RequestParam(required = false) String realisasi,
                          @RequestParam(required = false) String status,
                          Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin.");
            return back(sid, 3);
        }
        if (nz(nama).isEmpty()) {
            ra.addFlashAttribute("err", "Uraian tindak lanjut wajib diisi.");
            return back(sid, 3);
        }
        BlimsMasterItem r = id == null ? null : this.svc.master(id);
        if (r != null && !"QMS_CSRTL".equals(r.getModule())) {
            r = null;
        }
        if (r == null) {
            int n = this.svc.children("QMS_CSRTL", sid).size();
            r = BlimsMasterItem.builder().module("QMS_CSRTL").parentId(sid)
                    .code("RTL-" + (n + 1)).orderNo(Integer.valueOf(n + 1)).build();
        }
        r.setName(BlimsQmsCsat.cut(nz(nama), 250));
        r.setC1(nz(pic));
        r.setC2(nz(target));
        r.setC3(nz(realisasi));
        r.setStatus(nz(status).isEmpty() ? "Baru" : nz(status));
        this.svc.save(r);
        ra.addFlashAttribute("msg", "Tindak lanjut disimpan.");
        return back(sid, 3);
    }

    /* =========================================== aturan normalisasi departemen */

    @PostMapping({"/qms/csat/dept"})
    public String saveDept(@RequestParam Long surveyId,
                           @RequestParam String pola,
                           @RequestParam String grup,
                           Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin.");
            return back(surveyId, 1);
        }
        String pl = nz(pola).toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z]", "");
        if (pl.isEmpty() || nz(grup).isEmpty()) {
            ra.addFlashAttribute("err", "Pola dan nama kelompok wajib diisi.");
            return back(surveyId, 1);
        }
        int n = this.svc.masters("QMS_CSDEPT").size();
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_CSDEPT").code(pl).name(nz(grup))
                .orderNo(Integer.valueOf((n + 1) * 10))
                .status("Active").build());

        /* Menyimpan aturan DAN menerapkannya sekaligus - satu aksi, bukan dua.
           Aturan yang tersimpan tapi belum diterapkan hanya membingungkan. */
        int diubah = 0;
        List<BlimsMasterItem> rules = this.csat.deptRules();
        for (BlimsMasterItem r : this.svc.children("QMS_CSRESP", surveyId)) {
            String baru = BlimsQmsCsat.normalizeDept(r.getC3(), rules);
            if (!baru.equals(nz(r.getC4()))) {
                r.setC4(baru);
                this.svc.save(r);
                diubah++;
            }
        }
        ra.addFlashAttribute("msg", "Aturan ditambahkan; " + diubah + " responden dipetakan ulang.");
        return back(surveyId, 1);
    }

    /* ======================================================= skor publikasi */

    /**
     * Menyimpan skor resmi dari laporan bertandatangan.
     *
     * <p>Hitung ulang dari berkas jawaban 2025 menghasilkan angka yang berbeda
     * seperseratusan dari laporan. Alih-alih memaksakan salah satunya, keduanya
     * disimpan dan ditampilkan berdampingan.
     */
    @PostMapping({"/qms/csat/{sid}/published"})
    public String savePublished(@PathVariable Long sid,
                                @RequestParam(required = false) String overall,
                                @RequestParam(required = false) String responden,
                                @RequestParam(required = false) String[] kode,
                                @RequestParam(required = false) String[] skor,
                                Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin.");
            return back(sid, 2);
        }
        BlimsMasterItem sv = this.svc.master(sid);
        if (sv == null || !"QMS_SURVEY".equals(sv.getModule())) {
            return "redirect:/qms/p/customer-feedback";
        }
        sv.setNum1(angka(overall));
        sv.setNum2(angka(responden));
        this.svc.save(sv);

        if (kode != null && skor != null && kode.length == skor.length) {
            for (int i = 0; i < kode.length; i++) {
                for (BlimsMasterItem pr : this.svc.children("QMS_CSPARAM", sid)) {
                    if (nz(kode[i]).equals(nz(pr.getCode()))) {
                        pr.setNum1(angka(skor[i]));
                        this.svc.save(pr);
                        break;
                    }
                }
            }
        }
        ra.addFlashAttribute("msg", "Skor publikasi disimpan.");
        return back(sid, 2);
    }

    /**
     * Menambah satu butir tren tahun historis.
     *
     * <p>Tahun 2021-2024 tidak punya berkas jawaban di sistem - hanya skor
     * publikasi. Dimodelkan sebagai survei tanpa responden berisi baris
     * QMS_CSPARAM, sehingga pembaca tren cukup satu aturan dan tidak perlu
     * module tren tersendiri.
     */
    @PostMapping({"/qms/csat/trend"})
    public String saveTrend(@RequestParam Long surveyId,
                            @RequestParam String tahun,
                            @RequestParam String item,
                            @RequestParam String skor,
                            Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin.");
            return back(surveyId, 2);
        }
        Double nilai = angka(skor);
        if (nz(tahun).isEmpty() || nz(item).isEmpty() || nilai == null) {
            ra.addFlashAttribute("err", "Tahun, item, dan skor wajib diisi.");
            return back(surveyId, 2);
        }
        BlimsMasterItem sv = null;
        for (BlimsMasterItem s : this.svc.masters("QMS_SURVEY")) {
            if (nz(tahun).equals(nz(s.getC1()))) {
                sv = s;
                break;
            }
        }
        if (sv == null) {
            int th = 0;
            try {
                th = Integer.parseInt(nz(tahun));
            } catch (Exception e) {
                ra.addFlashAttribute("err", "Tahun tidak valid.");
                return back(surveyId, 2);
            }
            sv = this.svc.save(BlimsMasterItem.builder()
                    .module("QMS_SURVEY")
                    .code("SVY-" + th + "-01")
                    .name("Survei Kepuasan Pelanggan " + th)
                    .c1(String.valueOf(th)).c2("Tahunan")
                    .description("Data historis - hanya skor publikasi, tanpa berkas jawaban.")
                    .orderNo(Integer.valueOf(th * 100 + 1))
                    .status("Selesai").build());
        }
        BlimsMasterItem pr = null;
        for (BlimsMasterItem x : this.svc.children("QMS_CSPARAM", sv.getId())) {
            if (nz(item).equalsIgnoreCase(nz(x.getC1())) || nz(item).equalsIgnoreCase(nz(x.getName()))) {
                pr = x;
                break;
            }
        }
        if (pr == null) {
            int n = this.svc.children("QMS_CSPARAM", sv.getId()).size();
            pr = BlimsMasterItem.builder().module("QMS_CSPARAM").parentId(sv.getId())
                    .code("P" + (n + 1)).orderNo(Integer.valueOf(n + 1)).status("Active").build();
        }
        pr.setName(BlimsQmsCsat.cut(nz(item), 250));
        pr.setC1(BlimsQmsCsat.cut(nz(item), 255));
        pr.setNum1(nilai);
        this.svc.save(pr);
        ra.addFlashAttribute("msg", "Butir tren " + nz(tahun) + " - " + nz(item) + " disimpan.");
        return back(surveyId, 2);
    }

    /* ============================================== metadata memorandum */

    @PostMapping({"/qms/csat/report/{rid}/memo"})
    public String saveMemo(@PathVariable Long rid,
                           @RequestParam(required = false) String nomor,
                           @RequestParam(required = false) String tanggal,
                           @RequestParam(required = false) String dari,
                           @RequestParam(required = false) String kepada,
                           @RequestParam(required = false) String perihal,
                           Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem r = this.svc.master(rid);
        if (r == null || !"QMS_SURVEYREPORT".equals(r.getModule())) {
            return "redirect:/qms/p/customer-feedback";
        }
        Long sid = r.getParentId();
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin.");
            return back(sid, 4);
        }
        r.setC5(nz(nomor));
        r.setC2(nz(tanggal));
        r.setC7(nz(dari));
        r.setC8(nz(kepada));
        r.setDescription(BlimsQmsCsat.cut(nz(perihal), 1000));
        this.svc.save(r);
        ra.addFlashAttribute("msg", "Metadata memorandum disimpan.");
        return back(sid, 4);
    }

    /* ==================================================================== util */

    private static Double angka(String s) {
        String t = nz(s).replace(',', '.');
        if (t.isEmpty()) {
            return null;
        }
        try {
            return Double.valueOf(Double.parseDouble(t));
        } catch (Exception e) {
            return null;
        }
    }

    private static String nz(String s) {
        return s == null ? "" : s.trim();
    }
}
