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
 * jalan — kolomnya tetap selebar waktu pertama kali dibuat, dan penyimpanan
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
 * itu DICATAT dan boot diteruskan — supaya satu kolom yang tidak jadi lebar
 * tidak membuat seluruh aplikasi tidak bisa hidup.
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
        { "blims_sample", "notes", "8000" },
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
    }

    private void lebarkan(String tabel, String kolom, int minimum) throws Exception {
        try (Connection c = this.ds.getConnection()) {
            int sekarang = this.lebarSekarang(c, tabel, kolom);
            if (sekarang < 0) {
                LOG.warn("[skema] kolom {}.{} tidak ditemukan — dilewati", tabel, kolom);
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
