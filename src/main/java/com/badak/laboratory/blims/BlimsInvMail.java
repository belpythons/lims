package com.badak.laboratory.blims;

import java.util.List;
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
 * Surel modul Laboratory Inventory: peringatan stok (habis / di bawah minimum /
 * mendekati kedaluwarsa) dan pemberitahuan Return barang.
 *
 * <p>Mengikuti aturan {@link BlimsMntDisposisiMail}: kegagalan surel TIDAK
 * menggagalkan proses utama - statusnya dikembalikan sebagai teks. Selama
 * aplikasi masih dalam mode uji ({@code blims.approval.mail.override-to} terisi),
 * semua surel dibelokkan ke alamat itu dan penerima aslinya ditulis di badan
 * surel, supaya hasil uji bisa diperiksa tanpa mengganggu orang sungguhan.
 */
@Service
public class BlimsInvMail {

    private static final Logger log = LoggerFactory.getLogger(BlimsInvMail.class);

    private final ObjectProvider<JavaMailSender> mailSender;

    @Value("${blims.inv.mail.enabled:${blims.approval.mail.enabled:true}}")
    private boolean aktif;

    @Value("${blims.approval.mail.from:no-reply@badaklng.com}")
    private String pengirim;

    @Value("${blims.approval.base-url:http://10.10.1.187:8103/blims}")
    private String baseUrl;

    @Value("${blims.inv.mail.override-to:${blims.approval.mail.override-to:}}")
    private String alihkanKe;

    public BlimsInvMail(ObjectProvider<JavaMailSender> mailSender) {
        this.mailSender = mailSender;
    }

    private static String h(Object o) {
        return HtmlUtils.htmlEscape(o == null ? "" : String.valueOf(o));
    }

    public String getBaseUrl() {
        return this.baseUrl;
    }

    /**
     * Peringatan stok untuk satu penerima.
     *
     * @param posisi   label posisi (mis. "Chemist")
     * @param penerima nama, email
     * @param items    tiap elemen: kode, nama, kategori, lokasi, stok, min, satuan, kondisi, kedaluwarsa
     */
    public String kirimWarning(String posisi, Map<String, String> penerima, List<Map<String, Object>> items) {
        StringBuilder t = new StringBuilder();
        t.append("<p>Yth. ").append(h(penerima.get("nama"))).append(" (").append(h(posisi)).append("),</p>")
         .append("<p>Stok laboratorium berikut <b>memerlukan tindak lanjut</b> (habis, di bawah minimum, ")
         .append("atau kedaluwarsa dalam 4 bulan):</p>")
         .append("<table cellpadding=\"6\" style=\"border-collapse:collapse;font-size:13px;border:1px solid #d8e0de\">")
         .append("<tr style=\"background:#f1f5f4\"><th align=\"left\">Bahan</th><th align=\"left\">Kondisi</th>")
         .append("<th align=\"left\">Stok / Min</th><th align=\"left\">Kedaluwarsa Terdekat</th>")
         .append("<th align=\"left\">Lokasi</th></tr>");
        for (Map<String, Object> m : items) {
            t.append("<tr style=\"border-top:1px solid #e6ebe9\"><td><b>").append(h(m.get("kode"))).append("</b><br>")
             .append(h(m.get("nama"))).append("</td><td>").append(h(m.get("kondisi"))).append("</td><td>")
             .append(h(m.get("stok"))).append(" / ").append(h(m.get("min"))).append(" ").append(h(m.get("satuan")))
             .append("</td><td>").append(h(m.get("kedaluwarsa"))).append("</td><td>").append(h(m.get("lokasi")))
             .append("</td></tr>");
        }
        t.append("</table>")
         .append("<p>Mohon tindak lanjuti (pengajuan PNK / PR) dan catat progresnya di B-LIMS:<br><a href=\"")
         .append(h(this.baseUrl)).append("/inv/low-stock\">").append(h(this.baseUrl)).append("/inv/low-stock</a></p>");
        return kirim(posisi, penerima, "Peringatan Stok Laboratorium (" + items.size() + " bahan)", t.toString());
    }

    /**
     * Pemberitahuan Return barang.
     *
     * @param ret nomor, pekerja, nik, alasan, waktu, jumlah, daftar (List&lt;String&gt; nama barang)
     */
    @SuppressWarnings("unchecked")
    public String kirimReturn(String posisi, Map<String, String> penerima, Map<String, Object> ret) {
        StringBuilder t = new StringBuilder();
        t.append("<p>Yth. ").append(h(penerima.get("nama"))).append(" (").append(h(posisi)).append("),</p>")
         .append("<p><b>").append(h(ret.get("pekerja"))).append("</b> (No. Pekerja ").append(h(ret.get("nik")))
         .append(") telah melakukan <b>Return</b> barang laboratorium.</p>")
         .append("<table cellpadding=\"5\" style=\"border-collapse:collapse;font-size:13px\">")
         .append(baris("No. Return", ret.get("nomor")))
         .append(baris("Waktu", ret.get("waktu")))
         .append(baris("Alasan Return", ret.get("alasan")))
         .append(baris("Jumlah Barang", ret.get("jumlah")))
         .append("</table><p>Barang yang dikembalikan:</p><ul>");
        for (String b : (List<String>) ret.get("daftar")) t.append("<li>").append(h(b)).append("</li>");
        t.append("</ul>");
        return kirim(posisi, penerima, "Return Barang oleh " + ret.get("pekerja"), t.toString());
    }

    /**
     * Pemberitahuan Stock Out (check out) oleh pekerja.
     *
     * @param co nomor, pekerja, nik, waktu, jumlah, daftar (List&lt;String&gt; nama barang)
     */
    @SuppressWarnings("unchecked")
    public String kirimCheckout(String posisi, Map<String, String> penerima, Map<String, Object> co) {
        StringBuilder t = new StringBuilder();
        t.append("<p>Yth. ").append(h(penerima.get("nama"))).append(" (").append(h(posisi)).append("),</p>")
         .append("<p><b>").append(h(co.get("pekerja"))).append("</b> (No. Pekerja ").append(h(co.get("nik")))
         .append(") telah melakukan <b>Check Out (Stock Out)</b> barang laboratorium.</p>")
         .append("<table cellpadding=\"5\" style=\"border-collapse:collapse;font-size:13px\">")
         .append(baris("No. Check Out", co.get("nomor")))
         .append(baris("Waktu", co.get("waktu")))
         .append(baris("Jumlah Barang", co.get("jumlah")))
         .append("</table><p>Barang yang diambil:</p><ul>");
        for (String b : (List<String>) co.get("daftar")) t.append("<li>").append(h(b)).append("</li>");
        t.append("</ul>");
        return kirim(posisi, penerima, "Stock Out oleh " + co.get("pekerja"), t.toString());
    }

    private static String baris(String k, Object v) {
        String s = v == null ? "-" : String.valueOf(v).trim();
        if (s.isEmpty()) s = "-";
        return "<tr><td style=\"color:#6b7a76;vertical-align:top;white-space:nowrap\">" + h(k) + "</td><td>"
                + h(s) + "</td></tr>";
    }

    private String kirim(String posisi, Map<String, String> penerima, String judul, String isi) {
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
            m.setSubject((alih ? "[UJI] " : "") + "[B-LIMS] " + judul + " (" + posisi + ")");
            StringBuilder t = new StringBuilder("<div style=\"font-family:Arial,sans-serif;font-size:14px;color:#1b2b28\">");
            if (alih) {
                t.append("<p style=\"background:#fff3cd;padding:8px 10px;border-radius:6px\"><b>MODE UJI</b>: surel ini ")
                 .append("seharusnya dikirim ke ").append(h(penerima.get("nama"))).append(" &lt;").append(h(asli))
                 .append("&gt;.</p>");
            }
            t.append(isi).append("<p style=\"color:#6b7a76;font-size:12px\">Surel otomatis B-LIMS - Laboratory Inventory.</p></div>");
            m.setText(t.toString(), true);
            sender.send(mm);
            return alih ? "TERKIRIM (uji -> " + tujuan + ")" : "TERKIRIM";
        } catch (Exception e) {
            log.warn("Surel inventory ke {} gagal: {}", tujuan, e.toString());
            String p = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            return "GAGAL: " + (p.length() > 150 ? p.substring(0, 150) : p);
        }
    }
}
