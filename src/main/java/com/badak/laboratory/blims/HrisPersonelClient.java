package com.badak.laboratory.blims;

import java.util.ArrayList;
import java.util.List;

/**
 * Titik sambung ke HRIS untuk menarik Daftar Riwayat Hidup Singkat (DRHS).
 *
 * <p>Revisi #42 dan #44 meminta tombol "Update from HRIS", tetapi bentuk
 * integrasinya masih menunggu konfirmasi Pak Fatur. Antarmuka ini sengaja
 * dipisahkan supaya penyambungannya nanti berarti <b>mengganti satu kelas</b>,
 * bukan menyisir controller. <b>Jangan dihapus</b> walau implementasinya masih
 * buntu.
 *
 * <p>Cara menyambungkannya nanti:
 * <ol>
 *   <li>Buat kelas baru yang mengimplementasikan antarmuka ini (mis. memanggil
 *       REST HRIS lewat {@code RestTemplate}).</li>
 *   <li>Beri anotasi {@code @Component} dan {@code @Primary}, atau hapus
 *       {@link HrisPersonelClientBuntu} dari pemindaian.</li>
 *   <li>Isi kredensialnya di {@code config/secrets.properties} -- tidak pernah
 *       di {@code application.properties} yang masuk git.</li>
 * </ol>
 *
 * <p>Seluruh layar tetap berfungsi penuh saat HRIS mati: data DRHS bisa diisi
 * dan disunting manual di LIMS, dan tombol tariknya hanya melaporkan bahwa
 * sambungannya belum tersedia.
 */
public interface HrisPersonelClient {

    /** Satu baris riwayat: pendidikan, pekerjaan, atau pelatihan. */
    final class Riwayat {
        public String bagian;      /* Pendidikan | Pekerjaan | Pelatihan | Keahlian */
        public String uraian;      /* nama sekolah, jabatan, atau judul pelatihan   */
        public String mulai;
        public String selesai;
        public String institusi;
        public String keterangan;

        public Riwayat() { }

        public Riwayat(String bagian, String uraian, String mulai, String selesai,
                       String institusi, String keterangan) {
            this.bagian = bagian;
            this.uraian = uraian;
            this.mulai = mulai;
            this.selesai = selesai;
            this.institusi = institusi;
            this.keterangan = keterangan;
        }
    }

    /** Isi DRHS seorang pekerja sebagaimana dikenal HRIS. */
    final class Personel {
        public String employeeNo;
        public String nama;
        public String tempatTanggalLahir;
        public String jenisKelamin;
        public String alamat;
        public String kontak;
        public String jabatan;
        public String unitKerja;
        public String mulaiBekerja;
        public String ringkasan;
        public List<Riwayat> riwayat = new ArrayList<>();
    }

    /** Apakah sambungan HRIS sudah dikonfigurasi dan bisa dipakai. */
    boolean tersedia();

    /** Keterangan singkat untuk ditampilkan ke pengguna saat tariknya gagal. */
    String keterangan();

    /**
     * Ambil DRHS satu pekerja menurut nomor pegawainya.
     *
     * @return null kalau HRIS tidak tersedia atau pekerjanya tidak ditemukan
     */
    Personel ambil(String employeeNo);
}
