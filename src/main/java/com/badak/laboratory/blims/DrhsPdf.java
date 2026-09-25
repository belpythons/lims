package com.badak.laboratory.blims;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfTemplate;
import com.lowagie.text.pdf.PdfWriter;

/**
 * Lembar <b>Daftar Singkat Riwayat Hidup</b> (formulir HRA03) dalam bentuk PDF.
 *
 * <p>revisi42-25sep. Sebelum ini "Export PDF" hanya membuka halaman HTML dengan
 * {@code window.print()}, sehingga hasilnya bergantung pada pengaturan cetak
 * masing-masing peramban - margin, kop/kaki bawaan, bahkan skala tulisan bisa
 * berbeda antar orang. Berkas PDF dibuat di sisi server supaya lembarnya
 * <b>seragam antar personel</b>, sesuai permintaan.
 *
 * <p><b>Susunannya mengikuti HRA03 apa adanya:</b> logo di kiri atas dengan kode
 * formulir di kanan, bilah hitam berjudul, nama besar, blok identitas
 * "label : nilai", lalu tabel-tabel bernomor. Bagian <i>DATA PASANGAN</i> dan
 * <i>DATA ANAK</i> pada formulir asli TIDAK dibuat: B-LIMS memang tidak
 * menyimpan data keluarga, dan mencetak tabel kosong hanya akan terlihat seperti
 * data yang hilang. Begitu pula AGAMA dan STATUS SIPIL.
 *
 * <p><b>Tidak ada kolom yang terpotong.</b> Seluruh sel memakai {@link Phrase},
 * yang membungkus teks ke baris berikutnya alih-alih memangkasnya - judul kursus
 * sepanjang apa pun tetap terbaca utuh. Lebar kolom dinyatakan sebagai proporsi,
 * bukan titik tetap, sehingga tabel selalu pas selebar area cetak.
 */
final class DrhsPdf {

    private DrhsPdf() { }

    private static final Font F_JUDUL = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13,
            java.awt.Color.WHITE);
    private static final Font F_NAMA = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
    private static final Font F_SEKSI = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f);
    private static final Font F_KODE = FontFactory.getFont(FontFactory.HELVETICA, 8,
            java.awt.Color.DARK_GRAY);
    private static final Font F_LABEL = FontFactory.getFont(FontFactory.HELVETICA, 9.5f);
    private static final Font F_ISI = FontFactory.getFont(FontFactory.HELVETICA, 8.5f);
    private static final Font F_TH = FontFactory.getFont(FontFactory.HELVETICA, 8.5f);
    private static final Font F_KAKI = FontFactory.getFont(FontFactory.HELVETICA, 8,
            java.awt.Color.DARK_GRAY);
    private static final Font F_KOSONG = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8.5f,
            java.awt.Color.GRAY);

    private static final java.awt.Color ABU_KEPALA = new java.awt.Color(0xD9, 0xD9, 0xD9);
    private static final java.awt.Color GARIS = new java.awt.Color(0x33, 0x33, 0x33);

    /**
     * Satu bagian bertabel pada lembar: judul, kepala kolom, lebar, dan isinya.
     *
     * <p>Dibuat sebagai data, bukan rangkaian pemanggilan, supaya menambah
     * bagian berikutnya cukup satu baris dan seluruh bagian pasti digambar
     * dengan gaya yang sama persis.
     */
    private static final class Seksi {
        final String judul;
        final String[] kepala;
        final float[] lebar;
        final List<String[]> baris = new ArrayList<String[]>();

        Seksi(String judul, String[] kepala, float[] lebar) {
            this.judul = judul;
            this.kepala = kepala;
            this.lebar = lebar;
        }
    }

    /**
     * Menyusun berkas PDF DRHS seorang personel.
     *
     * @param person baris {@code MPS_PERSON}, dipakai sebagai cadangan bila
     *               kolom DRHS-nya masih kosong
     * @param d      baris {@code QMS_DRHS}; boleh null, lembarnya tetap terbit
     *               dengan bagian yang kosong ditandai
     * @param butir  seluruh {@code QMS_DRHSITEM} milik DRHS itu
     */
    static byte[] buat(BlimsMasterItem person, BlimsMasterItem d, List<BlimsMasterItem> butir)
            throws DocumentException, IOException {
        Document doc = new Document(PageSize.A4, 40, 40, 36, 44);
        ByteArrayOutputStream keluar = new ByteArrayOutputStream();
        PdfWriter writer = PdfWriter.getInstance(doc, keluar);
        writer.setPageEvent(new Kaki());
        doc.open();

        kepalaHalaman(doc);
        judulBilah(doc);

        doc.add(spasi(6));
        String namaOrang = nz(d == null ? null : d.getName()).isEmpty()
                ? nz(person == null ? null : person.getName())
                : nz(d.getName());
        Paragraph nama = new Paragraph(namaOrang, F_NAMA);
        nama.setSpacingAfter(10);
        doc.add(nama);

        doc.add(identitas(person, d));

        String ringkasan = nz(d == null ? null : d.getDescription());
        if (!ringkasan.isEmpty()) {
            doc.add(judulSeksi("RINGKASAN"));
            Paragraph p = new Paragraph(ringkasan, F_ISI);
            p.setSpacingAfter(12);
            doc.add(p);
        }

        for (Seksi s : seksi(butir)) {
            doc.add(judulSeksi(s.judul));
            doc.add(tabel(s));
        }

        doc.close();
        return keluar.toByteArray();
    }

    /* ---------------------------------------------------------- bagian atas */

    /** Logo di kiri, kode formulir di kanan - sebaris, seperti HRA03. */
    private static void kepalaHalaman(Document doc) throws DocumentException {
        PdfPTable t = new PdfPTable(2);
        t.setWidthPercentage(100);
        t.setWidths(new float[]{70f, 30f});

        PdfPCell kiri = new PdfPCell();
        kiri.setBorder(Rectangle.NO_BORDER);
        Image logo = logo();
        if (logo != null) {
            logo.scaleToFit(96, 44);
            kiri.addElement(logo);
        } else {
            /* Logo hilang tidak boleh menggagalkan seluruh lembar - namanya
               dicetak sebagai teks supaya lembarnya tetap terbit. */
            kiri.addElement(new Paragraph("Badak LNG", F_SEKSI));
        }

        PdfPCell kanan = new PdfPCell(new Phrase("HRA03", F_KODE));
        kanan.setBorder(Rectangle.NO_BORDER);
        kanan.setHorizontalAlignment(Element.ALIGN_RIGHT);
        kanan.setVerticalAlignment(Element.ALIGN_BOTTOM);

        t.addCell(kiri);
        t.addCell(kanan);
        t.setSpacingAfter(8);
        doc.add(t);
    }

    private static Image logo() {
        InputStream in = null;
        try {
            in = DrhsPdf.class.getClassLoader()
                    .getResourceAsStream("static/img/logo-badak-lng.png");
            if (in == null) {
                return null;
            }
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                b.write(buf, 0, n);
            }
            return Image.getInstance(b.toByteArray());
        } catch (Exception e) {
            return null;
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (IOException ignored) {
                    /* berkas hanya dibaca; kegagalan menutup tidak mengubah apa pun */
                }
            }
        }
    }

    /** Bilah hitam dengan judul putih di tengah. */
    private static void judulBilah(Document doc) throws DocumentException {
        PdfPTable t = new PdfPTable(1);
        t.setWidthPercentage(100);
        PdfPCell c = new PdfPCell(new Phrase("DAFTAR SINGKAT RIWAYAT HIDUP", F_JUDUL));
        c.setBackgroundColor(java.awt.Color.BLACK);
        c.setBorder(Rectangle.NO_BORDER);
        c.setHorizontalAlignment(Element.ALIGN_CENTER);
        c.setPadding(7);
        t.addCell(c);
        doc.add(t);
    }

    /** Blok "LABEL : NILAI" tanpa garis, seperti pada formulir. */
    private static PdfPTable identitas(BlimsMasterItem person, BlimsMasterItem d)
            throws DocumentException {
        Map<String, String> isi = new LinkedHashMap<String, String>();
        isi.put("NOMOR PEKERJA", pilih(d == null ? null : d.getCode(),
                person == null ? null : person.getCode()));
        isi.put("TEMPAT / TANGGAL LAHIR", nz(d == null ? null : d.getC1()));
        isi.put("JENIS KELAMIN", nz(d == null ? null : d.getC2()));
        isi.put("TGL MULAI KERJA", nz(d == null ? null : d.getC7()));
        isi.put("JABATAN", pilih(d == null ? null : d.getC5(),
                person == null ? null : person.getC1()));
        isi.put("UNIT / AREA", pilih(d == null ? null : d.getC6(),
                person == null ? null : person.getC5()));
        isi.put("ALAMAT", nz(d == null ? null : d.getC3()));
        isi.put("KONTAK", nz(d == null ? null : d.getC4()));

        PdfPTable t = new PdfPTable(3);
        t.setWidthPercentage(100);
        /* 28%, bukan 24%: pada 24% label terpanjang "TEMPAT / TANGGAL LAHIR"
           pecah dua baris sehingga blok identitas terlihat tidak rata. */
        t.setWidths(new float[]{28f, 3f, 69f});
        for (Map.Entry<String, String> e : isi.entrySet()) {
            t.addCell(polos(new Phrase(e.getKey(), F_LABEL)));
            t.addCell(polos(new Phrase(":", F_LABEL)));
            String v = e.getValue();
            t.addCell(polos(new Phrase(v.isEmpty() ? "-" : v, F_LABEL)));
        }
        t.setSpacingAfter(14);
        return t;
    }

    private static PdfPCell polos(Phrase p) {
        PdfPCell c = new PdfPCell(p);
        c.setBorder(Rectangle.NO_BORDER);
        c.setPaddingBottom(4);
        return c;
    }

    /* --------------------------------------------------------------- bagian */

    /**
     * Empat bagian riwayat, dipetakan dari {@code BAGIAN} milik controller.
     *
     * <p>Urutan dan nama kolomnya mengikuti HRA03; "Keahlian" tidak ada pada
     * formulir asli tetapi ada pada data B-LIMS, jadi ditaruh paling akhir
     * alih-alih dibuang.
     */
    private static List<Seksi> seksi(List<BlimsMasterItem> butir) {
        Seksi pendidikan = new Seksi("PENDIDIKAN UMUM",
                new String[]{"NO", "PERIODE", "JENJANG PENDIDIKAN", "KETERANGAN"},
                new float[]{6f, 18f, 38f, 38f});
        Seksi jabatan = new Seksi("RIWAYAT JABATAN DI PT BADAK NGL",
                new String[]{"NO", "JABATAN", "DEPARTEMEN", "PERIODE", "KETERANGAN"},
                new float[]{6f, 32f, 24f, 18f, 20f});
        Seksi training = new Seksi("PENDIDIKAN KHUSUS (TRAINING)",
                new String[]{"NO", "JUDUL KURSUS", "MULAI", "SAMPAI", "LOKASI"},
                new float[]{6f, 46f, 13f, 13f, 22f});
        Seksi keahlian = new Seksi("KEAHLIAN",
                new String[]{"NO", "KEAHLIAN", "PERIODE", "INSTITUSI", "KETERANGAN"},
                new float[]{6f, 32f, 18f, 24f, 20f});

        int nP = 0;
        int nJ = 0;
        int nT = 0;
        int nK = 0;
        List<BlimsMasterItem> isi = butir == null ? new ArrayList<BlimsMasterItem>() : butir;
        for (BlimsMasterItem it : isi) {
            String bagian = nz(it.getC1());
            String uraian = nz(it.getName());
            String mulai = nz(it.getC2());
            String selesai = nz(it.getC3());
            String institusi = nz(it.getC4());
            String ket = nz(it.getC5());
            String periode = periode(mulai, selesai);

            if ("Pekerjaan".equalsIgnoreCase(bagian)) {
                jabatan.baris.add(new String[]{String.valueOf(++nJ), uraian, institusi,
                        periode, ket});
            } else if ("Pelatihan".equalsIgnoreCase(bagian)) {
                training.baris.add(new String[]{String.valueOf(++nT), uraian, mulai,
                        selesai, institusi});
            } else if ("Keahlian".equalsIgnoreCase(bagian)) {
                keahlian.baris.add(new String[]{String.valueOf(++nK), uraian, periode,
                        institusi, ket});
            } else {
                /* Sama dengan controller: bagian yang tidak dikenali jatuh ke
                   Pendidikan, bukan hilang dari lembar. */
                pendidikan.baris.add(new String[]{String.valueOf(++nP), periode, uraian,
                        gabung(institusi, ket)});
            }
        }
        List<Seksi> hasil = new ArrayList<Seksi>();
        hasil.add(pendidikan);
        hasil.add(jabatan);
        hasil.add(training);
        hasil.add(keahlian);
        return hasil;
    }

    private static PdfPTable tabel(Seksi s) throws DocumentException {
        PdfPTable t = new PdfPTable(s.kepala.length);
        t.setWidthPercentage(100);
        t.setWidths(s.lebar);
        /* Kepala kolom diulang di tiap halaman - tabel training bisa memanjang
           sampai beberapa halaman, dan tanpa ini halaman kedua jadi angka tanpa
           nama kolom. */
        t.setHeaderRows(1);

        for (String h : s.kepala) {
            PdfPCell c = new PdfPCell(new Phrase(h, F_TH));
            c.setBackgroundColor(ABU_KEPALA);
            c.setBorderColor(GARIS);
            c.setHorizontalAlignment(Element.ALIGN_CENTER);
            c.setVerticalAlignment(Element.ALIGN_MIDDLE);
            c.setPadding(5);
            t.addCell(c);
        }

        if (s.baris.isEmpty()) {
            PdfPCell c = new PdfPCell(new Phrase("Belum ada data.", F_KOSONG));
            c.setColspan(s.kepala.length);
            c.setBorderColor(GARIS);
            c.setHorizontalAlignment(Element.ALIGN_CENTER);
            c.setPadding(7);
            t.addCell(c);
        } else {
            for (String[] b : s.baris) {
                for (int i = 0; i < b.length; i++) {
                    PdfPCell c = new PdfPCell(new Phrase(b[i].isEmpty() ? "-" : b[i], F_ISI));
                    c.setBorderColor(GARIS);
                    c.setPadding(5);
                    c.setVerticalAlignment(Element.ALIGN_MIDDLE);
                    if (i == 0) {
                        c.setHorizontalAlignment(Element.ALIGN_CENTER);
                    }
                    t.addCell(c);
                }
            }
        }
        t.setSpacingAfter(14);
        return t;
    }

    private static Paragraph judulSeksi(String teks) {
        Paragraph p = new Paragraph(teks, F_SEKSI);
        p.setSpacingBefore(2);
        p.setSpacingAfter(5);
        return p;
    }

    /* ---------------------------------------------------------------- kaki */

    /**
     * Tanggal cetak di kiri, "Halaman x dari y" di kanan, dipisah satu garis.
     *
     * <p>Jumlah halaman baru diketahui setelah dokumen selesai, jadi angkanya
     * dipesan sebagai {@link PdfTemplate} kosong di tiap halaman lalu diisi
     * sekali di akhir - cara baku OpenPDF untuk "x dari y".
     */
    private static final class Kaki extends PdfPageEventHelper {
        private PdfTemplate total;
        private final String tanggal = LocalDate.now()
                .format(DateTimeFormatter.ofPattern("d MMMM yyyy", new Locale("id", "ID")));

        @Override
        public void onOpenDocument(PdfWriter writer, Document doc) {
            this.total = writer.getDirectContent().createTemplate(40, 12);
        }

        @Override
        public void onEndPage(PdfWriter writer, Document doc) {
            PdfContentByte cb = writer.getDirectContent();
            float y = doc.bottom() - 14;
            cb.setColorStroke(new java.awt.Color(0x88, 0x88, 0x88));
            cb.setLineWidth(0.6f);
            cb.moveTo(doc.left(), y + 11);
            cb.lineTo(doc.right(), y + 11);
            cb.stroke();

            ColumnText.showTextAligned(cb, Element.ALIGN_LEFT,
                    new Phrase(this.tanggal, F_KAKI), doc.left(), y, 0);
            String awalan = "Halaman " + writer.getPageNumber() + " dari ";
            float lebar = F_KAKI.getBaseFont().getWidthPoint(awalan, F_KAKI.getSize());
            ColumnText.showTextAligned(cb, Element.ALIGN_LEFT,
                    new Phrase(awalan, F_KAKI), doc.right() - lebar - 14, y, 0);
            cb.addTemplate(this.total, doc.right() - 14, y);
        }

        @Override
        public void onCloseDocument(PdfWriter writer, Document doc) {
            this.total.beginText();
            this.total.setFontAndSize(F_KAKI.getBaseFont(), F_KAKI.getSize());
            this.total.setColorFill(java.awt.Color.DARK_GRAY);
            /* getPageNumber() di onCloseDocument sudah MAJU satu: OpenPDF
               menaikkannya sesudah halaman terakhir ditutup. Tanpa -1,
               lembar satu halaman tertulis "Halaman 1 dari 2". */
            this.total.showText(String.valueOf(writer.getPageNumber() - 1));
            this.total.endText();
        }
    }

    /* -------------------------------------------------------------- bantuan */

    private static Paragraph spasi(float tinggi) {
        Paragraph p = new Paragraph(" ");
        p.setLeading(tinggi);
        return p;
    }

    private static String periode(String mulai, String selesai) {
        if (mulai.isEmpty() && selesai.isEmpty()) {
            return "";
        }
        if (selesai.isEmpty()) {
            return mulai;
        }
        if (mulai.isEmpty()) {
            return selesai;
        }
        return mulai + " s.d. " + selesai;
    }

    private static String gabung(String a, String b) {
        if (a.isEmpty()) {
            return b;
        }
        if (b.isEmpty()) {
            return a;
        }
        return a + " · " + b;
    }

    private static String pilih(String utama, String cadangan) {
        return nz(utama).isEmpty() ? nz(cadangan) : nz(utama);
    }

    private static String nz(String s) {
        return s == null ? "" : s.trim();
    }
}
