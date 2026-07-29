package com.badak.laboratory.blims;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Pengisian dari DAFTAR RESMI Badak LNG — bukan data contoh.
 *
 * Isi ketiga daftar di bawah disalin apa adanya dari dokumen terkendali milik
 * Laboratory & Environment Control yang diberikan client:
 *
 *   PM/008  Prosedur Internal Audit & Kaji Ulang Manajemen
 *           (No. Terbit 3, No. Revisi 7, 20 November 2024, cap CONTROLLED)
 *           -> §5 Lampiran  : 7 formulir resmi
 *           -> §4.4.3.2     : 11 agenda baku Kaji Ulang Manajemen
 *
 *   FL/ACT.03  Jadwal Kegiatan Mutu (No. Terbit 3, No. Revisi 0, 17 Agustus 2020;
 *              No. Rekaman FL/ACT.03/12/2020) -> 20 baris kegiatan mutu
 *
 * Yang TIDAK diisi otomatis (karena tidak boleh dikarang):
 *   - bulan pelaksanaan tiap kegiatan  -> dicentang sendiri oleh pengguna
 *   - nomor revisi formulir yang tidak tertulis di dokumen -> dibiarkan kosong
 *   - PIC, tanggal, dan pembahasan agenda
 *
 * Semua operasi IDEMPOTEN: baris yang namanya/nomornya sudah ada dilewati,
 * sehingga tombol boleh ditekan berulang tanpa menggandakan data.
 */
@Controller
public class BlimsQmsStandardController {

    /** Sumber: PM/008 §5 LAMPIRAN. {kode, judul, kategori, dokumen terkait, no. revisi bila tertulis} */
    static final String[][] FORMS = {
            {"FL/ADK.01", "Laporan Temuan Ketidaksesuaian",              "Rekaman Mutu", "PM/008", ""},
            {"FL/ADK.02", "Check List Internal Audit Mutu Laboratorium", "Rekaman Mutu", "PM/008", ""},
            {"FL/ADK.03", "Daftar Status Tindakan Perbaikan dan Pencegahan", "Rekaman Mutu", "PM/008", ""},
            {"FL/ADK.04", "Agenda Internal Audit",                       "Rekaman Mutu", "PM/008", ""},
            {"FL/ADK.05", "Surat Undangan",                              "Rekaman Mutu", "PM/008", ""},
            {"FL/ACT.03", "Jadwal Kegiatan Mutu",                        "Rekaman Mutu", "PM/008", "0"},
            {"FL/FIL.01", "Notulen Rapat & Daftar Hadir",                "Rekaman Mutu", "PM/008", ""},
    };

    /** Sumber: FL/ACT.03 Jadwal Kegiatan Mutu. {nama kegiatan, referensi prosedur} */
    static final String[][] KEGIATAN = {
            {"Audit Internal", "PM/008"},
            {"Kaji Ulang Dokumen", "PM/001"},
            {"Kaji Ulang Manajemen", "PM/008"},
            {"Pelatihan Teknis Lingkungan", ""},
            {"Evaluasi Pemasok", ""},
            {"Uji Banding Antar Analyst Wet Lab", ""},
            {"Uji Banding Antar Analyst Gas Lab", ""},
            {"Komparasi Test Antar GC — Gas Lab & LNG Lab", ""},
            {"Komparasi Test Antar GC — Antar GC Gas Lab", ""},
            {"Komparasi Test Antar GC — Antar GC LNG Lab (atm/Vacuum)", ""},
            {"Komparasi Test Wet Lab — AAS", ""},
            {"Komparasi Test Wet Lab — pH Meter", ""},
            {"Komparasi Test Wet Lab — Spectrophotometer", ""},
            {"Komparasi Test Wet Lab — Conductometer", ""},
            {"Korelasi Eksternal Feed Gas (ILM)", ""},
            {"Korelasi Eksternal LNG (DS LNG)", ""},
            {"Uji Profisiensi Air Limbah (WP ERA)", ""},
            {"Evaluasi Pelatihan", ""},
            {"Standarisasi RSG Gas Lab", ""},
            {"Evaluasi Umpan Balik Customer", ""},
    };

    /** Sumber: PM/008 §4.4.3.2 — agenda minimal kaji ulang manajemen. */
    static final String[] AGENDA = {
            "Kecocokan kebijakan dan prosedur serta keefektifannya",
            "Laporan dari staf manajerial dan personil Shift Supervisor",
            "Hasil audit internal terakhir",
            "Tindakan perbaikan dan pencegahan",
            "Assesmen oleh badan eksternal",
            "Hasil uji banding antar laboratorium dan uji profisiensi",
            "Perubahan volume dan jenis pekerjaan",
            "Umpan balik Customer",
            "Rekomendasi peningkatan",
            "Pengaduan",
            "Faktor-faktor relevan lainnya",
    };

    /** Sumber: PM/008 §4.2.1.3 — Penyusunan rencana dan persiapan Internal Audit (FL/ADK.04). */
    static final String[] AUDIT_AGENDA = {
            "Tujuan dan ruang lingkup audit",
            "Identifikasi orang-orang yang bertanggung jawab langsung atas implementasi sistem manajemen laboratorium",
            "Identifikasi dokumen acuan",
            "Identifikasi area assesmen",
            "Tanggal pelaksanaan audit dan lama waktu pelaksanaan audit",
            "Menyiapkan kebutuhan pelaksanaan audit seperti check list, form report, summary internal audit",
    };

    private final BlimsService svc;

    public BlimsQmsStandardController(BlimsService svc) {
        this.svc = svc;
    }

    private boolean canWrite(Authentication auth) {
        if (auth == null) return false;
        return auth.getAuthorities().stream().anyMatch(a ->
                a.getAuthority().equals("ROLE_ADMIN")
                        || a.getAuthority().equals("ROLE_MANAGER")
                        || a.getAuthority().equals("ROLE_REVIEWER"));
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }

    /** kunci pembanding: abaikan beda spasi/huruf besar-kecil supaya tidak dobel. */
    private static String key(String s) {
        return nz(s).toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    private static String hasil(int tambah, int lewat, String satuan) {
        if (tambah == 0) return "Semua " + satuan + " standar sudah ada — tidak ada yang ditambahkan.";
        return tambah + " " + satuan + " ditambahkan"
                + (lewat > 0 ? ", " + lewat + " dilewati karena sudah ada." : ".");
    }

    /* ================= 1. Formulir resmi (PM/008 §5) ================= */

    @PostMapping({"/blims/qms/form/seed-standard"})
    public String seedForms(Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin.");
            return "redirect:/blims/qms/p/forms";
        }
        Set<String> ada = new HashSet<>();
        for (BlimsMasterItem f : this.svc.masters("QMS_FORM")) {
            ada.add(key(f.getCode()));
            ada.add(key(f.getName()));
        }
        int tambah = 0, lewat = 0, urut = this.svc.masters("QMS_FORM").size();
        for (String[] f : FORMS) {
            if (ada.contains(key(f[0])) || ada.contains(key(f[1]))) { lewat++; continue; }
            BlimsMasterItem it = BlimsMasterItem.builder()
                    .module("QMS_FORM").code(f[0]).name(f[1])
                    .c1(f[2]).c2(f[3]).c3(f[4])
                    .c4("Laboratory & Environment Control")
                    .description("Formulir yang dirujuk Prosedur Internal Audit & Kaji Ulang Manajemen, "
                            + "PM/008 (No. Terbit 3, No. Revisi 7, 20 November 2024). "
                            + "Berkas formulir kosong terkendali diunggah terpisah.")
                    .status("Berlaku").orderNo(++urut).build();
            this.svc.save(it);
            tambah++;
        }
        ra.addFlashAttribute("msg", hasil(tambah, lewat, "formulir"));
        return "redirect:/blims/qms/p/forms";
    }

    /* ================= 2. Kegiatan mutu (FL/ACT.03) ================= */

    @PostMapping({"/blims/qms/jadwal/{id}/seed-standard"})
    public String seedKegiatan(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/blims/qms/jadwal/" + id;
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return back; }
        BlimsMasterItem parent = this.svc.master(id);
        if (parent == null || !"QMS_JADWAL".equals(parent.getModule())) return "redirect:/blims/qms/p/jadwal-kegiatan";
        if (BlimsQmsJadwalController.isLocked(parent.getStatus())) {
            ra.addFlashAttribute("err", "Dokumen terkunci (status " + parent.getStatus() + ").");
            return back;
        }
        List<BlimsMasterItem> anak = new ArrayList<>(this.svc.children("QMS_JADWALITEM", id));
        Set<String> ada = new HashSet<>();
        for (BlimsMasterItem a : anak) ada.add(key(a.getName()));

        int tambah = 0, lewat = 0, urut = anak.size();
        for (String[] k : KEGIATAN) {
            if (ada.contains(key(k[0]))) { lewat++; continue; }
            BlimsMasterItem it = BlimsMasterItem.builder()
                    .module("QMS_JADWALITEM").parentId(id)
                    .name(k[0]).code(k[1])
                    .c4("")                       /* bulan dikosongkan — dicentang sendiri */
                    .c5("Planned")
                    .orderNo(++urut).build();
            this.svc.save(it);
            tambah++;
        }
        ra.addFlashAttribute("msg", hasil(tambah, lewat, "kegiatan")
                + (tambah > 0 ? " Bulan pelaksanaan belum diisi — silakan centang sesuai rencana tahun ini." : ""));
        return back;
    }

    /* ================= 3. Agenda kaji ulang manajemen (PM/008 §4.4.3.2) ================= */

    @PostMapping({"/blims/qms/kum/{id}/seed-standard"})
    public String seedAgenda(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/blims/qms/kum/" + id;
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return back; }
        BlimsMasterItem parent = this.svc.master(id);
        if (parent == null || !"QMS_KUM".equals(parent.getModule())) return "redirect:/blims/qms/p/kaji-ulang";
        if (BlimsQmsJadwalController.isLocked(parent.getStatus())) {
            ra.addFlashAttribute("err", "Dokumen terkunci (status " + parent.getStatus() + ").");
            return back;
        }
        List<BlimsMasterItem> anak = new ArrayList<>(this.svc.children("QMS_KUMAGENDA", id));
        Set<String> ada = new HashSet<>();
        for (BlimsMasterItem a : anak) ada.add(key(a.getName()));

        int tambah = 0, lewat = 0, urut = anak.size();
        for (String topik : AGENDA) {
            if (ada.contains(key(topik))) { lewat++; continue; }
            BlimsMasterItem it = BlimsMasterItem.builder()
                    .module("QMS_KUMAGENDA").parentId(id)
                    .name(topik).c1("Agenda Baku PM/008")
                    .orderNo(++urut).build();
            this.svc.save(it);
            tambah++;
        }
        ra.addFlashAttribute("msg", hasil(tambah, lewat, "agenda"));
        return back;
    }

    /* ================= 4. Agenda internal audit (PM/008 §4.2.1.3) ================= */

    @PostMapping({"/blims/qms/audit/{id}/seed-standard"})
    public String seedAuditAgenda(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/blims/qms/audit/" + id;
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return back; }
        BlimsMasterItem parent = this.svc.master(id);
        if (parent == null || !"QMS_AUDIT".equals(parent.getModule())) return "redirect:/blims/qms/p/internal-audit";

        List<BlimsMasterItem> anak = new ArrayList<>(this.svc.children("QMS_AUDITAGENDA", id));
        Set<String> ada = new HashSet<>();
        for (BlimsMasterItem a : anak) ada.add(key(a.getName()));

        int tambah = 0, lewat = 0, urut = anak.size();
        for (String topik : AUDIT_AGENDA) {
            if (ada.contains(key(topik))) { lewat++; continue; }
            BlimsMasterItem it = BlimsMasterItem.builder()
                    .module("QMS_AUDITAGENDA").parentId(id)
                    .name(topik).c1("Perencanaan & Persiapan (PM/008 §4.2.1.3)")
                    .orderNo(++urut).build();
            this.svc.save(it);
            tambah++;
        }
        ra.addFlashAttribute("msg", hasil(tambah, lewat, "agenda"));
        return back;
    }
}
