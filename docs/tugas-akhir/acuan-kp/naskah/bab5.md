# BAB V PENUTUP

## 5.1 Kesimpulan

Berdasarkan pelaksanaan Kerja Praktek di Information Technology Section, Business Support Department, PT Badak NGL, pada 3 Agustus sampai 30 November 2026, diperoleh kesimpulan berikut.

1.  **Keluhan pada modul Badge berakar pada tiga persoalan utama, ditambah rancangan antarmuka yang membingungkan.** Ketiga akar persoalan tersebut adalah waktu tanggap lambat tanpa *cache* peramban dengan muatan halaman 2,93 MB, pengiriman surel kembar akibat penjadwal ganda dengan isi surel bergambar berat, serta pemakaian fondasi basis data yang belum maksimal di atas skema yang terpecah (52 tabel modul dengan mesin persetujuan berbasis orang). *View*, indeks, dan *package* sudah tersedia sejak awal; yang belum adalah pemakaiannya secara penuh.

2.  **Optimasi aset, *cache* peramban, dan perbaikan pengiriman surel menuntaskan keluhan performa dan notifikasi ganda.** Muatan per halaman turun dari 2,93 MB menjadi 495 KB (turun 83,1 persen), waktu muat `/request/new` turun dari 9,3 detik menjadi 0,6 detik, `/switchuser` dari 3--5 detik menjadi di bawah 50 milidetik, dan `/payment` dari 2,6 detik (86 kueri) menjadi 0,6 detik (13 kueri). Surel kini hanya dikirim sisi intranet dengan isi HTML ringan dan batas waktu sepuluh detik.

3.  **Perancangan ulang skema menyederhanakan struktur secara terukur.** Jumlah tabel modul turun dari 52 menjadi 29 pada saat perombakan, dengan persetujuan berbasis jabatan menggantikan sebelas tabel mesin persetujuan. Penambahan fitur sampai akhir periode menjadikannya 39 tabel dengan 64 *view* presentasi dan 66 indeks di luar indeks *constraint*.

4.  **Pemusatan aturan bisnis pada 8 *package* PL/SQL bersama *view* membentuk satu sumber kebenaran.** Seluruh penulisan data melewati kelas `PkgCaller` menuju *package* dan seluruh pembacaan tampilan melewati *view*, sehingga aplikasi intranet, portal vendor, dan aplikasi gerbang tunduk pada aturan yang sama dengan lapisan *service* yang tipis.

5.  **Modul Izin Barang Masuk berhasil dibangun pada tiga sisi aplikasi dan menutup kesenjangan pencatatan.** Alur yang sebelumnya berjalan di atas surat fisik lima meja kini dilayani portal vendor, aplikasi intranet, dan aplikasi Android petugas gerbang: pengajuan, verifikasi data pengemudi dan kendaraan, persetujuan berjenjang satu sampai lima langkah, surat izin berkode QR, inspeksi *Traffic*, keputusan Perwira, *check-in* dan *check-out*, serta antrean tindakan saat jaringan terputus.

6.  **Rancangan sistem terdokumentasi secara lengkap.** Arsitektur, DFD level 0 sampai 2, *use case diagram*, *flow of document*, diagram status, dan ERD seluruh tabel disusun dari kode dan kamus data yang terpasang, disertai panduan pengguna.

7.  **Pengujian dijalankan berlapis dan temuannya terdokumentasi.** Pada 27 November 2026 pengujian intranet lolos 122 dari 122, internet 38 dari 38, dan aplikasi gerbang 115 lolos dengan 1 dilewati. Pengujian sistem melalui antarmuka menghasilkan 30 temuan; 25 diperbaiki dan lolos pengujian ulang, tiga berada pada pustaka *platform*, satu ditutup atas keputusan pengguna, dan satu masih terbuka dengan tingkat keparahan *Low*.

8.  **Pekerjaan belum terbukti pada lingkungan produksi.** Rilis sampai 261213 sudah dipasang pada lingkungan pengembangan lokal dan perusahaan, tetapi belum pada produksi. Waktu tanggap yang terukur (nilai tengah 1,2 sampai 3,2 detik) berasal dari lingkungan lokal sehingga belum mencerminkan perilaku produksi.

## 5.2 Saran

Saran berikut ditujukan bagi mahasiswa yang akan melaksanakan Kerja Praktek pada periode berikutnya, khususnya pada bidang Web Programmer.

1.  **Pakailah fase awal untuk memahami sistem, bukan untuk segera menulis kode.** Rentang 3 Agustus sampai 9 September penulis gunakan untuk mengamati cara pengguna memakai aplikasi, membaca dokumentasi, dan mengaudit struktur basis data tanpa menghasilkan satu pun perubahan kode pada Security Suite, sekalipun penugasan harian pada periode itu masih berbagi waktu dengan aplikasi lain di seksi yang sama. Pemahaman yang terbentuk pada fase itulah yang kemudian memungkinkan penulis mengenali akar masalah, bukan sekadar gejalanya.

2.  **Telusuri akar masalah sebelum menambal gejala, dan pastikan tiap temuan dapat direproduksi.** Penulis sempat menambahkan *cache* dan memperbaiki kesalahan satu per satu, dan pola itu terbukti tidak menyelesaikan persoalan karena keluhan serupa muncul kembali di halaman lain.

3.  **Pastikan setiap klaim dapat dibuktikan dari sistem.** Angka dalam laporan sebaiknya diambil langsung dari kamus data, log pemasangan rilis, riwayat *commit*, atau keluaran pengujian.

4.  **Catat pekerjaan ke sistem kendali versi secara disiplin, terutama ketika rancangan masih berubah.** Pada fase perombakan yang cepat, pencatatan versi mudah tertinggal dari pekerjaan yang berjalan dan menyulitkan penelusuran.

5.  **Tanyakan aturan bisnis langsung kepada penggunanya.** Banyak aturan perizinan hanya diketahui petugas yang menjalankannya sehari-hari. Prototipe sederhana yang diminta tanggapan terbukti lebih efektif daripada menunggu dokumen kebutuhan yang lengkap.

6.  **Pelajari versi basis data produksi sejak awal.** Perbedaan versi Oracle antara lingkungan pengembangan dan produksi menimbulkan kesalahan yang baru muncul setelah rilis.

7.  **Lanjutkan pekerjaan dari batasan yang dicatat.** Pembaruan skrip uji integrasi HTTP, uji coba pada lingkungan produksi bersama Database Administrator, dan pengujian aplikasi gerbang di jaringan gerbang sebenarnya merupakan titik awal yang jelas bagi pekerjaan berikutnya.
