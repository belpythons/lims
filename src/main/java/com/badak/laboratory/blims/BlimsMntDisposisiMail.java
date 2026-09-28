package com.badak.laboratory.blims;

import java.io.File;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

/**
 * Surel disposisi Berita Acara Kerusakan Alat (#54, 28 Sep 2026) ke Analyst
 * Daily, Supervisor, dan Chemist.
 *
 * <p>Mengikuti aturan {@link BlimsApprovalMailService}: kegagalan surel TIDAK
 * menggagalkan disposisi - statusnya dikembalikan sebagai teks dan disimpan per
 * penerima, jadi terlihat mana yang terkirim dan mana yang tidak.
 *
 * <p>{@code blims.mnt.dispo.mail.override-to} bawaannya MENGIKUTI
 * {@code blims.approval.mail.override-to}: selama aplikasi masih dalam mode uji
 * (surel approval dibelokkan ke satu alamat), surel disposisi juga dibelokkan ke
 * alamat itu. Alamat penerima sebenarnya tetap tertulis di badan surel dan di
 * status, supaya hasil uji bisa diperiksa. Kosongkan untuk kirim sungguhan.
 */
@Service
public class BlimsMntDisposisiMail {

    private static final Logger log = LoggerFactory.getLogger(BlimsMntDisposisiMail.class);
    private static final long MAKS_LAMPIRAN = 10L * 1024 * 1024;

    private final ObjectProvider<JavaMailSender> mailSender;

    @Value("${blims.mnt.dispo.mail.enabled:${blims.approval.mail.enabled:true}}")
    private boolean aktif;

    @Value("${blims.approval.mail.from:no-reply@badaklng.com}")
    private String pengirim;

    @Value("${blims.approval.base-url:http://10.10.1.187:8103/blims}")
    private String baseUrl;

    @Value("${blims.mnt.dispo.mail.override-to:${blims.approval.mail.override-to:}}")
    private String alihkanKe;

    public BlimsMntDisposisiMail(ObjectProvider<JavaMailSender> mailSender) {
        this.mailSender = mailSender;
    }

    private static String h(Object o) {
        return HtmlUtils.htmlEscape(o == null ? "" : String.valueOf(o));
    }

    /**
     * @param posisi   label posisi penerima (mis. "Supervisor")
     * @param penerima uid, nama, email
     * @param ba       ringkasan berita acara (asetKode, asetNama, laporan, uraian, tglLapor,
     *                 pelapor, lokasi, merk, seri, ket)
     * @param ttd      berkas berita acara bertanda tangan (boleh null)
     * @param ttdNama  nama asli berkas itu
     * @param oleh     yang mendisposisikan
     * @param catatan  catatan disposisi (boleh kosong)
     * @return teks status singkat untuk disimpan
     */
    public String kirim(String posisi, Map<String, String> penerima, Map<String, Object> ba,
                        File ttd, String ttdNama, String oleh, String catatan) {
        if (!aktif) return "MATI (surel dinonaktifkan)";
        JavaMailSender sender = this.mailSender.getIfAvailable();
        if (sender == null) return "MATI (spring.mail.host kosong)";
        String asli = penerima.get("email");
        if (asli == null || asli.trim().isEmpty()) return "GAGAL: penerima tanpa alamat surel";
        boolean alih = alihkanKe != null && !alihkanKe.trim().isEmpty();
        String tujuan = alih ? alihkanKe.trim() : asli.trim();
        try {
            javax.mail.internet.MimeMessage mm = sender.createMimeMessage();
            MimeMessageHelper m = new MimeMessageHelper(mm, true, "UTF-8");
            m.setFrom(pengirim);
            m.setTo(tujuan);
            m.setSubject((alih ? "[UJI] " : "") + "[B-LIMS] Disposisi Berita Acara Kerusakan Alat - "
                    + ba.get("asetKode") + " (" + posisi + ")");
            String link = baseUrl + "/mnt/damage?q="
                    + java.net.URLEncoder.encode(String.valueOf(
                        ba.get("laporan") == null || String.valueOf(ba.get("laporan")).isEmpty()
                            ? ba.get("asetKode") : ba.get("laporan")), "UTF-8");
            StringBuilder t = new StringBuilder();
            t.append("<div style=\"font-family:Arial,sans-serif;font-size:14px;color:#1b2b28\">");
            if (alih) {
                t.append("<p style=\"background:#fff3cd;padding:8px 10px;border-radius:6px\"><b>MODE UJI</b>: surel ini ")
                 .append("seharusnya dikirim ke ").append(h(penerima.get("nama"))).append(" &lt;")
                 .append(h(asli)).append("&gt;.</p>");
            }
            t.append("<p>Yth. ").append(h(penerima.get("nama"))).append(" (").append(h(posisi)).append("),</p>")
             .append("<p>Berita Acara Kerusakan Alat berikut telah lengkap dan didisposisikan kepada Anda oleh <b>")
             .append(h(oleh)).append("</b> untuk ditindaklanjuti.</p>")
             .append("<table cellpadding=\"5\" style=\"border-collapse:collapse;font-size:13px\">");
            baris(t, "Alat", ba.get("asetKode") + " - " + ba.get("asetNama"));
            baris(t, "Merk / No. Seri", ba.get("merk") + " / " + ba.get("seri"));
            baris(t, "Lokasi", ba.get("lokasi"));
            baris(t, "No. Laporan", ba.get("laporan"));
            baris(t, "Tanggal Lapor", ba.get("tglLapor"));
            baris(t, "Pelapor", ba.get("pelapor"));
            baris(t, "Uraian Kerusakan", ba.get("uraian"));
            baris(t, "Rincian", ba.get("ket"));
            if (catatan != null && !catatan.trim().isEmpty()) baris(t, "Catatan Disposisi", catatan);
            t.append("</table>")
             .append("<p>Mohon isi <b>Tindakan Perbaikan</b> yang sudah dilakukan pada catatan kerusakan di B-LIMS:<br>")
             .append("<a href=\"").append(h(link)).append("\">").append(h(link)).append("</a></p>");
            boolean lampir = ttd != null && ttd.isFile() && ttd.length() <= MAKS_LAMPIRAN;
            if (lampir) t.append("<p>Berita acara bertanda tangan terlampir.</p>");
            t.append("<p style=\"color:#6b7a76;font-size:12px\">Surel otomatis B-LIMS - Maintenance &amp; Calibration.</p></div>");
            m.setText(t.toString(), true);
            if (lampir) m.addAttachment(ttdNama == null || ttdNama.isEmpty() ? ttd.getName() : ttdNama, ttd);
            sender.send(mm);
            return alih ? "TERKIRIM (uji -> " + tujuan + ")" : "TERKIRIM";
        } catch (Exception e) {
            log.warn("Surel disposisi ke {} gagal: {}", tujuan, e.toString());
            String p = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            return "GAGAL: " + (p.length() > 150 ? p.substring(0, 150) : p);
        }
    }

    private static void baris(StringBuilder t, String k, Object v) {
        String s = v == null ? "" : String.valueOf(v).trim();
        if (s.isEmpty() || "null".equals(s) || " / ".equals(s) || "null / null".equals(s)) s = "-";
        t.append("<tr><td style=\"color:#6b7a76;vertical-align:top;white-space:nowrap\">").append(h(k))
         .append("</td><td>").append(h(s)).append("</td></tr>");
    }
}
