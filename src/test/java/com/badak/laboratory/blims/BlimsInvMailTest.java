package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.mail.Message;
import javax.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Surel Laboratory Inventory: isi surel WARNING dan Return, serta pengalihan ke
 * alamat uji. Tidak ada surel yang benar-benar dikirim - pengirimnya diganti
 * penangkap yang hanya menyimpan pesannya.
 */
class BlimsInvMailTest {

    private final List<MimeMessage> terkirim = new ArrayList<>();
    private BlimsInvMail mail;

    @BeforeEach
    void siapkan() {
        JavaMailSenderImpl penangkap = new JavaMailSenderImpl() {
            @Override
            public void send(MimeMessage... pesan) {
                terkirim.addAll(Arrays.asList(pesan));
            }
        };
        ObjectProvider<JavaMailSender> provider = new ObjectProvider<JavaMailSender>() {
            @Override public JavaMailSender getObject(Object... args) { return penangkap; }
            @Override public JavaMailSender getObject() { return penangkap; }
            @Override public JavaMailSender getIfAvailable() { return penangkap; }
            @Override public JavaMailSender getIfUnique() { return penangkap; }
        };
        this.mail = new BlimsInvMail(provider);
        ReflectionTestUtils.setField(this.mail, "aktif", true);
        ReflectionTestUtils.setField(this.mail, "pengirim", "no-reply@badaklng.com");
        ReflectionTestUtils.setField(this.mail, "baseUrl", "http://10.10.1.187:8103/blims");
        ReflectionTestUtils.setField(this.mail, "alihkanKe", "");
    }

    private static Map<String, String> orang() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("nama", "Budi Santoso");
        m.put("email", "budi@badaklng.com");
        return m;
    }

    private static List<Map<String, Object>> warning() {
        Map<String, Object> w = new LinkedHashMap<>();
        w.put("kode", "A1");
        w.put("nama", "Asam Sulfat");
        w.put("kondisi", "Di bawah minimum - Kedaluwarsa 60 hari lagi");
        w.put("stok", "1");
        w.put("min", "5");
        w.put("satuan", "Botol");
        w.put("kedaluwarsa", "2026-12-01");
        w.put("lokasi", "Rak A1");
        return Collections.singletonList(w);
    }

    private static String isi(MimeMessage m) throws Exception {
        Object c = m.getContent();
        if (c instanceof String) return (String) c;
        javax.mail.Multipart mp = (javax.mail.Multipart) c;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < mp.getCount(); i++) {
            Object p = mp.getBodyPart(i).getContent();
            if (p instanceof String) b.append(p);
            else if (p instanceof javax.mail.Multipart) {
                javax.mail.Multipart in = (javax.mail.Multipart) p;
                for (int j = 0; j < in.getCount(); j++) b.append(in.getBodyPart(j).getContent());
            }
        }
        return b.toString();
    }

    @Test
    void warningDikirimKeAlamatPenerimaDenganIsiBahan() throws Exception {
        String st = this.mail.kirimWarning("Chemist", orang(), warning());
        assertEquals("TERKIRIM", st);
        assertEquals(1, terkirim.size());
        MimeMessage m = terkirim.get(0);
        assertEquals("budi@badaklng.com", m.getRecipients(Message.RecipientType.TO)[0].toString());
        assertTrue(m.getSubject().contains("Peringatan Stok"), m.getSubject());
        String badan = isi(m);
        assertTrue(badan.contains("A1") && badan.contains("Asam Sulfat"), "bahan tampil");
        assertTrue(badan.contains("Di bawah minimum"), "kondisi tampil");
        assertTrue(badan.contains("/inv/low-stock"), "tautan ke halaman tindak lanjut");
    }

    @Test
    void modeUjiMengalihkanKeAlamatUjiDanMenyebutPenerimaAsli() throws Exception {
        ReflectionTestUtils.setField(this.mail, "alihkanKe", "uji@example.com");
        String st = this.mail.kirimWarning("Day Supervisor", orang(), warning());
        assertTrue(st.startsWith("TERKIRIM (uji"), st);
        MimeMessage m = terkirim.get(0);
        assertEquals("uji@example.com", m.getRecipients(Message.RecipientType.TO)[0].toString());
        assertTrue(m.getSubject().startsWith("[UJI]"), m.getSubject());
        assertTrue(isi(m).contains("budi@badaklng.com"), "penerima sebenarnya tertulis di badan surel");
    }

    @Test
    void returnMemuatPekerjaAlasanDanDaftarBarang() throws Exception {
        Map<String, Object> ret = new LinkedHashMap<>();
        ret.put("nomor", "RT-20261001-101500");
        ret.put("pekerja", "Abi");
        ret.put("nik", "132934");
        ret.put("alasan", "Item is broken/damaged");
        ret.put("waktu", "2026-10-01 10:15");
        ret.put("jumlah", "2 barang");
        ret.put("daftar", Arrays.asList("A1 - Asam Sulfat", "B2 - Aseton"));
        assertEquals("TERKIRIM", this.mail.kirimReturn("Analyst Daily", orang(), ret));
        String badan = isi(terkirim.get(0));
        assertTrue(badan.contains("Abi") && badan.contains("132934"), "pekerja");
        assertTrue(badan.contains("Item is broken/damaged"), "alasan");
        assertTrue(badan.contains("A1 - Asam Sulfat") && badan.contains("B2 - Aseton"), "daftar barang");
    }

    @Test
    void penerimaTanpaAlamatTidakDikirimDanDilaporkan() {
        Map<String, String> tanpa = new LinkedHashMap<>();
        tanpa.put("nama", "Tanpa Surel");
        tanpa.put("email", "");
        String st = this.mail.kirimWarning("Chemist", tanpa, warning());
        assertTrue(st.startsWith("GAGAL"), st);
        assertTrue(terkirim.isEmpty());
    }

    @Test
    void surelDinonaktifkanTidakMengirimApaPun() {
        ReflectionTestUtils.setField(this.mail, "aktif", false);
        assertTrue(this.mail.kirimWarning("Chemist", orang(), warning()).startsWith("MATI"));
        assertTrue(terkirim.isEmpty());
    }
}
