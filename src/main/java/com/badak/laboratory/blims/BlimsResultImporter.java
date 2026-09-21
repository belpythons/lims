package com.badak.laboratory.blims;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Membaca hasil uji dari berkas keluaran alat (CSV/TXT/Excel).
 *
 * <p>Susunan kolom tiap software instrumen berbeda-beda, jadi di sini TIDAK ada
 * format yang dipaksakan: baris kepala dicari lebih dulu, lalu kolom
 * parameter/nilai/satuan dikenali dari namanya memakai daftar sinonim yang lazim
 * dipakai CDS dan sejenisnya. Kalau tidak dikenali, berkasnya dilaporkan apa
 * adanya beserta nama kolom yang terbaca supaya bisa dicocokkan manual -- bukan
 * gagal diam-diam.
 *
 * <p>Kelas ini HANYA MEMBACA. Tidak ada satu nilai pun yang masuk ke basis data
 * dari sini; hasil bacanya ditampilkan dulu sebagai pratinjau dan analis yang
 * memutuskan baris mana yang dipakai. Hasil lab tidak boleh berubah tanpa ada
 * orang yang menyetujuinya.
 */
@Service
public class BlimsResultImporter {

    private static final Logger log = LoggerFactory.getLogger(BlimsResultImporter.class);

    /** Nama kolom yang lazim dipakai untuk kode/nama parameter. */
    private static final List<String> KOL_PARAM = Arrays.asList(
            "test", "testcode", "test code", "testname", "test name", "parameter", "param",
            "analyte", "analyt", "component", "compound", "peakname", "peak name", "nama",
            "kode", "code", "uji");

    /** Nama kolom yang lazim dipakai untuk nilai hasil. */
    private static final List<String> KOL_NILAI = Arrays.asList(
            "result", "results", "value", "amount", "conc", "concentration", "hasil",
            "nilai", "measurement", "reading", "content");

    /** Nama kolom yang lazim dipakai untuk satuan. */
    private static final List<String> KOL_SATUAN = Arrays.asList(
            "unit", "units", "uom", "satuan", "dimension");

    /**
     * Satu baris hasil baca. Sengaja Map supaya gampang dipakai Thymeleaf.
     *
     * <p>{@code baris} adalah nomor baris DI DALAM BERKAS (1-basis, sesuai yang
     * kelihatan kalau berkasnya dibuka di Notepad/Excel). Wajib ada karena satu
     * berkas boleh memuat nama parameter yang sama lebih dari sekali -- pH dari
     * atas, tengah, dan bawah tangki, atau pengukuran ulang karena yang pertama
     * ngawur. Tanpa nomor baris, dua baris "pH" di layar tidak bisa dibedakan
     * satu sama lain dan analis tidak punya cara memilih yang benar.
     */
    public static Map<String, String> baris(String berkas, int baris, String kode,
                                            String nilai, String satuan) {
        Map<String, String> m = new LinkedHashMap<String, String>();
        m.put("berkas", berkas);
        m.put("baris", String.valueOf(baris));
        m.put("kode", kode);
        m.put("nilai", nilai);
        m.put("satuan", satuan);
        return m;
    }

    /**
     * Membaca semua berkas yang diunggah. Berkas yang gagal dibaca dilewati
     * dengan catatan dan tidak menggagalkan yang lain -- analis biasanya
     * mengunggah beberapa berkas sekaligus, dan satu berkas rusak tidak boleh
     * membuang hasil baca berkas lainnya.
     */
    public List<Map<String, String>> baca(MultipartFile[] berkas, List<String> catatan) {
        List<Map<String, String>> hasil = new ArrayList<Map<String, String>>();
        if (berkas == null) {
            return hasil;
        }
        for (MultipartFile f : berkas) {
            if (f == null || f.isEmpty()) {
                continue;
            }
            String nama = f.getOriginalFilename() == null ? "(tanpa nama)" : f.getOriginalFilename();
            try {
                String kecil = nama.toLowerCase();
                List<Map<String, String>> isi = kecil.endsWith(".xlsx") || kecil.endsWith(".xls")
                        ? bacaExcel(f, nama, catatan)
                        : bacaTeks(f, nama, catatan);
                hasil.addAll(isi);
                if (isi.isEmpty()) {
                    catatan.add(nama + ": tidak ada baris hasil yang bisa dibaca.");
                }
            }
            catch (Exception e) {
                log.warn("Impor hasil: berkas {} gagal dibaca: {}", nama, e.toString());
                catatan.add(nama + ": gagal dibaca (" + e.getClass().getSimpleName() + ").");
            }
        }
        return hasil;
    }

    /* ------------------------------------------------------------------ CSV/TXT */

    private List<Map<String, String>> bacaTeks(MultipartFile f, String nama, List<String> catatan)
            throws Exception {
        /* Baris kosong IKUT DISIMPAN, tidak dibuang. Kalau dibuang, nomor baris
           yang nanti ditampilkan ke analis bergeser dari nomor baris asli di
           berkas -- padahal nomor itulah satu-satunya cara membedakan dua baris
           "pH" yang namanya sama persis. Baris kosong sendiri tidak mengganggu:
           kolomnya kurang dari dua, jadi dilewati waktu menebak pemisah dan
           dilewati lagi waktu mengambil hasil. */
        List<String> baris = new ArrayList<String>();
        BufferedReader r = new BufferedReader(
                new InputStreamReader(f.getInputStream(), StandardCharsets.UTF_8));
        try {
            String b;
            while ((b = r.readLine()) != null) {
                baris.add(b);
            }
        }
        finally {
            r.close();
        }
        if (baris.isEmpty()) {
            return new ArrayList<Map<String, String>>();
        }
        /* Pemisahnya DICOBA satu per satu, bukan ditebak sekali lalu dipakai
           mentah-mentah: yang menentukan benar-salah adalah apakah baris kepala
           akhirnya ketemu, dan itu baru ketahuan setelah dipecah. Urutan coba
           mengikuti skor supaya yang paling mungkin didahulukan. */
        char[] calon = urutkanPemisah(baris);
        List<String> buang = new ArrayList<String>();
        for (int c = 0; c < calon.length; c++) {
            List<String[]> tabel = new ArrayList<String[]>();
            for (String b : baris) {
                tabel.add(pecah(b, calon[c]));
            }
            buang.clear();
            List<Map<String, String>> hasil = dariTabel(tabel, null, nama, buang);
            if (!hasil.isEmpty()) {
                return hasil;
            }
        }
        /* Tidak ada pemisah yang menghasilkan apa pun -- laporkan diagnosis dari
           percobaan terakhir supaya kelihatan kolom apa yang sebenarnya terbaca. */
        catatan.addAll(buang);
        return new ArrayList<Map<String, String>>();
    }

    /**
     * Mengurutkan calon pemisah dari yang paling menjanjikan.
     *
     * <p>Dinilai dari jumlah kolom yang paling SERING berulang, bukan dari baris
     * pertama: berkas alat kerap diawali beberapa baris metadata ("Method,XYZ")
     * yang pemisahnya berbeda dari tabel hasilnya, sehingga menebak dari baris
     * pertama saja membuat seluruh berkas salah dipecah.
     */
    private char[] urutkanPemisah(List<String> baris) {
        char[] calon = new char[] { ';', ',', '	', '|' };
        int[] skor = new int[calon.length];
        int lihat = Math.min(baris.size(), 40);
        for (int i = 0; i < calon.length; i++) {
            Map<Integer, Integer> hist = new java.util.HashMap<Integer, Integer>();
            for (int j = 0; j < lihat; j++) {
                int n = pecah(baris.get(j), calon[i]).length;
                if (n < 2) {
                    continue;
                }
                Integer ada = hist.get(Integer.valueOf(n));
                hist.put(Integer.valueOf(n), Integer.valueOf(ada == null ? 1 : ada.intValue() + 1));
            }
            for (Map.Entry<Integer, Integer> e : hist.entrySet()) {
                int s = e.getValue().intValue() * 100 + e.getKey().intValue();
                if (s > skor[i]) {
                    skor[i] = s;
                }
            }
        }
        Integer[] urut = new Integer[calon.length];
        for (int i = 0; i < calon.length; i++) {
            urut[i] = Integer.valueOf(i);
        }
        final int[] sk = skor;
        Arrays.sort(urut, new java.util.Comparator<Integer>() {
            public int compare(Integer a, Integer b) {
                return sk[b.intValue()] - sk[a.intValue()];
            }
        });
        char[] keluar = new char[calon.length];
        for (int i = 0; i < calon.length; i++) {
            keluar[i] = calon[urut[i].intValue()];
        }
        return keluar;
    }

    /** Pemecah CSV sederhana yang menghormati tanda kutip ganda. */
    private String[] pecah(String baris, char pemisah) {
        List<String> keluar = new ArrayList<String>();
        StringBuilder sekarang = new StringBuilder();
        boolean dalamKutip = false;
        for (int i = 0; i < baris.length(); i++) {
            char c = baris.charAt(i);
            if (c == '"') {
                boolean kutipGanda = dalamKutip && i + 1 < baris.length()
                        && baris.charAt(i + 1) == '"';
                if (kutipGanda) {
                    sekarang.append('"');
                    i++;
                } else {
                    dalamKutip = !dalamKutip;
                }
            } else if (c == pemisah && !dalamKutip) {
                keluar.add(sekarang.toString().trim());
                sekarang.setLength(0);
            } else {
                sekarang.append(c);
            }
        }
        keluar.add(sekarang.toString().trim());
        return keluar.toArray(new String[0]);
    }

    /* ------------------------------------------------------------------ Excel */

    private List<Map<String, String>> bacaExcel(MultipartFile f, String nama, List<String> catatan)
            throws Exception {
        List<String[]> tabel = new ArrayList<String[]>();
        /* Nomor baris Excel yang SEBENARNYA, bukan urutan dalam daftar: baris
           kosong dan baris yang tidak pernah dibuat dilewati POI, jadi urutan
           dalam daftar tidak sama dengan nomor yang kelihatan di Excel. */
        List<Integer> nomor = new ArrayList<Integer>();
        InputStream in = f.getInputStream();
        Workbook wb = null;
        try {
            wb = WorkbookFactory.create(in);
            Sheet sheet = wb.getNumberOfSheets() > 0 ? wb.getSheetAt(0) : null;
            if (sheet == null) {
                return new ArrayList<Map<String, String>>();
            }
            for (Row row : sheet) {
                int n = row.getLastCellNum();
                if (n <= 0) {
                    continue;
                }
                String[] kolom = new String[n];
                boolean adaIsi = false;
                for (int i = 0; i < n; i++) {
                    kolom[i] = teksSel(row.getCell(i));
                    if (!kolom[i].isEmpty()) {
                        adaIsi = true;
                    }
                }
                if (adaIsi) {
                    tabel.add(kolom);
                    nomor.add(Integer.valueOf(row.getRowNum() + 1));
                }
            }
        }
        finally {
            if (wb != null) {
                try {
                    wb.close();
                }
                catch (Exception ignore) {
                    // menutup workbook tidak boleh menutupi kesalahan aslinya
                }
            }
            in.close();
        }
        return dariTabel(tabel, nomor, nama, catatan);
    }

    private String teksSel(Cell c) {
        if (c == null) {
            return "";
        }
        try {
            if (c.getCellType() == CellType.NUMERIC) {
                double d = c.getNumericCellValue();
                boolean bulat = !Double.isInfinite(d) && d == Math.rint(d);
                return bulat ? String.valueOf((long) d)
                             : BigDecimal.valueOf(d).stripTrailingZeros().toPlainString();
            }
            if (c.getCellType() == CellType.FORMULA) {
                try {
                    return String.valueOf(c.getNumericCellValue());
                }
                catch (Exception e) {
                    return c.getStringCellValue().trim();
                }
            }
            return c.toString().trim();
        }
        catch (Exception e) {
            return "";
        }
    }

    /* ------------------------------------------------------------------ umum */

    /** Mencari baris kepala lalu menarik kolom parameter/nilai/satuan darinya. */
    /**
     * @param nomorBaris nomor baris asli tiap entri {@code tabel}, atau
     *                   {@code null} kalau urutannya memang sama dengan nomor
     *                   barisnya (kasus CSV/TXT, yang baris kosongnya ikut
     *                   disimpan justru supaya tetap sejajar).
     */
    private List<Map<String, String>> dariTabel(List<String[]> tabel, List<Integer> nomorBaris,
                                                String nama, List<String> catatan) {
        List<Map<String, String>> hasil = new ArrayList<Map<String, String>>();
        int iKepala = -1;
        int cParam = -1;
        int cNilai = -1;
        int cSatuan = -1;

        /* Baris kepala tidak selalu baris pertama: berkas alat sering diawali
           beberapa baris metadata (nama metode, operator, tanggal). Dicari baris
           pertama yang punya kolom parameter DAN kolom nilai sekaligus. */
        /* Jendelanya dilonggarkan dari 30 ke 60 sejak baris kosong ikut disimpan
           demi menjaga nomor baris: baris kosong sekarang ikut memakan jatah
           pencarian, jadi batas lama bisa membuat baris kepala terlewat pada
           berkas yang metadatanya berjarak-jarak. */
        int batas = Math.min(tabel.size(), 60);
        for (int i = 0; i < batas; i++) {
            String[] k = tabel.get(i);
            int p = cariKolom(k, KOL_PARAM);
            int v = cariKolom(k, KOL_NILAI);
            if (p >= 0 && v >= 0 && p != v) {
                iKepala = i;
                cParam = p;
                cNilai = v;
                cSatuan = cariKolom(k, KOL_SATUAN);
                break;
            }
        }
        if (iKepala < 0) {
            String kolomAda = tabel.isEmpty() ? "(kosong)" : gabung(tabel.get(0));
            catatan.add(nama + ": kolom parameter/nilai tidak dikenali. Kolom yang terbaca: " + kolomAda);
            return hasil;
        }

        for (int i = iKepala + 1; i < tabel.size(); i++) {
            String[] k = tabel.get(i);
            String kode = cParam < k.length && k[cParam] != null ? k[cParam].trim() : "";
            String nilai = cNilai < k.length && k[cNilai] != null ? k[cNilai].trim() : "";
            if (kode.isEmpty() || nilai.isEmpty()) {
                continue;
            }
            String satuan = cSatuan >= 0 && cSatuan < k.length && k[cSatuan] != null
                    ? k[cSatuan].trim() : "";
            int no = nomorBaris != null && i < nomorBaris.size()
                    ? nomorBaris.get(i).intValue() : i + 1;
            hasil.add(baris(nama, no, kode, nilai, satuan));
        }
        return hasil;
    }

    private String gabung(String[] k) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < k.length; i++) {
            if (b.length() > 0) {
                b.append(" | ");
            }
            b.append(k[i] == null ? "" : k[i]);
        }
        return b.toString();
    }

    private int cariKolom(String[] kepala, List<String> sinonim) {
        for (int i = 0; i < kepala.length; i++) {
            String h = kepala[i] == null ? "" : kepala[i].trim().toLowerCase();
            if (h.isEmpty()) {
                continue;
            }
            for (String s : sinonim) {
                if (h.equals(s)) {
                    return i;
                }
            }
        }
        /* Kecocokan persis diutamakan; baru kalau tidak ada, dicoba yang
           mengandung -- supaya "Result (mg/L)" tetap kena, tapi tidak merebut
           kolom lain yang namanya kebetulan mirip. */
        for (int i = 0; i < kepala.length; i++) {
            String h = kepala[i] == null ? "" : kepala[i].trim().toLowerCase();
            if (h.isEmpty()) {
                continue;
            }
            for (String s : sinonim) {
                if (h.contains(s)) {
                    return i;
                }
            }
        }
        return -1;
    }
}
