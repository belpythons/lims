# BAB IV HASIL DAN KEGIATAN KERJA PRAKTEK

## 4.1 Deskripsi Kegiatan

### 4.1.1 Posisi dan Lingkungan Kerja

Penulis ditempatkan pada Information Technology Section, Business Support Department, dengan bidang pekerjaan **Web Programmer**. Objek pekerjaan adalah aplikasi **Security Suite (SES)**, sistem informasi berbasis web untuk perizinan keamanan di lingkungan kilang, yang pada saat itu sudah dirilis dengan modul Badge dan sudah dipakai di lingkungan produksi.

Lingkungan teknis yang dipakai dirangkum pada Tabel 4.1.

Tabel 4.1. Lingkungan teknis pengembangan aplikasi Security Suite

| **Komponen** | **Keterangan** |
|--------------------------|--------------------------------------------------------------|
| Bahasa dan kerangka kerja | Java (target 1.8), Spring Boot 2.7.18, Thymeleaf sebagai *template engine* |
| Basis data | Oracle; produksi 11.2.0.4, pengembangan lokal Oracle XE 21c (service XEPDB1) |
| Pustaka bersama | Pustaka *platform* internal 1.5.8 (autentikasi LDAP, hak akses per halaman, penyimpanan berkas, antrean surel, log dan kesalahan) |
| Pengemasan dan penyajian | WAR; Tomcat tertanam untuk pengembangan lokal, WebLogic untuk produksi |
| Aplikasi bergerak | Flutter (Android) untuk petugas gerbang |
| Pengujian | JUnit melalui Maven, uji Flutter, Playwright pada peramban |
| Kendali versi | Git |

Aplikasi dipecah menjadi dua proyek web yang berdiri sendiri, yaitu **intranet** yang melayani pengguna di jaringan internal dan **internet** yang melayani portal vendor serta antarmuka program aplikasi bagi perangkat bergerak.

### 4.1.2 Titik Berangkat dan Kronologi Pekerjaan

Satu hal perlu diluruskan sejak awal agar pembacaan bab ini tepat. Aplikasi Security Suite **tidak dibangun dari nol pada periode Kerja Praktek ini**. Pada saat penulis mulai ditempatkan, aplikasi tersebut sudah dirilis dengan **modul Badge** dan sudah dipakai di lingkungan produksi. Repositorinya mulai dibangun pada 28 Agustus 2026 oleh rekan kerja lain, sebagaimana dicatat pada bagian atribusi di akhir subbab ini.

Seluruh pekerjaan pada bab ini berangkat dari **masukan pascaproduksi**, yaitu keluhan pengguna, kesalahan yang tercatat sendiri oleh aplikasi, dan kebutuhan yang berubah setelah modul Badge dipakai sehari-hari. Bulan pertama penempatan (3 Agustus sampai 9 September 2026) sengaja tidak menghasilkan perubahan kode pada aplikasi Security Suite; waktu tersebut dipakai memahami cara pengguna memakai aplikasi, membaca dokumentasi, serta mengaudit skema basis data, sementara penugasan harian penulis pada periode itu masih berbagi waktu dengan aplikasi lain di lingkungan Information Technology Section sebagaimana tercatat pada Lampiran 2.

Pekerjaan penulis terbagi menjadi **dua aliran yang berjalan beriringan**:

1.  **Menguji dan menstabilkan modul Badge yang sudah rilis**, sekaligus menuntaskan keluhan performa, surel kembar, pemakaian fondasi basis data, serta menyesuaikan alur dengan kebutuhan pengguna yang berubah sejak rilis pertama.
2.  **Membangun modul Izin Barang Masuk** yang sebelumnya belum ada di dalam sistem, termasuk portal vendor dan aplikasi petugas gerbang.

Keduanya berdiri di atas fondasi yang sama, sehingga tindak lanjut temuan pada modul Badge langsung dapat dipakai pula oleh modul Izin Barang Masuk. Kronologi pekerjaan disusun berdasarkan riwayat *commit* pada sistem kendali versi serta paket rilis basis data bernomor. Rinciannya disajikan pada Tabel 4.2.

Tabel 4.2. Kronologi pekerjaan selama Kerja Praktek

| **Periode** | **Pekerjaan** | **Bukti** |
|--------------|---------------------------------------------------|------------------|
| 3 Agt -- 9 Sep 2026 | Memahami cara pengguna memakai aplikasi, mempelajari pustaka *platform*, membaca dokumentasi, dan mengaudit skema basis data. Belum menghasilkan perubahan kode pada Security Suite | Tidak ada *commit* penulis pada repositori SES |
| 10 -- 30 Sep 2026 | Penyelarasan autentikasi, pintasan perpanjangan badge dan stiker, perancangan ulang alur persetujuan, enam temuan konfigurasi admin, pelimpahan wewenang sementara | 7ba474f, 2d673a7, 175b2d0, 50268a7, c2cf0c5 |
| 1 Okt 2026 | **Modul Izin Barang Masuk mulai dibangun** | f971ca7 |
| 9 -- 14 Okt 2026 | Rute persetujuan bertingkat, daftar periksa *screening*, dokumen izin berkop surat dengan verifikasi kode QR, pemisahan *build* menjadi dua aplikasi | b26feb2, be40458, 39eea7c |
| 15 -- 21 Okt 2026 | Pembatasan cakupan data pada riwayat dan dasbor, penelusuran keterlibatan pada persetujuan, paket rilis produksi | 94c3577, 14a97e7, c014c44 |
| 23 -- 28 Okt 2026 | Optimasi performa: waktu muat, aset logo, *cache* peramban, pemecah berkas PDF di peramban | 5a7a740, 72502f5, b86f1af, b3940a9 |
| 29 Okt -- 5 Nov 2026 | Perbaikan kesalahan produksi: ORA-01795, ORA-00933 pada paginasi, penyesuaian *dialect* Oracle | 2761c70, 8ed7cf4, 434c166 |
| 9 -- 13 Nov 2026 | **Audit dan perombakan skema basis data**, penyusunan ulang kode di atas skema baru | c21cf23, 6425a7c, rilis 261113 |
| 14 -- 18 Nov 2026 | Uji tampilan seluruh modul (30 temuan), audit surel dan waktu muat, kompatibilitas Oracle 11.2, persetujuan per pekerja dan per kendaraan, pembersihan skema | Rilis 261122--261129 |
| 19 -- 25 Nov 2026 | Penyamaan modul Badge dan Izin Barang Masuk dengan rancangan antarmuka, audit status, penyalinan skema ke lingkungan pengembangan perusahaan | Rilis 261130--261205 |
| 26 Nov 2026 | Formulir izin barang masuk intranet disamakan dengan portal vendor, inspeksi ulang *Traffic* beserta riwayatnya | Rilis 261206--261210 |
| 27 Nov 2026 | Login aplikasi gerbang dengan akun LDAP, penyederhanaan data induk, layar kerja Pos Stiker, halaman Perangkat Pos, diagram sistem dan panduan pengguna | Rilis 261211--261214 |

Sebagai catatan atribusi, repositori aplikasi mulai dibangun pada 28 Agustus 2026 oleh rekan kerja lain sebelum penulis mulai berkontribusi pada kode. Beberapa perbaikan juga dikerjakan rekan kerja lain secara mandiri, antara lain penyesuaian paginasi untuk Oracle 11.2 (8e26837), penyesuaian *dialect* Oracle (434c166), dan pemisahan kredensial contoh dari berkas hasil *build* (d07a224).

## 4.2 Hasil Kegiatan

Hasil kegiatan disajikan mengikuti urutan pengerjaan: analisis keadaan awal, perancangan sistem, implementasi basis data, implementasi aplikasi web dan aplikasi gerbang, perbaikan surel dan performa, pengujian, pembahasan, serta batasan pekerjaan.

### 4.2.1 Analisis Keadaan Awal

Sebelum satu baris kode diubah, keadaan yang berjalan dipetakan lebih dulu: alur perizinan barang masuk yang masih manual, keadaan skema basis data beserta pemakaian fondasinya, perilaku pengiriman surel, serta muatan halaman dan waktu tanggap awal.

#### a. Alur izin barang masuk sebelum digitalisasi

Perizinan barang masuk belum memiliki pencatatan di dalam sistem ketika kebutuhannya disampaikan pengguna. Seluruh prosesnya berjalan di atas surat fisik yang melewati lima meja secara berurutan sebagaimana diperlihatkan Gambar 4.1.

![](gambar/dg-imb-manual.png#9)

Gambar 4.1. Alur izin barang masuk sebelum digitalisasi

Vendor atau ekspedisi menyiapkan surat pengantar beserta salinan dokumen pembelian dan pengiriman yang ditandatangani pimpinan vendor. Berkas itu diserahkan ke admin departemen pengguna, diketik ulang menjadi memo permohonan izin, lalu diantar untuk ditandatangani Supervisor dan Manager Procurement, Supervisor dan Manager Warehouse, serta terakhir Manager Security. Setelah lengkap, surat izin dicetak dan dibawa pengemudi ke pos jaga untuk dicocokkan secara manual dengan barang dan kendaraan yang datang.

Dua kelemahan melekat pada alur ini. Pertama, berkas berpindah tangan antarmeja, sehingga waktu tunggu terbesar bukan pada pengambilan keputusan melainkan pada perpindahan berkasnya. Kedua, bila surat hilang atau satu tanda tangan terlewat, prosesnya diulang dari awal tanpa jejak yang bisa ditelusuri. Sistem informasi pencatatan barang masuk berbasis web telah terbukti meningkatkan ketertelusuran pada berbagai organisasi [@munawaroh2025], dan itulah yang menjadi sasaran modul ini.

#### b. Keadaan skema dan pemakaian fondasinya

Skema lama memuat 76 tabel, 52 di antaranya milik modul SES dan sisanya milik pustaka *platform* internal. Sebelas tabel dipakai hanya untuk menjalankan mesin persetujuan buatan sendiri yang menyimpan *orang* sebagai penentu persetujuan, bukan *posisi*, sehingga rotasi jabatan membuat data penugasan menjadi usang.

Fondasi basis data yang dibutuhkan sebenarnya **sudah tersedia sejak awal**. Skema lama memiliki 91 indeks pada tabel modul SES dan 14 *view*. Persoalannya bukan ketiadaan, melainkan pemakaian: sebagian halaman masih membaca tabel secara langsung, sebagian indeks tidak menutup kolom yang benar-benar dipakai menyaring, dan aturan yang sama ditulis ulang di beberapa tempat pada kode program. Tinjauan sistematis mengenai perancangan dan penyetelan skema menegaskan bahwa pemilihan indeks hanya bermakna apabila rancangan skema dan pola kuerinya sudah tepat [@mozaffari2024].

#### c. Surel pemberitahuan yang terkirim kembar

Administrator menerima dua surel untuk satu kejadian yang sama. Gambar 4.2 memperlihatkan kotak masuk administrator pada 5 November 2026: puluhan surel kesalahan tak tertangani (*unhandled exception*) berderet, termasuk sepasang surel "Application started" yang terkirim pada menit yang sama.

![](gambar/email-sebelum.jpg#11)

Gambar 4.2. Kotak masuk administrator dibanjiri surel sebelum perbaikan

Penelusuran menemukan dua sebab yang berdiri sendiri. Pertama, aplikasi sisi intranet dan sisi internet sama-sama menjalankan penjadwal bawaan *platform* di atas satu tabel antrean surel yang sama, sehingga satu baris antrean diambil dan dikirim dua kali — sepasang surel "Application started" pada Gambar 4.2 adalah bukti langsung bahwa kedua sisi aplikasi aktif mengirim serentak. Kedua, kolom isi surel menyimpan hasil render visual yang memuat gambar, sebagaimana Gambar 4.3, sehingga pengiriman berukuran besar dan kerap berhenti karena kehabisan waktu.

![](gambar/email-body-sebelum.png#11)

Gambar 4.3. Isi surel tersimpan sebagai render visual berat sebelum perbaikan

#### d. Muatan halaman dan waktu tanggap awal

Audit performa menunjukkan bahwa kelambatan tidak hanya berasal dari kueri basis data, melainkan juga dari pengiriman aset statis tanpa *cache* peramban. Pada kondisi awal, halaman `/request/new` membutuhkan waktu muat 9,3 detik (TTFB 9.332 ms), fitur pergantian pengguna `/switchuser` memakan 3 sampai 5 detik, halaman pembayaran `/payment` memakan 2,6 detik dengan 86 kueri, sedangkan `/scheduling/queue` dan `/dashboard` masing-masing memakan 1,3 detik. Setiap halaman juga mengirimkan muatan (*payload*) sebesar 2,93 MB (2.931.369 bita), dengan penyumbang terbesar berupa logo *sidebar* (`ptb_logo_reverse_ori.png`) berdimensi 9092 × 7646 piksel (sekitar 1 MB) yang dikirim ulang pada setiap perpindahan halaman karena belum memakai *header* `Cache-Control`.

#### e. Kebutuhan pengguna: SOP pemeriksaan izin barang masuk

Selain observasi dan diskusi dengan Pembimbing Lapangan, dokumen "Diagram Alir Permohonan Ijin Masuk dan Keluar Barang" dari bagian Security dipakai sebagai kebutuhan pengguna untuk modul Izin Barang Masuk. Diagram alirnya diperlihatkan Gambar 4.4.

![](gambar/imb-sop-vendor.png#14)

Gambar 4.4. SOP pemeriksaan permohonan izin masuk dan keluar barang

Alurnya dimulai dari permohonan yang ditandatangani pimpinan perusahaan rekanan (vendor), diteruskan sebagai disposisi persetujuan Manager Security, lalu diperiksa Administrasi Security: kelengkapan berkas lebih dulu, baru kelaikan kendaraan. Berkas atau kendaraan yang tidak lolos dikembalikan ke vendor untuk dilengkapi, dan kendaraan yang lolos diteruskan ke posko untuk *security checking* dan pencatatan tamu (*visitor*). Mutu baku SOP menetapkan 1 hari untuk dokumen permohonan, 1 hari untuk persetujuan, masing-masing 1 jam untuk pengecekan berkas dan inspeksi kendaraan, serta 15 menit untuk pengambilan di posko. Alur ini melengkapi, bukan menggantikan, alur lima meja pada Gambar 4.1: Gambar 4.1 menguraikan jalur dari sisi departemen pemohon, termasuk tinjauan Procurement dan Warehouse yang khusus berlaku bagi pengadaan berkategori *Purchase Order*/*Cash Advance* (Subbab 4.2.8c), sedangkan SOP ini menguraikan gerbang terakhir di sisi Security yang berlaku bagi seluruh kategori izin.

Dokumen itu juga memuat tujuh butir pemeriksaan yang wajib dipenuhi vendor sebelum kendaraan diizinkan masuk. Tabel 4.3 membandingkan ketujuh butir tersebut dengan penerapannya pada modul Izin Barang Masuk.

Tabel 4.3. Kesesuaian butir pemeriksaan SOP dengan modul Izin Barang Masuk

| **No** | **Butir pemeriksaan SOP** | **Penerapan pada modul Izin Barang Masuk** |
|----|------------------------|------------------------------------------|
| 1 | Memo permohonan izin masuk dan KWS (ditandatangani Direktur/perwakilan) | Diunggah sebagai berkas pendukung pengajuan |
| 2 | Surat informasi pengiriman barang (ditandatangani Direktur) | Diunggah sebagai berkas pendukung pengajuan |
| 3 | Salinan PO (*price*/*unprice*) dan salinan DO asli | Dicocokkan ke data induk PO dan DO, diverifikasi lewat butir periksa dokumen DOC2 |
| 4 | Salinan STNK, SIM, dan buku KIR kendaraan | Diverifikasi pada data induk pengemudi dan kendaraan, butir periksa dokumen DOC3 |
| 5 | Pengemudi bersepatu, bercelana panjang, berbaju berkerah atau *coverall* | Belum ada pada daftar periksa baku; dapat ditambahkan Security sendiri lewat Gambar 4.39 |
| 6 | APAR, segitiga pengaman, dan kotak P3K | APAR tercakup butir TRF5; segitiga dan P3K belum ada pada daftar periksa baku |
| 7 | Kendaraan laik jalan: rem, lampu, sabuk, ban, dan ban cadangan | Rem, lampu, dan ban tercakup butir TRF1 sampai TRF3; sabuk dan ban cadangan belum ada pada daftar periksa baku |

Butir 5 sampai 7 belum tersedia pada data awal daftar periksa (`TRF1`–`TRF9`, `DOC1`–`DOC3`), tetapi halaman Pengaturan Daftar Periksa Inspeksi memang dirancang agar Security dapat menambah butir periksa sendiri tanpa mengubah kode program, sehingga kesenjangan ini dicatat sebagai temuan kebutuhan yang dapat ditindaklanjuti tanpa pekerjaan pengembangan (Subbab 4.2.9).

### 4.2.2 Perancangan Sistem

Rancangan akhir sistem didokumentasikan dalam satu berkas diagram yang memuat arsitektur, DFD level 0 sampai 2, *use case diagram*, *flow of document*, diagram status, dan ERD. Diagram pokok modul Badge dan Izin Barang Masuk disajikan pada subbab ini, sedangkan diagram modul lain dimuat pada Lampiran 6.

#### a. Arsitektur aplikasi

Gambar 4.5 memperlihatkan susunan sistem. Pengguna kantor mengakses aplikasi intranet, vendor mengakses portal pada aplikasi internet, dan petugas gerbang memakai aplikasi Android yang berkomunikasi dengan aplikasi internet. Kedua aplikasi web membaca lewat *view* dan menulis lewat *package* pada satu basis data Oracle.

![](gambar/arsitektur.png)

Gambar 4.5. Arsitektur aplikasi Security Suite

#### b. Proses bisnis dalam notasi BPMN

Keempat modul Security Suite dilayani satu alur yang sama; yang membedakannya hanya dua gerbang keputusan. Alur tersebut dimodelkan memakai BPMN, notasi baku pemodelan proses bisnis yang penerapannya pada analisis proses bisnis sebuah usaha jasa diuraikan Aziz dkk. [@aziz2025]. Hasilnya diperlihatkan Gambar 4.6.

![](gambar/dg-bpmn-proses.png)

Gambar 4.6. Proses bisnis Security Suite dalam notasi BPMN

Pemohon mengisi formulir dan mengirim pengajuan. Gerbang pertama memeriksa apakah jenis pengajuan memerlukan persetujuan; Perizinan Rumah tidak memerlukannya sehingga laporannya langsung aktif. Gerbang kedua memeriksa apakah jenis pengajuan berbayar; yang berbayar melewati verifikasi bukti bayar oleh kasir. Ujung alurnya berupa proses di Pos Badge, serah terima stiker, atau pemindaian kode QR di gerbang untuk Izin Barang Masuk. Rute persetujuan tiap jenis pengajuan disimpan sebagai konfigurasi, bukan ditulis di dalam kode.

#### c. Data Flow Diagram

Diagram konteks pada Gambar 4.7 memperlihatkan Security Suite sebagai satu proses dengan sepuluh entitas luar: pemohon, vendor, penyetuju, petugas Security, petugas gerbang, administrator, peladen LDAP, sistem kepegawaian dan kontrak, peladen surel, dan aplikasi BIMA.

![](gambar/dfd-0.png)

Gambar 4.7. DFD level 0 (diagram konteks)

Level 1 memecah sistem menjadi tujuh proses: autentikasi dan konfigurasi, pengajuan Badge, pengajuan Stiker, pengajuan Izin Barang Masuk, pemeriksaan gerbang, perizinan rumah kosong, serta persetujuan, pembayaran, notifikasi, dan pemantauan. Gambarnya dibagi menjadi tiga agar terbaca, yaitu Gambar 4.8 sampai 4.10.

![](gambar/dfd-1a.png)

Gambar 4.8. DFD level 1 proses 1.0 sampai 3.0

![](gambar/dfd-1b.png)

Gambar 4.9. DFD level 1 proses 4.0 dan 5.0

![](gambar/dfd-1c.png)

Gambar 4.10. DFD level 1 proses 6.0 dan 7.0

Level 2 untuk modul pokok laporan ini diperlihatkan pada Gambar 4.11 sampai 4.13. Proses Badge terdiri atas penyusunan pengajuan, penerimaan unggahan vendor lewat tautan, perbaikan dan pengajuan ulang pekerja, pemeriksaan berkas dan *screening*, serta pencetakan dan serah terima badge.

![](gambar/dfd-2-p2.png)

Gambar 4.11. DFD level 2 proses 2.0 Pengajuan dan Pemrosesan Badge

Pengajuan Izin Barang Masuk dimulai dari pendaftaran pengemudi dan kendaraan, verifikasi data tersebut, penyusunan izin, validasi dan pengiriman, sampai pemantauan dan penutupan izin.

![](gambar/dfd-2-p4.png)

Gambar 4.12. DFD level 2 proses 4.0 Pengajuan Izin Barang Masuk dan Data Vendor

Pemeriksaan gerbang meliputi pemindaian kode QR, inspeksi *Traffic*, pencatatan *check-in*, penolakan, dan *check-out*, keputusan Perwira, serta sinkronisasi tindakan yang dibuat saat jaringan terputus.

![](gambar/dfd-2-p5.png)

Gambar 4.13. DFD level 2 proses 5.0 Pemeriksaan Gerbang

#### d. Use case diagram

Gambar 4.14 memetakan persona pengguna terhadap modul. Satu orang dapat memegang lebih dari satu peran; hak tiap peran ditentukan oleh konfigurasi hak akses per halaman.

![](gambar/uc-0.png)

Gambar 4.14. Use case diagram ikhtisar persona dan modul

Fitur modul Badge dibagi menurut aktornya pada Gambar 4.15. Vendor tanpa akun hanya memakai tautan unggah, sedangkan petugas Security memeriksa berkas, menjadwalkan *screening*, mencetak, dan menyerahkan badge.

![](gambar/uc-badge.png)

Gambar 4.15. Use case diagram modul Badge

Modul Izin Barang Masuk memiliki dua kelompok *use case*, yaitu pengajuan beserta data induk pada Gambar 4.16 dan pemeriksaan di gerbang pada Gambar 4.17.

![](gambar/uc-imb.png)

Gambar 4.16. Use case diagram pengajuan Izin Barang Masuk

![](gambar/uc-gerbang.png)

Gambar 4.17. Use case diagram pemeriksaan gerbang

#### e. Flow of document

Bagan alir dokumen memperlihatkan perpindahan dokumen antarbagian. Alur Badge pada Gambar 4.18 berjalan dari formulir pengajuan, unggahan vendor bila jenisnya memerlukan, persetujuan per pekerja, pembayaran, pemeriksaan di Pos, sampai badge diserahkan.

![](gambar/fod-badge.png)

Gambar 4.18. Flow of document modul Badge

Alur izin barang masuk pada Gambar 4.19 mensyaratkan data pengemudi dan kendaraan terverifikasi lebih dulu. Izin yang disetujui sampai langkah terakhir menerbitkan surat izin PDF berkode QR.

![](gambar/fod-imb.png)

Gambar 4.19. Flow of document pengajuan Izin Barang Masuk

Surat izin tersebut dibawa ke gerbang. Jenis izin yang mewajibkan inspeksi diperiksa petugas *Traffic*, lalu pos jaga mencocokkan izin, barang, dan identitas sebelum mencatat *check-in*. Kendaraan yang gagal diputuskan Perwira jaga, sebagaimana Gambar 4.20.

![](gambar/fod-gerbang.png)

Gambar 4.20. Flow of document pemeriksaan gerbang

Persetujuan dan pembayaran dipakai bersama oleh seluruh modul. Gambar 4.21 memperlihatkan bahwa rute disalin dari konfigurasi saat pengajuan dikirim, langkah yang tidak relevan dilewati, dan surel dikirim kepada penyetuju maupun pemohon.

![](gambar/fod-approval.png)

Gambar 4.21. Flow of document persetujuan dan pembayaran

#### f. Siklus status

Status setiap pengajuan diatur *package*, bukan oleh halaman. Badge dan Stiker memutuskan persetujuan per unit (pekerja atau kendaraan), sehingga status pengajuan merupakan gabungan status unitnya. Izin Barang Masuk memakai satu rantai persetujuan, sebagaimana Gambar 4.22.

![](gambar/status.png)

Gambar 4.22. Diagram status pengajuan

#### g. Entity Relationship Diagram

Skema akhir periode terdiri atas 39 tabel modul dengan 518 kolom dan 64 relasi kunci asing, di luar 16 tabel pustaka *platform* dan tabel arsip. Pembagiannya disajikan pada Tabel 4.4. Gambar ERD pada subbab ini hanya menampilkan kolom kunci agar terbaca, sedangkan ERD dengan seluruh atribut dan tipe datanya dimuat pada Lampiran 6.

Tabel 4.4. Pembagian 39 tabel modul pada akhir periode

| **Kelompok** | **Jumlah** | **Isi** |
|------------------|------------|---------------------------------------------------------|
| Bersama | 6 | Jenis pengajuan, rute, dokumen wajib, riwayat unit, atribut tambahan pengguna |
| Badge | 5 | Pengajuan, pekerja, dokumen pekerja, jejak persetujuan, data induk pekerja |
| Stiker Kendaraan | 4 | Pengajuan, kendaraan, dokumen kendaraan, jejak persetujuan |
| Izin Barang Masuk | 5 | Kepala izin, barang, pengemudi, kendaraan, jejak persetujuan |
| Gerbang | 4 | Log kejadian, butir inspeksi, sesi tugas, perangkat pos |
| Vendor dan PO | 10 | Vendor, pengemudi, kendaraan, perubahan dan perpanjangannya, PO dan surat jalan |
| Perizinan Rumah | 5 | Data rumah, laporan, daftar periksa, kontak |

Tabel bersama pada Gambar 4.23 menyimpan konfigurasi yang dipakai seluruh modul, sehingga menambah satu langkah persetujuan cukup dilakukan lewat halaman admin.

![](gambar/erd-bersama-kunci.png)

Gambar 4.23. ERD tabel bersama

Gambar 4.24 memperlihatkan ERD Badge. Satu pengajuan memiliki banyak pekerja, tiap pekerja memiliki dokumennya sendiri, dan persetujuan dicatat pada satu tabel jejak.

![](gambar/erd-badge-kunci.png#putar)

Gambar 4.24. ERD modul Badge

ERD pengajuan Izin Barang Masuk pada Gambar 4.25 menghubungkan satu kepala izin dengan banyak barang, pengemudi, dan kendaraan.

![](gambar/erd-imb-kunci.png)

Gambar 4.25. ERD pengajuan Izin Barang Masuk

Data induk vendor, pengemudi, kendaraan, dan dokumen pengadaan diperlihatkan pada Gambar 4.26. Perubahan data pengemudi dan kendaraan disimpan terpisah sampai diverifikasi, sehingga izin yang sedang berjalan tetap membaca data lama.

![](gambar/erd-master-kunci.png#putar)

Gambar 4.26. ERD data induk vendor, pengemudi, kendaraan, dan PO

Pencatatan gerbang pada Gambar 4.27 menyimpan setiap kejadian beserta butir inspeksinya. Perangkat petugas terikat pada satu pos melalui tabel perangkat pos.

![](gambar/erd-gerbang-kunci.png)

Gambar 4.27. ERD gerbang dan perangkat pos

### 4.2.3 Implementasi Basis Data

Skema dirancang ulang secara bertahap melalui rilis bernomor mengikuti praktik evolusi skema yang terdokumentasi [@chillon2024], dengan normalisasi sebagai dasar penyederhanaan [@singh2026]. Sebelas tabel mesin persetujuan digantikan satu tabel jejak per modul dengan rute berbasis **posisi**, sehingga rotasi jabatan tidak lagi membuat data usang. Fitur yang ditambahkan sesudah perombakan, yaitu data PO dan surat jalan, perubahan data induk, serta perangkat gerbang, menaikkan jumlah tabel dari 29 menjadi 39. Perubahannya dirangkum pada Tabel 4.5.

Tabel 4.5. Perubahan objek basis data modul SES

| **Objek** | **Skema lama** | **Pascaperombakan (261127)** | **Akhir periode (261214)** |
|----------------------------------|-----------|---------------|---------------|
| Tabel modul | 52 | 29 | 39 |
| Indeks di luar indeks *constraint* | 91 | 60 | 66 |
| *View* presentasi (`SES_V_*`) | 14 | 49 | 64 |
| *Package* PL/SQL modul yang dipakai aplikasi | 0 | 7 | 8 |

Seluruh pembacaan tampilan diarahkan melewati *view*, satu *view* untuk satu kebutuhan halaman. Seluruh penulisan data melewati *package* PL/SQL, sehingga aturan yang sama berlaku bagi web kantor, portal vendor, dan aplikasi gerbang. Peran tiap *package* disajikan pada Tabel 4.6.

Tabel 4.6. *Package* PL/SQL modul beserta jumlah subprogram publiknya

| **Package** | **Jumlah** | **Tanggung jawab** |
|----------------------------------|------------|------------------------------------------|
| PKG_APPROVAL | 26 | Rute, keputusan persetujuan, pembayaran, antrean surel |
| PKG_BADGE | 34 | Pengajuan badge, unggahan vendor, *screening*, cetak, serah terima |
| PKG_STICKER | 17 | Pengajuan stiker, dokumen kendaraan, jadwal serah terima |
| PKG_IMB | 53 | Pengajuan izin, data vendor, pengemudi, kendaraan, gerbang, perangkat pos |
| PKG_HOUSE | 14 | Laporan rumah kosong dan katalog rumah |
| PKG_REQ_TYPE | 10 | Konfigurasi jenis pengajuan |
| PKG_WORKER | 2 | Data induk pekerja |
| PKG_SES_BIMA_APPROVAL | 4 | Integrasi persetujuan dengan aplikasi BIMA |

Setiap rilis basis data dikemas dalam satu folder `sql/production/<nomor>` yang memuat pemeriksaan awal, skrip pemasangan, skrip pembatalan, dan verifikasi. Modul Program 4.1 memperlihatkan potongan rilis 261214, yaitu prosedur pelepasan ikatan perangkat pos beserta penolakan bila ikatan sudah dilepas.

```
CREATE OR REPLACE VIEW SES_V_GATE_DEVICE AS
SELECT d.DEVICE_ID, d.DEVICE_UID, d.POST_CODE,
       p.CAT_LABEL AS POST_NAME, p.CAT_OTHER1 AS POST_KIND,
       d.LABEL, d.ACTIVE_FLAG, d.LAST_SEEN_DATE,
       d.UPDATED_BY, d.UPDATED_DATE
  FROM MST_GATE_DEVICE d
  LEFT JOIN APP_CAT p ON p.CAT_TYPE = 'GATE_POST'
                     AND p.CAT_VALUE = d.POST_CODE;

PROCEDURE release_device(p_device_id IN NUMBER,
                         p_actor IN VARCHAR2) IS
BEGIN
    UPDATE MST_GATE_DEVICE
       SET ACTIVE_FLAG = 'N', UPDATED_BY = p_actor,
           UPDATED_DATE = SYSTIMESTAMP
     WHERE DEVICE_ID = p_device_id AND ACTIVE_FLAG = 'Y';
    IF SQL%ROWCOUNT = 0 THEN
        PKG_APPROVAL.fail(-20004,
  'Perangkat tidak ditemukan atau ikatannya sudah dilepas.');
    END IF;
END;
```

Modul Program 4.1. *View* dan prosedur perangkat pos pada rilis 261214

Rilis sampai 261213 sudah dipasang pada lingkungan pengembangan lokal dan lingkungan pengembangan perusahaan, sedangkan rilis 261214 baru terpasang pada lingkungan lokal. Seluruh rilis belum dijalankan pada basis data produksi.

### 4.2.4 Implementasi Aplikasi Web

Aplikasi web ditulis dengan Spring Boot dan Thymeleaf. Lapisan *service* dibuat tipis karena aturan bisnisnya berada pada *package*. Satu kelas, `PkgCaller`, menjadi satu-satunya jalan tulis ke basis data dan menerjemahkan penolakan *package* menjadi pesan yang ditangani halaman, sebagaimana Modul Program 4.2.

```
/** Panggil prosedur: proc("PKG_BADGE.cancel", id, user). */
public void proc(String name, Object... args) {
    run("{call " + name + "(" + marks(args.length) + ")}",
        Types.NULL, args);
    kickMail(name);
}

static RuntimeException translate(DataAccessException e) {
    Throwable t = e;
    while (t != null) {
        Matcher m = RULE.matcher(
                String.valueOf(t.getMessage()));
        if (m.find()) {
            String msg = m.group(2).trim();
            switch (m.group(1)) {
              case "20003":
                return new AccessDeniedException(msg);
              case "20004":
                return new IllegalStateException(msg);
              default:
                return new IllegalArgumentException(msg);
            }
        }
        t = t.getCause();
    }
    return e;
}
```

Modul Program 4.2. Jalur tulis ke basis data pada kelas PkgCaller

#### a. Modul Badge

Daftar pengajuan Badge pada Gambar 4.28 menampilkan status tiap pengajuan beserta tindakan yang diperlukan, sedangkan Gambar 4.29 memperlihatkan tampilan administrator yang melihat seluruh pengajuan lintas pemohon. Pengisian pengajuan dilakukan bertahap melalui formulir pada Gambar 4.30.

![](gambar/badge-daftar.png)

Gambar 4.28. Daftar pengajuan Badge

![](gambar/badge-semua.png)

Gambar 4.29. Daftar seluruh pengajuan Badge pada tampilan administrator

![](gambar/badge-form-1.png#10)

Gambar 4.30. Formulir pengajuan Badge langkah pertama

Persetujuan diputuskan per pekerja, sehingga satu pekerja yang ditolak tidak menahan pekerja lain. Rincian pekerja diperlihatkan pada Gambar 4.31, sedangkan antrean petugas Pos untuk pemeriksaan *screening* pada Gambar 4.32.

![](gambar/badge-detail-pekerja.png#12)

Gambar 4.31. Detail pekerja pada satu pengajuan Badge

![](gambar/pos-2.png)

Gambar 4.32. Antrean Pos Screening

Vendor yang tidak memiliki akun mengunggah dokumen pekerja dan bukti bayar lewat tautan bertoken yang dikirim melalui surel. Halaman tersebut diperlihatkan pada Gambar 4.33.

![](gambar/vendor-unggah.png#11)

Gambar 4.33. Halaman unggah dokumen vendor

#### b. Modul Izin Barang Masuk pada portal vendor

Vendor masuk melalui portal, mengelola pengemudi dan kendaraannya, lalu menyusun izin berkategori *Purchase Order*, *Cash Advance*, atau PNK. Dasbor portal dan formulir draf diperlihatkan pada Gambar 4.34 dan 4.35.

![](gambar/vendor-dashboard.png)

Gambar 4.34. Dasbor portal vendor

![](gambar/vendor-draf.png#11)

Gambar 4.35. Formulir draf izin pada portal vendor

#### c. Modul Izin Barang Masuk pada aplikasi intranet

Pemohon di lingkungan kantor menyusun izin lewat formulir yang alurnya sama dengan portal vendor dan melihat seluruh izin miliknya pada Gambar 4.36. Detail izin yang sudah disetujui menyediakan surat izin dan kode QR seperti Gambar 4.37 dan 4.38.

![](gambar/imb-saya.png)

Gambar 4.36. Daftar izin barang masuk milik pemohon

![](gambar/imb-detail.png#12)

Gambar 4.37. Detail izin barang masuk

![](gambar/imb-qr.png)

Gambar 4.38. Kode QR izin yang sudah disetujui

Petugas Security mengatur butir inspeksi *Traffic* dari halaman pada Gambar 4.39. Administrator memindahkan atau melepas ikatan perangkat pos dari halaman pada Gambar 4.40, yang sebelumnya hanya dapat dilakukan dengan mengubah basis data.

![](gambar/imb-checklist.png)

Gambar 4.39. Pengaturan daftar periksa inspeksi

![](gambar/imb-perangkat.png)

Gambar 4.40. Halaman Perangkat Pos

Modul Program 4.3 memperlihatkan pengendali halaman tersebut. Hak aksesnya dibatasi pada administrator, sehingga petugas gerbang tidak dapat melepas ikatan perangkatnya sendiri.

```
private static final String ADMIN_SAJA =
        "hasAnyRole('ADMIN', 'SYSADM')";

@PostMapping("/devices/release")
@PreAuthorize(ADMIN_SAJA)
public String releaseDevice(@RequestParam Long id,
                            RedirectAttributes ra) {
    ImbControllerSupport.run(ra, "Ikatan perangkat dilepas. "
            + "Pemilihan lokasi berikutnya di perangkat "
            + "akan mengikatnya lagi.",
            () -> svc.releaseDevice(me(), id));
    return "redirect:/imb/devices";
}
```

Modul Program 4.3. Pengendali pelepasan ikatan perangkat pos

#### d. Data induk vendor, pengemudi, dan kendaraan

Modul Izin Barang Masuk menuntut data pengemudi dan kendaraan yang terverifikasi, sehingga diperlukan halaman administrasi data induk tersendiri. Gambar 4.41 memperlihatkan data induk vendor dan PO/DO, Gambar 4.42 data pengemudi, dan Gambar 4.43 data kendaraan. Perubahan yang diajukan pemohon pada data pengemudi dan kendaraan disimpan terpisah sampai diverifikasi administrator, sehingga izin yang sedang berjalan tetap membaca data lama (lihat Gambar 4.26 pada Subbab 4.2.2g).

![](gambar/imb-vendor-master.png)

Gambar 4.41. Administrasi data induk vendor

![](gambar/imb-pengemudi.png)

Gambar 4.42. Administrasi data induk pengemudi

![](gambar/imb-kendaraan.png)

Gambar 4.43. Administrasi data induk kendaraan

#### e. Persetujuan dan pembayaran

Penyetuju melihat seluruh pengajuan yang menunggu keputusannya pada satu kotak masuk (Gambar 4.44). Detail persetujuan disesuaikan per modul: Gambar 4.45 memperlihatkan detail persetujuan Stiker Kendaraan dan Gambar 4.46 detail persetujuan Izin Barang Masuk. Kasir memverifikasi bukti pembayaran Badge dan Stiker pada Gambar 4.47.

![](gambar/approval-inbox.png)

Gambar 4.44. Kotak masuk persetujuan

![](gambar/approval-stiker.png#11)

Gambar 4.45. Detail persetujuan Stiker Kendaraan

![](gambar/approval-imb.png#11)

Gambar 4.46. Detail persetujuan Izin Barang Masuk

![](gambar/bayar-verifikasi.png)

Gambar 4.47. Antrean verifikasi pembayaran

### 4.2.5 Implementasi Aplikasi Gerbang

Aplikasi gerbang dipakai petugas *Traffic*, petugas pos jaga, Perwira jaga, dan penyetuju. Petugas masuk dengan akun LDAP seksi Security, lalu memilih lokasi perangkat satu kali (Gambar 4.48). Beranda pos dan hasil pencarian izin diperlihatkan pada Gambar 4.49; izin dapat dicari dengan memindai kode QR atau mengetik nomor izin.

![](gambar/hp-login.png+hp-pilih-pos.png#5.4)

Gambar 4.48. Login petugas dan pemilihan lokasi perangkat

![](gambar/hp-beranda-pos.png+hp-detail.png#5.4)

Gambar 4.49. Beranda pos dan detail izin pada aplikasi gerbang

Petugas *Traffic* mengisi dua belas butir inspeksi yang meliputi kendaraan, muatan, dan dokumen, disertai foto pada butir tertentu. Kendaraan yang lolos diperiksa pos jaga: identitas pengemudi, kesesuaian dokumen, pengambilan sampel barang, serta nomor *badge* tamu (Gambar 4.50).

![](gambar/hp-inspeksi.png+hp-checkin-lengkap.png#5.4)

Gambar 4.50. Inspeksi *Traffic* dan pemeriksaan *check-in*

Hasil *check-in* dan *check-out* diperlihatkan pada Gambar 4.51. Tindakan yang dibuat saat jaringan terputus disimpan pada perangkat dan dikirim ulang ketika sambungan kembali, dengan pengenal tindakan agar tidak tercatat dua kali; Gambar 4.52 memperlihatkan layar aktivitas ketika aplikasi sedang luring (*offline*), dengan satu tindakan yang masih menunggu sinkronisasi. Riwayat aktivitas serta antrean keputusan Perwira diperlihatkan pada Gambar 4.53.

![](gambar/hp-hasil-checkin.png+hp-hasil-checkout.png#5.4)

Gambar 4.51. Hasil *check-in* dan *check-out*

![](gambar/hp-offline-antrean.png#5)

Gambar 4.52. Layar Aktivitas saat aplikasi luring, dengan satu tindakan menunggu sinkronisasi

![](gambar/hp-aktivitas.png+hp-keputusan.png#5.4)

Gambar 4.53. Aktivitas gerbang dan antrean keputusan

Pengujian pada perangkat sungguhan menemukan bahwa tombol *check-out* pada detail izin membuka layar "Catatan log tidak ditemukan". Penyebabnya, daftar lokal hasil pemindaian memakai nomor buatan, sedangkan layar *check-out* mencari nomor kejadian dari peladen. Perbaikannya diperlihatkan pada Modul Program 4.4.

```
// Id dan pengemudi dari kejadian check-in server:
// layar check-out mencari log memakai lastInLogId.
final c = dto.clearances
    .where((x) => x.vehicleItemId == v.vehicleItemId
        && x.insideNow)
    .toList();
final inside = c.isEmpty ? null : c.first;
_activityLogs.add(GateActivityLog(
  id: inside?.lastInLogId ?? _syntheticId--,
  // ...
  driverId: inside?.driverItemId
      ?? (dto.drivers.isNotEmpty
          ? dto.drivers.first.driverItemId : ''),
```

Modul Program 4.4. Perbaikan nomor log pada layar *check-out*

### 4.2.6 Perbaikan Surel, Muatan Halaman, dan Waktu Tanggap

Dua sebab surel kembar diperbaiki terpisah. Penjadwal bawaan *platform* dikecualikan pada sisi internet dan pengiriman surel di sana dimatikan lewat konfigurasi, sehingga hanya sisi intranet yang menjalankan penjadwal dan mengirim surel. Kolom isi surel di tabel antrean tidak lagi menyimpan hasil render bergambar berat melainkan potongan HTML ringan sebagaimana Gambar 4.54, dan batas waktu pengiriman dipatok sepuluh detik agar satu surel yang macet tidak menahan antreannya.

![](gambar/email-body-setelah.png#11)

Gambar 4.54. Isi surel berupa HTML ringan setelah perbaikan

Gambar 4.55 memperlihatkan hasilnya: kotak masuk penyetuju kini menerima satu surel persetujuan per kejadian, termasuk untuk pengajuan Izin Barang Masuk yang sebelumnya belum ada.

![](gambar/email-setelah-perbaikan.png#11)

Gambar 4.55. Satu surel persetujuan per kejadian setelah perbaikan

Keluhan performa ditangani melalui optimasi aset statis dan lapisan pembacaan. Logo *sidebar* berdimensi 9092 × 7646 piksel dioptimalkan menjadi 256 × 215 piksel (19,7 KB) dan dipasangi *cache* peramban satu tahun (`Cache-Control: max-age=31536000`) beserta validasi ETag, sehingga muatan per halaman turun dari 2,93 MB menjadi 495 KB (turun 83,1 persen). Indeks diisi pada kolom yang benar-benar dipakai dan seluruh pembacaan diarahkan lewat *view*, sehingga halaman pembayaran turun dari 2,6 detik (86 kueri) menjadi 0,6 detik (13 kueri). Rekapitulasinya disajikan pada Tabel 4.15.

### 4.2.7 Pengujian

Subbab ini memuat verifikasi atas pekerjaan perancangan dan implementasi, yaitu rencana pengujian, skema dan lingkungannya, perkakas yang dipakai, serta hasilnya.

#### a. Perencanaan pengujian

Ruang lingkup pengujian mencakup seluruh modul yang berbagi satu basis data, yaitu Badge, Stiker, Izin Barang Masuk, dan Perizinan Rumah, ditambah autentikasi, navigasi, administrasi jenis pengajuan, persetujuan, pembayaran, dan berkas. Badge dan Izin Barang Masuk diuji paling dalam. Pengujian dijalankan untuk tiap peran secara terpisah, karena cacat kewenangan hanya muncul bila diuji dari sudut peran yang bersangkutan (Tabel 4.7).

Tabel 4.7. Peran pengguna yang diuji beserta sasaran pemeriksaannya

| **Peran** | **Sasaran pemeriksaan** |
|--------------------|------------------------------------------------------------------|
| Pemohon | Pembuatan pengajuan, pengisian pekerja dan dokumen, pengiriman, perbaikan setelah ditolak |
| Atasan dan manager | Kotak masuk persetujuan, keputusan setuju, tolak, dan kembalikan |
| Petugas Pos | Pemeriksaan berkas, *screening*, pencetakan nomor badge, penyerahan |
| Kasir | Antrean verifikasi pembayaran, penerimaan dan penolakan bukti bayar |
| Vendor | Portal vendor, pendaftaran pengemudi dan kendaraan, unggah dokumen lewat tautan |
| Petugas gerbang | Inspeksi *Traffic*, *check-in*, *check-out*, keputusan Perwira |
| Administrator | Konfigurasi jenis pengajuan, rute persetujuan, pengguna, perangkat pos |
| Peninjau | Akses hanya lihat, dipakai menguji batas kewenangan |

Sebuah skenario dinyatakan lolos apabila langkahnya dapat diselesaikan sampai tuntas, status yang tampil sesuai keadaan sebenarnya, dan tidak ada kesalahan yang muncul kepada pengguna. Skenario yang gagal dicatat sebagai temuan, bukan diulang sampai berhasil. Tingkat keparahan temuan ditetapkan sebagaimana Tabel 4.8.

Tabel 4.8. Tingkat keparahan temuan dan artinya

| **Tingkat** | **Arti** |
|----------------|--------------------------------------------------------------|
| *Critical* | Data rusak, keamanan fatal, atau alur utama mati |
| *High* | Fitur utama gagal, atau akses diperoleh pihak yang tidak berhak |
| *Medium* | Fitur sekunder gagal, atau pengalaman pemakaian terhambat |
| *Low* | Cacat kosmetik atau persoalan lingkungan |

#### b. Skema dan lingkungan pengujian

Skema pengujian bertingkat mengikuti Subbab 3.1.7, dengan tambahan pengujian statik di bawahnya, sebagaimana Tabel 4.9.

Tabel 4.9. Skema dan lingkungan pengujian

| **Tingkat** | **Yang diperiksa** | **Dijalankan dengan** |
|--------------|----------------------------------------|------------------------------------|
| Statik | Aturan arsitektur pada kode sumber | Uji arsitektur saat *build* |
| Unit | Kelas dan komponen secara terpisah | JUnit melalui Maven, uji Flutter |
| Unit basis data | Prosedur dan fungsi *package* | Skrip uji PL/SQL |
| Integrasi | Alur lengkap sampai basis data | JUnit pada Oracle XE, skrip HTTP |
| Sistem | Antarmuka sebagaimana dipakai pengguna | Playwright, perangkat Android |
| Dinamis | Waktu tanggap dan akses bersamaan | Alat ukur peramban, reproduksi |

Seluruh pengujian dijalankan pada lingkungan lokal: Oracle XE 21c, aplikasi intranet dan internet dengan profil `xe`, peramban Chrome yang dikendalikan Playwright, dan perangkat Android yang disambungkan ke komputer.

#### c. Perkakas pengujian

Playwright dipakai mengendalikan peramban dari program sehingga langkah pengujian dapat diulang persis: konteks peramban disiapkan dengan ukuran layar tetap, autentikasi memakai akun sesuai peran, langkah skenario dijalankan, hasilnya diperiksa lewat isi halaman, dan tangkapan layar disimpan sebagai bukti. Modul Program 4.5 memperlihatkan pembacaan metrik *Largest Contentful Paint* pada pengujian dinamis. Metrik ini hanya dapat dibaca melalui `PerformanceObserver` dengan opsi `buffered: true`.

```
() => new Promise(resolve => {
  let lcp = null;
  try {
    new PerformanceObserver(list => {
      const es = list.getEntries();
      if (es.length) lcp = es[es.length - 1].startTime;
    }).observe({ type: 'largest-contentful-paint',
                 buffered: true });
  } catch (e) { /* peramban lama tidak mendukung */ }
  setTimeout(() => {
    const nav =
      performance.getEntriesByType('navigation')[0] || {};
    resolve({ lcp: lcp, ttfb: nav.responseStart ?? null,
              load: nav.loadEventEnd ?? null });
  }, 700);
})
```

Modul Program 4.5. Pembacaan Largest Contentful Paint dari peramban

JUnit dijalankan bersama proses *build*, sehingga pengujian yang gagal menahan kode yang melanggar aturan. Aplikasi gerbang diuji dengan perintah uji Flutter dan dijalankan pada perangkat Android sungguhan yang lalu lintas jaringannya diarahkan ke aplikasi internet lokal.

#### d. Pengujian statik

Pengujian statik menegakkan aturan arsitektur tanpa menjalankan program, sebagaimana Tabel 4.10.

Tabel 4.10. Aturan arsitektur yang ditegakkan pengujian statik

| **Aturan** | **Akibat bila dilanggar** |
|---------------------------------------------------|--------------------------------------------------|
| Pembacaan tampilan hanya lewat *view*, tanpa kueri ke tabel dasar | Bentuk penggabungan dan dukungan indeks pada halaman tersebut tidak terjamin |
| Penulisan tabel modul tidak dilakukan dari Java, melainkan lewat *package* | Aturan bisnis terlewati |
| Aplikasi internet tidak memakai *cache* aplikasi | Data usang dapat tersaji pada portal vendor |
| Paginasi tidak memakai sintaks `OFFSET ... FETCH` | Kesalahan ORA-00933 pada produksi Oracle 11.2 |

Aturan terakhir berasal dari kesalahan yang benar-benar pernah terjadi di produksi. Pemeriksaannya berbasis pemindaian teks, sehingga pembacaan tabel dasar melalui pemetaan objek tanpa kueri harfiah tidak tertangkap.

#### e. Pengujian unit dan integrasi

Hasil pengujian pada akhir periode dan pada rilis sebelumnya disajikan pada Tabel 4.11.

Tabel 4.11. Hasil pengujian unit dan integrasi

| **Pengujian** | **Cakupan** | **Hasil** |
|-------------------------|-------------------------------------|---------------------------|
| JUnit aplikasi intranet (27 November, rilis 261214) | 122 uji pada 24 kelas, termasuk 51 uji integrasi pada Oracle XE | 122 lolos |
| JUnit aplikasi internet (27 November) | Arsitektur, login, hak peran, pos gerbang, verifikasi data | 38 lolos |
| Uji Flutter aplikasi gerbang (27 November) | Alur gerbang, antrean luring, penyimpanan lokal | 115 lolos, 1 dilewati |
| *Package* seluruh modul (rilis 261127) | Alur dan penolakan aturan | 46 dari 46 lolos |
| *Package* Badge per pekerja (rilis 261127) | Siklus unit pekerja | 41 dari 41 lolos |
| Integrasi HTTP (rilis 261113) | Badge 29, Stiker 33, Izin Barang Masuk 39, Rumah 23 | 124 dari 124 lolos |

Pada putaran 27 November satu uji intranet semula gagal karena belum mengikuti aturan bukti bayar pada unggahan vendor (rilis 261206). Uji tersebut disesuaikan, lalu seluruh uji lolos. Pengujian *package* memeriksa dua hal sekaligus, yaitu alur yang benar berhasil dan alur yang salah ditolak. Pemeriksaan jenis kedua justru lebih penting, karena aturan yang tidak menolak apa pun sama saja dengan tidak ada aturan. Pengujian integrasi HTTP diberi label rilis `261113` karena skripnya masih memeriksa siklus status sebelum persetujuan per unit diterapkan.

#### f. Pengujian sistem

Pengujian sistem dijalankan melalui antarmuka untuk tiap peran pada Tabel 4.7 dan menghasilkan temuan terbanyak. Pemeriksaan pemuatan menunjukkan 29 halaman dapat dimuat tanpa kesalahan, tetapi sejumlah temuan justru muncul pada halaman yang termuat dengan baik. Halaman baru Perangkat Pos diuji otomatis dengan empat skenario dan seluruhnya lolos. Contoh temuan disajikan pada Tabel 4.12.

Tabel 4.12. Contoh temuan pengujian sistem beserta tingkat keparahannya

| **Gejala yang ditemukan** | **Tingkat** | **Akar penyebab** |
|----------------------------------------|--------------|----------------------------------------|
| Jenis pengajuan yang sudah ada tertimpa ketika kode yang sama diisikan ulang | *High* | Penyimpanan tidak membedakan data baru dan data lama |
| Menu verifikasi pembayaran membuka halaman tidak ditemukan | *High* | Alamat menu berbeda dengan alamat pengendali |
| Laci pemeriksaan berkas tidak dapat digulir sehingga tombol simpan tidak terjangkau | *High* | Tinggi laci ditetapkan tetap |
| Dokumen yang ditolak petugas tidak dapat diunggah ulang | *High* | Tidak tersedia jalur unggah ulang pada status diproses |
| Halaman verifikasi keabsahan badge menampilkan kesalahan | *High* | Ekspresi bersyarat berantai pada berkas tampilan |
| Penyimpanan data pekerja gagal ketika dokumen diganti bersamaan | *Medium* | Kunci asing ke tabel berkas tidak berindeks |
| Kode status mentah tampil pada kotak masuk persetujuan | *Low* | Label status belum disertakan pada *view* |

#### g. Pengujian dinamis

Keluhan "halaman terasa lambat" diubah menjadi angka memakai *Largest Contentful Paint* (Subbab 3.1.9). Tiap halaman diukur tujuh kali; untuk aksi dicatat lama dari tombol ditekan sampai halaman hasil selesai dimuat. Pengukuran dilakukan pada rilis 261127, hasilnya pada Tabel 4.13.

Tabel 4.13. Waktu tanggap terukur pada lingkungan pengembangan

| **Yang diukur** | **Metrik** | **Nilai tengah** |
|------------------------------------|--------------------------|----------------|
| Daftar pengajuan Badge | LCP | 3,2 detik |
| Papan antrean Pos | LCP | 1,2 detik |
| Daftar Izin Barang Masuk | LCP | 1,2 detik |
| Dasbor | LCP | 1,6 detik |
| Cari di daftar pengajuan Badge | aksi sampai hasil tampil | 1,3 detik |
| Buka detail pengajuan Badge | aksi sampai hasil tampil | 1,1 detik |
| Cari di antrean Pos | aksi sampai hasil tampil | 1,0 detik |
| Buka detail Izin Barang Masuk | aksi sampai hasil tampil | 0,8 detik |
| Buka formulir pengajuan Badge | aksi sampai hasil tampil | 1,1 detik |

Tiga catatan perlu menyertai tabel tersebut. Pertama, pembedaan kunjungan pertama dan berikutnya tidak disajikan karena selisihnya lebih kecil daripada sebaran antarpengukuran. Kedua, sebarannya lebar: nilai tengah per halaman berada pada 1,2 sampai 3,2 detik, tetapi pemuatan tunggal terukur 0,6 sampai 6,9 detik, sehingga yang dapat dipertanggungjawabkan adalah rentangnya. Ketiga, 64 sampai 90 persen waktu LCP habis pada waktu tanggap peladen, sehingga ruang perbaikan berikutnya berada di sisi peladen. Pemeriksaan kamus data menunjukkan tidak ada tabel yang memakai *result cache* dan tidak ada petunjuk `RESULT_CACHE` pada *package* maupun *view*, sehingga angka tersebut tidak dibantu penyimpanan sementara data di basis data.

Satu temuan hanya muncul ketika dua pekerjaan berlangsung bersamaan, yaitu penyimpanan data pekerja gagal disertai kesalahan penguncian saat dokumen diganti. Jejak penguncian pada basis data dibaca, lalu langkah yang memunculkannya disusun ulang secara terkendali. Akar penyebabnya adalah kunci asing menuju tabel berkas yang tidak berindeks. Sesudah indeks dibuat, langkah yang sama tidak lagi menimbulkan kesalahan.

### 4.2.8 Pembahasan

#### a. Rekapitulasi temuan dan tindak lanjutnya

Setiap temuan dicatat dengan nomor, modul, peran, langkah reproduksi, hasil yang diharapkan, hasil sebenarnya, tingkat keparahan, bukti, status, dan rujukan perbaikan. Rekapitulasi uji tampilan seluruh modul disajikan pada Tabel 4.14.

Tabel 4.14. Rekapitulasi temuan pengujian sistem

| **Status** | **Jumlah** | **Keterangan** |
|--------------------------------------|------------|----------------------------------------------|
| Diperbaiki dan lolos pengujian ulang | 25 | Skenario yang sama dijalankan ulang |
| Berada di luar repositori | 3 | Berkas tampilan bawaan pustaka *platform* |
| Ditutup atas keputusan pengguna | 1 | Perilaku dinyatakan sesuai kebutuhan |
| Masih terbuka | 1 | Tingkat *Low*, di luar lingkup perbaikan |
| **Jumlah** | **30** | |

#### b. Perbandingan sebelum dan sesudah

Sebagian temuan menunjuk akar yang sama, yaitu rancangan basis data yang memungkinkan status tidak sinkron dengan fakta. Tindak lanjutnya berupa perancangan ulang skema, penyusunan indeks mengikuti pola kueri nyata, pemakaian penuh *view* dan *package*, serta penambahan jalur yang semula tidak tersedia. Perbandingannya disajikan pada Tabel 4.15.

Tabel 4.15. Perbandingan keadaan sebelum dan sesudah

| **Aspek** | **Sebelum** | **Sesudah** |
|----------------------------|-----------------------------|----------------------------------|
| Jumlah tabel modul | 52 | 39 (29 pascaperombakan) |
| *View* presentasi | 14 | 64 |
| Penentu persetujuan | Orang | Jabatan |
| Tahap pekerja | Disimpan pada kolom | Diturunkan di *view* |
| *Cache* data aplikasi | Bertingkat atas data bisnis | Hanya jumlah lencana menu, berumur 30 detik |
| Unggah ulang dokumen ditolak | Tidak tersedia | Tersedia bagi pemohon |
| Pengiriman surel | Dua penjadwal, isi bergambar | Satu penjadwal, HTML ringan, batas 10 detik |
| Muatan per halaman | 2,93 MB | 495 KB dengan *cache* peramban |
| Halaman `/request/new` | 9,3 detik | 0,6 detik |
| Pergantian pengguna | 3--5 detik | di bawah 50 milidetik |
| Halaman `/payment` | 2,6 detik, 86 kueri | 0,6 detik, 13 kueri |
| `/scheduling/queue` dan `/dashboard` | 1,3 detik | 0,6 dan 1,0 detik |
| Ikatan perangkat pos | Diubah di basis data | Halaman administrator |

#### c. Perbandingan alur izin barang masuk

Nilai terbesar modul Izin Barang Masuk bukan pada jumlah layar yang dibangun, melainkan pada hilangnya perpindahan berkas. Gambar 4.56 menyandingkan alur lama dan alur baru.

![](gambar/alur-izin-kp.png#11)

Gambar 4.56. Perbandingan alur izin barang masuk sebelum dan sesudah digitalisasi

Alur manual memakan sekitar satu hari kerja menurut keterangan pengguna. Pada alur digital, jumlah persetujuan mengikuti jenis izin: lima langkah untuk jenis *Purchase Order* dan *Cash Advance* (dua di antaranya berupa tinjauan supervisor), dua langkah untuk PNK dan barang pribadi perusahaan, serta satu langkah untuk barang pribadi pekerja. Jumlah penandatangan pada jenis pengadaan tidak dikurangi karena merupakan kendali yang sengaja dipertahankan. Yang dihapus sistem adalah perpindahan berkas, pengetikan ulang, dan pencocokan manual di gerbang, sedangkan lama pengambilan keputusan tetap bergantung pada penyetuju dan belum diukur.

### 4.2.9 Batasan Pekerjaan

Bagian ini disampaikan agar laporan tidak memberi kesan pengujian telah menjangkau seluruhnya.

1.  **Pengujian dijalankan pada lingkungan lokal.** Rilis belum dijalankan pada basis data produksi. Produksi memakai Oracle 11.2 sedangkan pengembangan lokal memakai Oracle XE 21c yang sintaksnya tidak selalu sama, sehingga uji coba bersama Database Administrator dan pengguna menjadi prasyarat sebelum produksi.
2.  **Angka waktu tanggap tidak dapat dipakai menyimpulkan perilaku produksi**, karena volume data uji jauh lebih kecil dan perangkat kerasnya berbeda. Tabel 4.13 diukur pada rilis 261127, sedangkan perbandingan pada Tabel 4.15 berasal dari catatan audit performa sebelum perombakan.
3.  **Pengujian statik berbasis pemindaian teks**, sehingga pembacaan tabel dasar tanpa kueri harfiah tidak tertangkap.
4.  **Skrip uji integrasi HTTP belum diperbarui** mengikuti persetujuan per unit, demikian pula sebagian jenis pengajuan yang memerlukan pemegang jabatan tertentu belum diuji menyeluruh.
5.  **Tiga temuan berada di luar repositori**, yaitu pada berkas tampilan bawaan pustaka *platform*, sehingga perbaikannya di luar kewenangan penulis.
6.  **Aplikasi gerbang diuji pada satu perangkat Android** dengan peladen lokal; pengujian di jaringan gerbang sebenarnya belum dilakukan.
