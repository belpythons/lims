package com.badak.laboratory.blims;

import com.badak.laboratory.service.HrEmployeeService;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Menentukan atasan yang harus menyetujui sebuah sample, dan mengirim surel
 * pemberitahuan ke alamatnya.
 *
 * <p><b>Kegagalan surel tidak pernah menggagalkan submit.</b> Setiap kesalahan
 * ditangkap dan diubah jadi teks status yang disimpan di
 * {@code BlimsSample.approvalMailStatus} lalu ditampilkan di halaman Superior
 * Approval, sehingga jelas mana yang benar-benar terkirim dan mana yang tidak —
 * bukan gagal diam-diam.
 *
 * <p>Relay surel: {@code mail.badaklng.com:25}, diperiksa 2026-08-19 menjawab
 * {@code 220 utildom.badaklng.com Ready} dan EHLO-nya tidak menawarkan AUTH,
 * jadi tanpa kredensial. Host {@code 10.10.1.5} yang dipakai repo template
 * engineering TIDAK terjangkau dari 10.10.1.187 (connection refused).
 *
 * <p>Kalau {@code spring.mail.host} tidak diisi, Spring tidak membuat bean
 * JavaMailSender sama sekali — karena itu bean-nya diambil lewat ObjectProvider
 * dan ketiadaannya dianggap "fitur dimatikan", bukan error saat boot.
 */
@Service
public class BlimsApprovalMailService {

    private static final Logger log = LoggerFactory.getLogger(BlimsApprovalMailService.class);

    private final HrEmployeeService hr;
    private final ObjectProvider<JavaMailSender> mailSender;

    @Value("${blims.approval.mail.enabled:true}")
    private boolean aktif;

    @Value("${blims.approval.mail.from:no-reply@badaklng.com}")
    private String pengirim;

    /** Alamat pangkal untuk tautan di dalam surel, mis. http://10.10.1.187:8103/blims */
    @Value("${blims.approval.base-url:http://10.10.1.187:8103/blims}")
    private String baseUrl;

    /**
     * Kalau diisi, SELURUH surel persetujuan dibelokkan ke alamat ini dan tidak
     * satu pun dikirim ke alamat atasan yang sebenarnya.
     *
     * <p>Ada supaya alur surel bisa diuji dengan data produksi sungguhan tanpa
     * risiko mengirim permintaan persetujuan ke supervisor asli. Alamat atasan
     * yang seharusnya dituju tetap dicatat di status supaya hasil ujinya bisa
     * diperiksa. Kosongkan kalau sudah siap dipakai sungguhan.
     */
    @Value("${blims.approval.mail.override-to:}")
    private String alihkanKe;

    public BlimsApprovalMailService(HrEmployeeService hr, ObjectProvider<JavaMailSender> mailSender) {
        this.hr = hr;
        this.mailSender = mailSender;
    }

    /**
     * Mencari atasan submitter lalu menyalin identitasnya ke sample.
     * Tidak menyimpan; pemanggil yang melakukan save.
     *
     * <p>Kalau satu jabatan atasan dipegang lebih dari satu orang (terjadi di
     * data HR, mis. SUPERVISOR SHIFT A dipegang dua orang), yang pertama secara
     * alfabet yang dipakai sebagai penanggung jawab, dan sisanya ikut dikirimi
     * surel — supaya tidak ada permintaan yang menggantung karena menunggu
     * orang yang sedang tidak bertugas.
     */
    public List<Map<String, String>> tetapkanAtasan(BlimsSample s) {
        List<Map<String, String>> atasan =
                this.hr.atasanDari(s.getSubmitterNik(), s.getSubmitterCode());
        if (atasan.isEmpty()) {
            s.setSuperiorNik(null);
            s.setSuperiorName(null);
            s.setSuperiorEmail(null);
            s.setSuperiorPosition(null);
            return atasan;
        }
        Map<String, String> utama = atasan.get(0);
        s.setSuperiorNik(kosongJadiNull(utama.get("nik")));
        s.setSuperiorName(kosongJadiNull(utama.get("name")));
        s.setSuperiorEmail(kosongJadiNull(utama.get("email")));
        s.setSuperiorPosition(kosongJadiNull(utama.get("jabatan")));
        return atasan;
    }

    /**
     * Mengirim permintaan persetujuan. Mengembalikan teks status yang layak
     * ditampilkan ke pengguna — tidak pernah melempar exception.
     */
    public String kirimPermintaanPersetujuan(BlimsSample s, List<Map<String, String>> atasan) {
        if (!this.aktif) {
            return "MATI (blims.approval.mail.enabled=false)";
        }
        JavaMailSender sender = this.mailSender.getIfAvailable();
        if (sender == null) {
            return "MATI (spring.mail.host belum diisi)";
        }
        if (atasan == null || atasan.isEmpty()) {
            return "TANPA ATASAN (POS_REPORT_TO submitter tidak ketemu di HR)";
        }
        java.util.List<String> tujuan = new java.util.ArrayList<>();
        for (Map<String, String> a : atasan) {
            String em = a.get("email");
            if (em != null && em.contains("@") && !tujuan.contains(em.trim())) {
                tujuan.add(em.trim());
            }
        }
        if (tujuan.isEmpty()) {
            return "TANPA ALAMAT (atasan ketemu tapi email kosong di HR)";
        }

        String seharusnya = String.join(", ", tujuan);
        boolean dialihkan = this.alihkanKe != null && this.alihkanKe.contains("@");
        if (dialihkan) {
            tujuan = new java.util.ArrayList<>();
            tujuan.add(this.alihkanKe.trim());
            log.info("Surel persetujuan {} DIALIHKAN ke {} (seharusnya {})",
                    s.getSampleCode(), this.alihkanKe.trim(), seharusnya);
        }
        try {
            /* MimeMessage, bukan SimpleMailMessage: surel dikirim dalam dua versi
               sekaligus (teks polos + HTML). Klien surel memilih sendiri, jadi
               yang membuka lewat aplikasi jadul tetap terbaca rapi. */
            javax.mail.internet.MimeMessage mm = sender.createMimeMessage();
            org.springframework.mail.javamail.MimeMessageHelper h =
                    new org.springframework.mail.javamail.MimeMessageHelper(mm, true, "UTF-8");
            h.setFrom(this.pengirim);
            h.setTo(tujuan.toArray(new String[0]));
            h.setSubject((dialihkan ? "[UJI] " : "") + "[B-LIMS] Permintaan persetujuan sample "
                    + nz(s.getSampleCode()) + " - " + nz(s.getSubmitterCode()));
            h.setText(susunTeks(s, dialihkan ? seharusnya : null),
                      susunHtml(s, dialihkan ? seharusnya : null));
            sender.send(mm);
            log.info("Surel persetujuan {} terkirim ke {}", s.getSampleCode(), tujuan);
            return dialihkan
                    ? "UJI, dialihkan ke " + this.alihkanKe.trim()
                            + " (seharusnya " + seharusnya + ")"
                    : "TERKIRIM ke " + seharusnya;
        }
        catch (Exception e) {
            log.warn("Surel persetujuan {} GAGAL: {}", s.getSampleCode(), e.toString());
            String sebab = e.getMessage() == null ? e.toString() : e.getMessage();
            if (sebab.length() > 180) {
                sebab = sebab.substring(0, 180);
            }
            return "GAGAL: " + sebab;
        }
    }

    /* ==================================================================
       Penyusun isi surel.

       Dua cacat yang baru kelihatan setelah surelnya benar-benar dibaca di
       kotak masuk, bukan dari membaca kode:

       1. "Plant / Unit" dirakit sebagai plant + " / " + unit tanpa memeriksa
          isinya, jadi ketika keduanya kosong yang tercetak adalah garis miring
          sendirian: "Plant / Unit      :  /".
       2. "Target Completion" memakai String.valueOf(tanggal) yang menghasilkan
          teks "null" untuk tanggal kosong; nz() lalu mengubahnya jadi string
          hampa, sehingga barisnya tercetak kosong melompong.

       Sekarang semua nilai lewat isiAtau(), dan Plant/Unit dirakit hanya dari
       bagian yang benar-benar ada.
       ================================================================== */

    private static final String KOSONG = "-";

    /** Nilai apa adanya, atau tanda hubung kalau tidak ada isinya. */
    private static String isiAtau(Object v) {
        if (v == null) {
            return KOSONG;
        }
        String t = String.valueOf(v).trim();
        return t.isEmpty() || "null".equals(t) ? KOSONG : t;
    }

    /** Menggabungkan dua bagian dengan pemisah, melewati yang kosong. */
    private static String gabung(Object a, Object b, String pemisah) {
        String x = isiAtau(a);
        String y = isiAtau(b);
        if (KOSONG.equals(x) && KOSONG.equals(y)) {
            return KOSONG;
        }
        if (KOSONG.equals(x)) {
            return y;
        }
        if (KOSONG.equals(y)) {
            return x;
        }
        return x + pemisah + y;
    }

    /** Alamat halaman persetujuan untuk sample ini. */
    private String tautan(BlimsSample s) {
        return this.baseUrl + "/laboratory/sample-approval?sampleCode=" + nz(s.getSampleCode());
    }

    /** Isian yang sama dipakai versi teks maupun versi HTML. */
    private String[][] rincian(BlimsSample s) {
        String submitter = isiAtau(s.getSubmitterCode());
        if (s.getSubmitterNik() != null && !s.getSubmitterNik().trim().isEmpty()) {
            submitter = submitter + " (" + s.getSubmitterNik().trim() + ")";
        }
        return new String[][] {
            { "RLS Number",        isiAtau(s.getBatchCode()) },
            { "Sample Code",       isiAtau(s.getSampleCode()) },
            { "Substance",         isiAtau(s.getSubstanceCode()) },
            { "Plant / Unit",      gabung(s.getPlant(), s.getUnitName(), " / ") },
            { "Submitter",         submitter },
            { "Priority",          isiAtau(s.getPriority()) },
            { "Sampling",          gabung(s.getDateOfSampling(), s.getTimeSampled(), " ") },
            { "Target Completion", gabung(s.getTargetCompletionDate(), s.getTargetCompletionTime(), " ") },
            { "Description",       isiAtau(s.getDescription()) },
        };
    }

    /** Versi teks polos, untuk klien surel yang tidak menampilkan HTML. */
    private String susunTeks(BlimsSample s, String seharusnya) {
        StringBuilder b = new StringBuilder();
        if (seharusnya != null) {
            b.append("*** SUREL UJI COBA ***\n");
            b.append("Aslinya akan dikirim ke: ").append(seharusnya).append('\n');
            b.append("Tidak perlu ditindaklanjuti.\n\n");
        }
        b.append("Permintaan persetujuan sample dari Laboratorium PT Badak NGL.\n\n");
        String[][] r = rincian(s);
        for (int i = 0; i < r.length; i++) {
            b.append("  ").append(padKanan(r[i][0], 18)).append(": ").append(r[i][1]).append('\n');
        }
        b.append("\nPersetujuan dilakukan di B-LIMS, menu Sample Workflow > Submit & Approval:\n");
        b.append("  ").append(tautan(s)).append('\n');
        b.append("\nSelama belum disetujui, sample ini tidak muncul di Reception and Allocation\n");
        b.append("sehingga laboratorium belum bisa menerimanya.\n");
        b.append("\n-- \nSurel ini dikirim otomatis oleh B-LIMS. Mohon tidak dibalas.\n");
        return b.toString();
    }

    private static String padKanan(String t, int n) {
        StringBuilder b = new StringBuilder(t);
        while (b.length() < n) {
            b.append(' ');
        }
        return b.toString();
    }

    /**
     * Versi HTML.
     *
     * <p>Sengaja memakai tabel dan gaya inline, bukan CSS di kepala berkas:
     * banyak klien surel (Outlook desktop terutama) membuang blok style dan
     * tidak mengenal flexbox/grid. Tidak ada gambar dari luar supaya tidak
     * diblokir sebagai pelacak dan tidak bocor kalau surelnya diteruskan.
     */
    private String susunHtml(BlimsSample s, String seharusnya) {
        StringBuilder b = new StringBuilder();
        b.append("<div style=\"margin:0;padding:22px 12px;background:#eef2f1;")
         .append("font-family:Segoe UI,Roboto,Helvetica,Arial,sans-serif\">");
        b.append("<table role=\"presentation\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" ")
         .append("style=\"max-width:620px;margin:0 auto;width:100%;background:#ffffff;")
         .append("border-radius:10px;overflow:hidden;box-shadow:0 2px 10px rgba(16,32,44,.10)\">");

        if (seharusnya != null) {
            b.append("<tr><td style=\"background:#8a6100;color:#fff;padding:9px 22px;")
             .append("font-size:12.5px;line-height:1.5\"><b>SUREL UJI COBA</b> &mdash; aslinya akan ")
             .append("dikirim ke ").append(html(seharusnya)).append(". Tidak perlu ditindaklanjuti.</td></tr>");
        }

        b.append("<tr><td style=\"background:#0d5c4a;color:#ffffff;padding:18px 22px\">")
         .append("<div style=\"font-size:12px;letter-spacing:1.4px;opacity:.85\">PT BADAK NGL &middot; B-LIMS</div>")
         .append("<div style=\"font-size:19px;font-weight:700;margin-top:3px\">Permintaan Persetujuan Sample</div>")
         .append("</td></tr>");

        b.append("<tr><td style=\"padding:20px 22px 6px;font-size:13.5px;color:#33424d;line-height:1.6\">")
         .append("Sample berikut telah di-submit dan menunggu persetujuan Anda sebagai atasan submitter.")
         .append("</td></tr>");

        b.append("<tr><td style=\"padding:6px 22px 0\">")
         .append("<table role=\"presentation\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" width=\"100%\" ")
         .append("style=\"font-size:13.2px;color:#22303a\">");
        String[][] r = rincian(s);
        for (int i = 0; i < r.length; i++) {
            String garis = i == 0 ? "" : "border-top:1px solid #eef2f4;";
            b.append("<tr><td style=\"").append(garis)
             .append("padding:8px 10px 8px 0;color:#6b7a86;white-space:nowrap;vertical-align:top;width:38%\">")
             .append(html(r[i][0])).append("</td>")
             .append("<td style=\"").append(garis)
             .append("padding:8px 0;font-weight:600;vertical-align:top\">")
             .append(html(r[i][1])).append("</td></tr>");
        }
        b.append("</table></td></tr>");

        b.append("<tr><td style=\"padding:20px 22px 6px\">")
         .append("<a href=\"").append(html(tautan(s))).append("\" ")
         .append("style=\"display:inline-block;background:#0d5c4a;color:#ffffff;text-decoration:none;")
         .append("padding:11px 22px;border-radius:6px;font-size:14px;font-weight:700\">")
         .append("Buka Halaman Persetujuan</a></td></tr>");

        b.append("<tr><td style=\"padding:8px 22px 18px;font-size:12.2px;color:#6b7a86;line-height:1.6\">")
         .append("Selama belum disetujui, sample ini tidak muncul di <b>Reception and Allocation</b> ")
         .append("sehingga laboratorium belum bisa menerimanya.</td></tr>");

        b.append("<tr><td style=\"background:#f6f9f8;padding:12px 22px;font-size:11.5px;color:#8a97a1;")
         .append("border-top:1px solid #e6ecea\">Surel ini dikirim otomatis oleh B-LIMS. Mohon tidak dibalas.")
         .append("</td></tr>");

        b.append("</table></div>");
        return b.toString();
    }

    /** Meloloskan teks apa adanya ke dalam HTML, tanpa jadi markup. */
    private static String html(String t) {
        if (t == null) {
            return "";
        }
        return t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static String nz(String s) {
        return s == null || "null".equals(s) ? "" : s;
    }

    private static String kosongJadiNull(String s) {
        return s == null || s.trim().isEmpty() ? null : s.trim();
    }
}
