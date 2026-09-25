package com.badak.laboratory.blims;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Berita Acara Kerusakan Alat dalam bentuk PDF - revisi #54.
 *
 * <p><b>Catatan penting soal format.</b> Contoh berita acara yang dirujuk
 * permintaan ada di Google Drive dan <b>tidak bisa dibaca</b> dari sini --
 * penampil Drive hanya mengembalikan kerangka halamannya, bukan isi dokumennya.
 * Susunan di bawah karena itu mengikuti struktur Berita Acara baku: judul,
 * nomor, kalimat pembuka bertanggal, data peralatan, rincian peristiwa,
 * tindakan, kalimat penutup, lalu dua kolom tanda tangan. Kalau contohnya
 * berbeda, yang perlu diubah hanya kelas ini.
 *
 * <p>Teks panjang (rincian peristiwa dan tindakan) memakai {@link Paragraph}
 * yang membungkus sendiri, sehingga tidak pernah terpotong berapa pun
 * panjangnya -- salah satu ketentuan revisi ini.
 *
 * <p>Memakai OpenPDF, pustaka yang sama dengan {@link DrhsPdf}; iText 5+
 * berlisensi AGPL dan tidak cocok untuk aplikasi internal tertutup.
 */
final class BeritaAcaraPdf {

    private BeritaAcaraPdf() { }

    private static final Locale ID = new Locale("id", "ID");
    private static final Font JUDUL = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13);
    private static final Font LABEL = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
    private static final Font ISI = FontFactory.getFont(FontFactory.HELVETICA, 10);
    private static final Font KECIL = FontFactory.getFont(FontFactory.HELVETICA, 9);

    /**
     * @param a alat yang rusak (boleh null kalau datanya sudah terhapus)
     * @param d rekaman kerusakan MNT_DAMAGE
     */
    static byte[] buat(BlimsMasterItem a, BlimsMasterItem d) throws Exception {
        Document doc = new Document(PageSize.A4, 56, 56, 48, 48);
        ByteArrayOutputStream keluar = new ByteArrayOutputStream();
        PdfWriter.getInstance(doc, keluar);
        doc.open();

        Paragraph judul = new Paragraph("BERITA ACARA KERUSAKAN ALAT", JUDUL);
        judul.setAlignment(Element.ALIGN_CENTER);
        doc.add(judul);

        Paragraph nomor = new Paragraph("Nomor: "
                + (nz(d.getCode()).isEmpty() ? "-" : nz(d.getCode())), ISI);
        nomor.setAlignment(Element.ALIGN_CENTER);
        nomor.setSpacingAfter(16f);
        doc.add(nomor);

        doc.add(paragraf("Pada hari ini, " + tanggalPanjang(d.getC1())
                + ", telah dilakukan pencatatan atas kerusakan peralatan "
                + "laboratorium dengan rincian sebagai berikut.", ISI, 12f));

        doc.add(bagian("A.  DATA PERALATAN"));
        PdfPTable alat = new PdfPTable(new float[]{34f, 3f, 63f});
        alat.setWidthPercentage(100);
        barisData(alat, "Nama Alat", a == null ? "(alat tidak ditemukan)" : nz(a.getName()));
        barisData(alat, "Equipment ID", a == null ? "-" : nz(a.getCode()));
        barisData(alat, "Merk / Tipe", a == null ? "-" : nz(a.getC1()));
        barisData(alat, "Model", a == null ? "-" : nz(a.getC7()));
        barisData(alat, "Nomor Seri", a == null ? "-" : nz(a.getC2()));
        barisData(alat, "Lokasi", a == null ? "-" : nz(a.getC3()));
        alat.setSpacingAfter(12f);
        doc.add(alat);

        doc.add(bagian("B.  RINCIAN PERISTIWA"));
        PdfPTable lapor = new PdfPTable(new float[]{34f, 3f, 63f});
        lapor.setWidthPercentage(100);
        barisData(lapor, "Tanggal Kejadian / Lapor", tanggalPendek(d.getC1()));
        barisData(lapor, "Dilaporkan Oleh", nz(d.getC4()));
        lapor.setSpacingAfter(6f);
        doc.add(lapor);
        /* Paragraph membungkus sendiri -- uraian sepanjang apa pun tidak terpotong.
           Kolom name dibatasi 250 karakter, jadi kronologi selengkapnya ada di
           description; keduanya dicetak berurutan sebagai satu rincian utuh. */
        doc.add(paragraf(nz(d.getName()).isEmpty() ? "-" : nz(d.getName()), ISI,
                nz(d.getDescription()).isEmpty() ? 12f : 6f));
        if (!nz(d.getDescription()).isEmpty())
            doc.add(paragraf(nz(d.getDescription()), ISI, 12f));

        doc.add(bagian("C.  TINDAKAN YANG DILAKUKAN"));
        doc.add(paragraf(nz(d.getC5()).isEmpty()
                ? "Belum ada tindakan yang dicatat." : nz(d.getC5()), ISI, 6f));
        PdfPTable tindak = new PdfPTable(new float[]{34f, 3f, 63f});
        tindak.setWidthPercentage(100);
        barisData(tindak, "Teknisi / Vendor", nz(d.getC6()));
        barisData(tindak, "Tanggal Selesai", tanggalPendek(d.getC2()));
        barisData(tindak, "Status", nz(d.getC3()).isEmpty() ? "-" : nz(d.getC3()));
        tindak.setSpacingAfter(12f);
        doc.add(tindak);

        doc.add(paragraf("Demikian berita acara ini dibuat dengan sebenarnya untuk dapat "
                + "dipergunakan sebagaimana mestinya.", ISI, 26f));

        PdfPTable ttd = new PdfPTable(2);
        ttd.setWidthPercentage(100);
        ttd.addCell(selTtd("Pelapor", nz(d.getC4())));
        ttd.addCell(selTtd("Teknisi / Vendor", nz(d.getC6())));
        doc.add(ttd);

        doc.close();
        return keluar.toByteArray();
    }

    private static Paragraph bagian(String teks) {
        Paragraph p = new Paragraph(teks, LABEL);
        p.setSpacingBefore(4f);
        p.setSpacingAfter(5f);
        return p;
    }

    private static Paragraph paragraf(String teks, Font font, float sesudah) {
        Paragraph p = new Paragraph(teks, font);
        p.setAlignment(Element.ALIGN_JUSTIFIED);
        p.setSpacingAfter(sesudah);
        return p;
    }

    private static void barisData(PdfPTable t, String label, String nilai) {
        t.addCell(sel(label, ISI));
        t.addCell(sel(":", ISI));
        t.addCell(sel(nz(nilai).isEmpty() ? "-" : nilai, ISI));
    }

    private static PdfPCell sel(String teks, Font font) {
        PdfPCell c = new PdfPCell(new Phrase(teks, font));
        c.setBorder(Rectangle.NO_BORDER);
        c.setPadding(2.5f);
        return c;
    }

    private static PdfPCell selTtd(String peran, String nama) {
        PdfPCell c = new PdfPCell();
        c.setBorder(Rectangle.NO_BORDER);
        c.setPaddingTop(4f);
        c.addElement(new Paragraph(peran, ISI));
        Paragraph ruang = new Paragraph(" ", ISI);
        ruang.setSpacingAfter(46f);
        c.addElement(ruang);
        Paragraph garis = new Paragraph("(............................................)", ISI);
        c.addElement(garis);
        c.addElement(new Paragraph(nz(nama).isEmpty() ? " " : nz(nama), KECIL));
        return c;
    }

    /** "2026-08-11" -> "Selasa, 11 Agustus 2026"; kalau tidak terbaca, apa adanya. */
    private static String tanggalPanjang(String iso) {
        try {
            LocalDate t = LocalDate.parse(nz(iso));
            return t.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", ID));
        } catch (Exception e) {
            return nz(iso).isEmpty() ? "-" : nz(iso);
        }
    }

    private static String tanggalPendek(String iso) {
        try {
            LocalDate t = LocalDate.parse(nz(iso));
            return t.format(DateTimeFormatter.ofPattern("d MMMM yyyy", ID));
        } catch (Exception e) {
            return nz(iso).isEmpty() ? "-" : nz(iso);
        }
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
}
