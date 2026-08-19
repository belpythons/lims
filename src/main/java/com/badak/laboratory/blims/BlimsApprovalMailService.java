package com.badak.laboratory.blims;

import com.badak.laboratory.service.HrEmployeeService;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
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
            SimpleMailMessage m = new SimpleMailMessage();
            m.setFrom(this.pengirim);
            m.setTo(tujuan.toArray(new String[0]));
            m.setSubject((dialihkan ? "[UJI] " : "") + "[B-LIMS] Permintaan persetujuan sample " + s.getSampleCode()
                    + " — " + nz(s.getSubmitterCode()));
            m.setText(susunIsi(s)
                    + (dialihkan ? "\n\n---\nSUREL UJI COBA. Aslinya akan dikirim ke: "
                                 + seharusnya + "\n" : ""));
            sender.send(m);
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

    private String susunIsi(BlimsSample s) {
        StringBuilder b = new StringBuilder();
        b.append("Permintaan persetujuan sample dari Laboratorium PT Badak NGL.\n\n");
        b.append("  RLS Number        : ").append(nz(s.getBatchCode())).append('\n');
        b.append("  Sample Code       : ").append(nz(s.getSampleCode())).append('\n');
        b.append("  Substance         : ").append(nz(s.getSubstanceCode())).append('\n');
        b.append("  Plant / Unit      : ").append(nz(s.getPlant())).append(" / ").append(nz(s.getUnitName())).append('\n');
        b.append("  Submitter         : ").append(nz(s.getSubmitterCode()));
        if (s.getSubmitterNik() != null && !s.getSubmitterNik().isEmpty()) {
            b.append(" (").append(s.getSubmitterNik()).append(')');
        }
        b.append('\n');
        b.append("  Priority          : ").append(nz(s.getPriority())).append('\n');
        b.append("  Sampling          : ").append(nz(String.valueOf(s.getDateOfSampling())))
         .append(' ').append(nz(s.getTimeSampled())).append('\n');
        b.append("  Target Completion : ").append(nz(String.valueOf(s.getTargetCompletionDate())))
         .append(' ').append(nz(s.getTargetCompletionTime())).append('\n');
        b.append("  Description       : ").append(nz(s.getDescription())).append('\n');
        b.append("\nPersetujuan dilakukan di B-LIMS, menu Sample Workflow > Submit & Approval:\n");
        b.append("  ").append(this.baseUrl).append("/laboratory/sample-approval?sampleCode=")
         .append(nz(s.getSampleCode())).append('\n');
        b.append("\nSelama belum disetujui, sample ini tidak muncul di Reception and Allocation\n");
        b.append("sehingga laboratorium belum bisa menerimanya.\n");
        b.append("\n-- \nSurel ini dikirim otomatis oleh B-LIMS. Mohon tidak dibalas.\n");
        return b.toString();
    }

    private static String nz(String s) {
        return s == null || "null".equals(s) ? "" : s;
    }

    private static String kosongJadiNull(String s) {
        return s == null || s.trim().isEmpty() ? null : s.trim();
    }
}
