package com.badak.laboratory.blims;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Statement;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Melebarkan kolom teks yang sudah terlanjur ada di basis data.
 *
 * <p><b>Kenapa perlu kelas ini.</b> {@code spring.jpa.hibernate.ddl-auto=update}
 * hanya MENAMBAH tabel dan kolom yang belum ada; ia tidak pernah mengubah tipe
 * atau panjang kolom yang sudah ada. Jadi mengganti {@code @Column(length=...)}
 * di kelas entity saja TIDAK berpengaruh apa-apa pada basis data yang sudah
 * jalan - kolomnya tetap selebar waktu pertama kali dibuat, dan penyimpanan
 * tetap gagal dengan "Value too long for column".
 *
 * <p>Persoalan yang memunculkannya: {@code blims_sample.notes} dibuat selebar
 * 2000 karakter. Satu baris jejak impor GC memuat nama berkas keluaran alat
 * yang panjang (~215 karakter), jadi sesudah kira-kira sepuluh impor pada satu
 * sample kolomnya penuh. Sejak saat itu SETIAP penekanan tombol Terapkan
 * membalas halaman 500 dan hasil ujinya tidak jadi tersimpan.
 * Lihat {@link BlimsSample#getNotes()} dan
 * {@code BlimsService.appendSampleNote} yang memangkas isinya.
 *
 * <p><b>Sifatnya aman diulang.</b> Lebarnya diperiksa dulu lewat metadata JDBC;
 * kalau sudah cukup lebar tidak ada perintah yang dijalankan. Melebarkan kolom
 * tidak pernah memotong isi yang sudah ada. Kalau perintahnya gagal, kegagalan
 * itu DICATAT dan boot diteruskan - supaya satu kolom yang tidak jadi lebar
 * tidak membuat seluruh aplikasi tidak bisa hidup.
 *
 * <p><b>Tugas kedua: menyelaraskan sequence.</b> Sejak persiapan pindah ke
 * Oracle, seluruh 39 entity memakai {@code GenerationType.SEQUENCE}, bukan lagi
 * {@code IDENTITY} - Oracle 11g XE tidak punya identity column sama sekali.
 * Pada basis data H2 yang SUDAH BERISI DATA, {@code ddl-auto=update} akan
 * membuat sequence yang belum ada, tapi membuatnya mulai dari 1. Baris pertama
 * yang disimpan sesudah itu langsung bentrok dengan id yang sudah terpakai:
 * <pre>Unique index or primary key violation: PRIMARY KEY ON ... (ID)</pre>
 * Jadi setiap sequence digeser ke {@code MAX(id) + 1} saat boot.
 *
 * <p>Penyelarasan itu H2 saja dan disengaja. Oracle 11g tidak punya
 * {@code ALTER SEQUENCE ... RESTART WITH}, dan skema Oracle-nya toh dibangun
 * dari nol lalu diisi oleh alat migrasi, yang menyetel sequence-nya sendiri di
 * akhir. Di basis data selain H2 bagian ini tidak melakukan apa-apa.
 *
 * <p>Sengaja memakai {@code DataSource} utama secara eksplisit
 * ({@code @Qualifier("dataSource")}): di aplikasi ini ada DataSource kedua ke
 * Oracle HR, dan bean {@code JdbcTemplate} yang polos justru menunjuk ke sana.
 */
@Component
@Order(value=5)
public class BlimsSkemaMigrasi implements CommandLineRunner {

    private static final Logger LOG = LoggerFactory.getLogger(BlimsSkemaMigrasi.class);

    /** {tabel, kolom, lebar minimum}. Tambahkan baris baru kalau ada kolom lain yang perlu dilebarkan. */
    private static final String[][] PELEBARAN = {
        { "blims_sample", "notes", "4000" },
        /* QMS_FINDACTION menyimpan tiga uraian tindakan perbaikan audit:
           c3=Analisis Penyebab, c4=Koreksi, c5=Tindakan Korektif. Pada formulir
           client yang sungguhan kolom Koreksi saja sudah ~185 karakter (memuat
           nomor memo lengkap), jadi 255 terlalu sempit dan isinya akan gagal
           tersimpan dengan "Value too long for column". Dilebarkan untuk SELURUH
           tabel karena c3/c4/c5 dipakai bersama semua module -- melebarkan kolom
           tidak pernah memotong isi yang sudah ada. */
        { "blims_master_item", "c3", "1000" },
        { "blims_master_item", "c4", "1000" },
        { "blims_master_item", "c5", "1000" },
    };

    private final DataSource ds;

    public BlimsSkemaMigrasi(@Qualifier(value="dataSource") DataSource ds) {
        this.ds = ds;
    }

    @Override
    public void run(String... args) {
        for (String[] baris : PELEBARAN) {
            try {
                this.lebarkan(baris[0], baris[1], Integer.parseInt(baris[2]));
            } catch (Exception e) {
                LOG.error("[skema] GAGAL melebarkan {}.{} -> {}. Boot diteruskan, tapi "
                        + "penyimpanan ke kolom itu masih bisa gagal.",
                        baris[0], baris[1], baris[2], e);
            }
        }
        try {
            this.selaraskanSequence();
        } catch (Exception e) {
            LOG.error("[skema] GAGAL menyelaraskan sequence. Boot diteruskan, tapi "
                    + "penyimpanan baris baru bisa bentrok id.", e);
        }
    }

    /**
     * Menggeser setiap {@code SEQ_*} ke {@code MAX(id) + 1} pada tabelnya.
     *
     * <p>Hanya dijalankan di H2 (lihat javadoc kelas). Aman diulang: sequence
     * yang sudah berada di atas {@code MAX(id)} tidak disentuh, dan tabel yang
     * kosong dilewati.
     */
    private void selaraskanSequence() throws Exception {
        try (Connection c = this.ds.getConnection()) {
            String produk = c.getMetaData().getDatabaseProductName();
            if (produk == null || produk.toUpperCase().indexOf("H2") < 0) {
                LOG.info("[skema] penyelarasan sequence dilewati (basis data {})", produk);
                return;
            }
            java.util.List<String[]> pasangan = new java.util.ArrayList<String[]>();
            try (Statement s = c.createStatement();
                 ResultSet rs = s.executeQuery(
                     "SELECT SEQUENCE_NAME FROM INFORMATION_SCHEMA.SEQUENCES"
                   + " WHERE SEQUENCE_NAME LIKE 'SEQ\\_%' ESCAPE '\\'")) {
                while (rs.next()) {
                    String seq = rs.getString(1);
                    pasangan.add(new String[]{ seq, seq.substring(4) });
                }
            }
            int digeser = 0;
            for (String[] x : pasangan) {
                if (this.geser(c, x[0], x[1])) {
                    digeser++;
                }
            }
            LOG.info("[skema] sequence diperiksa: {}, digeser: {}", pasangan.size(), digeser);
        }
    }

    /**
     * Nama kolom kunci primer sebuah tabel menurut metadata JDBC, atau
     * {@code null} kalau tabelnya tidak ada / kuncinya bukan satu kolom.
     *
     * <p>Sengaja tidak menebak {@code "id"}: tabel {@code app_*} milik pustaka
     * {@code com.badaklng:platform} memakai nama lain, dan menebak membuat
     * penyelarasan mengeluh "Column ID not found" untuk tabel yang sebenarnya
     * baik-baik saja.
     */
    private String kunciPrimer(Connection c, String tabel) {
        try (ResultSet rs = c.getMetaData().getPrimaryKeys(null, null, tabel.toUpperCase())) {
            String kolom = null;
            int jumlah = 0;
            while (rs.next()) {
                kolom = rs.getString("COLUMN_NAME");
                jumlah++;
            }
            return jumlah == 1 ? kolom : null;
        } catch (Exception e) {
            return null;
        }
    }

    /** true kalau sequence-nya benar-benar digeser. */
    private boolean geser(Connection c, String sequence, String tabel) {
        String kunci = this.kunciPrimer(c, tabel);
        if (kunci == null) {
            LOG.debug("[skema] {} dilewati: {} tidak punya kunci primer satu kolom", sequence, tabel);
            return false;
        }
        try (Statement s = c.createStatement()) {
            long maks;
            try (ResultSet rs = s.executeQuery("SELECT COALESCE(MAX(" + kunci + "), 0) FROM " + tabel)) {
                if (!rs.next()) {
                    return false;
                }
                maks = rs.getLong(1);
            }
            if (maks <= 0) {
                return false;
            }
            long berikut;
            try (ResultSet rs = s.executeQuery(
                    "SELECT BASE_VALUE FROM INFORMATION_SCHEMA.SEQUENCES"
                  + " WHERE SEQUENCE_NAME = '" + sequence + "'")) {
                berikut = rs.next() ? rs.getLong(1) : 1L;
            }
            if (berikut > maks) {
                return false;
            }
            s.execute("ALTER SEQUENCE " + sequence + " RESTART WITH " + (maks + 1));
            LOG.warn("[skema] {} digeser ke {} (MAX({}.{})={})", sequence, maks + 1, tabel, kunci, maks);
            return true;
        } catch (Exception e) {
            /* Tabelnya belum ada, atau namanya tidak sepadan dengan sequence-nya.
               Dicatat lalu diteruskan -- satu sequence yang tidak bisa digeser
               tidak boleh menggagalkan boot seluruh aplikasi. */
            LOG.warn("[skema] {} tidak bisa diselaraskan terhadap tabel {}: {}",
                    sequence, tabel, e.getMessage());
            return false;
        }
    }

    private void lebarkan(String tabel, String kolom, int minimum) throws Exception {
        try (Connection c = this.ds.getConnection()) {
            int sekarang = this.lebarSekarang(c, tabel, kolom);
            if (sekarang < 0) {
                LOG.warn("[skema] kolom {}.{} tidak ditemukan - dilewati", tabel, kolom);
                return;
            }
            if (sekarang >= minimum) {
                return;
            }
            String sql = "ALTER TABLE " + tabel + " ALTER COLUMN " + kolom
                    + " SET DATA TYPE VARCHAR(" + minimum + ")";
            try (Statement s = c.createStatement()) {
                s.execute(sql);
            }
            LOG.warn("[skema] {}.{} dilebarkan dari {} ke {} karakter", tabel, kolom, sekarang, minimum);
        }
    }

    /** Lebar kolom menurut metadata JDBC, atau -1 kalau kolomnya tidak ketemu. */
    private int lebarSekarang(Connection c, String tabel, String kolom) throws Exception {
        DatabaseMetaData md = c.getMetaData();
        // H2 menyimpan nama dalam huruf besar; basis data lain huruf kecil. Coba keduanya.
        String[][] coba = {
            { tabel.toUpperCase(), kolom.toUpperCase() },
            { tabel.toLowerCase(), kolom.toLowerCase() },
        };
        for (String[] nama : coba) {
            try (ResultSet rs = md.getColumns(null, null, nama[0], nama[1])) {
                if (rs.next()) {
                    return rs.getInt("COLUMN_SIZE");
                }
            }
        }
        return -1;
    }
}
