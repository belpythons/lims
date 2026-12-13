# BAB III METODOLOGI

## 3.1 Landasan Teori

Subbab ini menguraikan konsep dan perkakas yang benar-benar dipakai pada pekerjaan, bukan seluruh teori yang berkaitan dengan rekayasa perangkat lunak. Urutannya mengikuti urutan pemakaiannya pada Bab IV, mulai dari basis data, pemodelan sistem, aplikasi, sampai pengujian.

### 3.1.1 Basis Data Oracle, View, dan Package PL/SQL

Pekerjaan yang dilaporkan bertumpu pada basis data Oracle, sehingga sebagian besar perancangan dan implementasinya berada di lapisan tersebut.

***View*** adalah kueri bernama yang disimpan di basis data dan dapat dibaca seperti tabel. Aulia dkk. membandingkan kinerja kueri dasar, *view*, dan *stored procedure*, dan mendapati bahwa penggunaan *view* memberi waktu eksekusi yang lebih baik dibanding kueri dasar pada kasus yang diujinya [@aulia2023].

***Package* PL/SQL** adalah kumpulan prosedur dan fungsi yang disimpan dan dijalankan di dalam basis data. Izah menguraikan relevansi *stored procedure* dalam membangun solusi yang aturannya terpusat [@izah2025]. Pada aplikasi yang diuji, seluruh penulisan data melewati *package*, sehingga aturan yang sama berlaku untuk web kantor, portal vendor, maupun aplikasi gerbang.

**Indeks** adalah struktur bantu pencarian baris. Samidi dan Hariyanto menguraikan teknik penyetelan parameter, struktur basis data, dan SQL pada basis data Oracle 11g [@samidi2023], dan Putri dkk. menunjukkan pengaruh indeks terhadap kecepatan kueri pada basis data Oracle dan MySQL [@verinarenataputri2023]. Pemahaman ini dipakai ketika menelusuri akar kelambatan dan ketika menyusun ulang indeks yang dibahas pada Subbab 4.2.3.

### 3.1.2 Pemodelan Proses Bisnis dengan BPMN
Proses bisnis adalah rangkaian kegiatan yang dikerjakan beberapa pihak untuk mencapai satu hasil.
Agar rangkaian itu dapat dibaca seragam oleh pengembang maupun pengguna, diperlukan notasi baku.
***Business Process Model and Notation* (BPMN)** menyediakan notasi tersebut: lingkaran untuk
peristiwa awal dan akhir, persegi membulat untuk tugas, serta belah ketupat untuk gerbang keputusan.
Aziz dkk. menerapkan BPMN untuk memodelkan dan menganalisis proses bisnis sebuah usaha jasa dan menunjukkan bahwa notasi
ini membantu menyepakati alur sebelum sistemnya dibangun [@aziz2025].

Pada laporan ini BPMN dipakai untuk satu hal yang spesifik: memperlihatkan bahwa keempat modul
Security Suite dilayani satu alur yang sama, dan yang membedakannya hanya dua gerbang keputusan.

### 3.1.3 Pemodelan Sistem dengan DFD, Use Case, Flow of Document, dan ERD

Rancangan sistem pada laporan ini disajikan melalui empat jenis diagram yang saling melengkapi.

***Data Flow Diagram*** **(DFD)** menggambarkan aliran data antara entitas luar, proses, dan penyimpanan data. Diagram disusun berjenjang: diagram konteks (level 0) memperlihatkan sistem sebagai satu proses beserta entitas di sekitarnya, level 1 memecahnya menjadi proses utama, dan level 2 memecah tiap proses utama lebih rinci. Satyaninggrat dkk. memakai DFD berjenjang tersebut pada perancangan basis data sebuah sistem informasi berbasis web [@satyaninggrat2023].

***Use case diagram*** merupakan bagian dari *Unified Modeling Language* (UML) yang memperlihatkan peran pengguna (aktor) beserta fungsi yang dapat dijalankannya. Rospricilia dkk. menerapkan perancangan *use case diagram* untuk memodelkan integrasi beberapa sistem informasi [@rospricilia2024]. Pada laporan ini *use case diagram* dipakai untuk memetakan persona pengguna terhadap fitur tiap modul.

***Flow of document*** (bagan alir dokumen) memperlihatkan perpindahan dokumen dan keputusan antarbagian dalam bentuk lajur, sehingga pembaca dapat mengikuti alur bisnis dari awal sampai arsip tanpa membaca kode program.

***Entity Relationship Diagram*** **(ERD)** menggambarkan tabel, atribut, kunci utama, kunci asing, dan hubungan antartabel. Mukhlis dan Santoso memakai ERD bersama *physical data model* pada perancangan basis data perpustakaan [@mukhlis2023]. ERD pada laporan ini dibangkitkan dari kamus data Oracle, sehingga nama kolom dan tipe datanya sama dengan yang terpasang.

### 3.1.4 Aplikasi Bergerak, Antarmuka Program Aplikasi, dan Kode QR

Aplikasi petugas gerbang dibangun dengan **Flutter**, kerangka kerja yang menghasilkan aplikasi Android dari satu basis kode berbahasa Dart. Aplikasi tersebut tidak mengakses basis data secara langsung, melainkan berkomunikasi dengan **antarmuka program aplikasi bergaya REST** pada aplikasi sisi internet, sehingga aturan bisnisnya tetap dijalankan *package* yang sama dengan aplikasi web.

**Kode QR** dipakai sebagai penanda izin yang dapat dipindai di gerbang. Alsawi dan Ibrahim memetakan arsitektur sistem kendali akses berbasis kode QR beserta persoalan keamanannya [@alsawi2026]. Atas pertimbangan tersebut, kode pada surat izin hanya memuat token acak, sedangkan status dan masa berlaku izin selalu diperiksa ke peladen ketika dipindai.

### 3.1.5 Pengujian Perangkat Lunak

Pengujian perangkat lunak adalah kegiatan memeriksa apakah perangkat lunak berperilaku sesuai yang diharapkan, dan menemukan perilaku yang menyimpang sebelum perangkat lunak tersebut dipakai pengguna. Pengujian tidak membuktikan bahwa perangkat lunak bebas cacat; yang dapat dibuktikan pengujian hanyalah keberadaan cacat pada kondisi yang diuji.

Pada pekerjaan Web Programmer, pengujian bukan kegiatan sesaat di akhir pengembangan, melainkan kegiatan yang menghasilkan dokumen. Setiap temuan perlu disertai langkah reproduksi, hasil yang diharapkan, hasil yang sebenarnya terjadi, serta bukti berupa tangkapan layar atau catatan kesalahan, sehingga pihak yang memperbaiki dapat menelusuri persoalannya tanpa menebak.

### 3.1.6 Pengujian Statik dan Pengujian Dinamis

Pengujian dibagi menjadi dua kelompok besar menurut apakah perangkat lunaknya dijalankan atau tidak.

**Pengujian statik** memeriksa kode program dan dokumen tanpa menjalankan programnya. Pemeriksaan semacam ini menangkap cacat yang sulit terlihat saat program berjalan, misalnya pelanggaran aturan arsitektur yang baru menimbulkan akibat setelah data membesar. Zakeri-Nasrabadi dkk. menunjukkan bahwa sifat dapat-diuji sebuah perangkat lunak ditentukan sejak tingkat rancangan, sehingga pemeriksaan pada tingkat tersebut berpengaruh pada kemudahan pengujian berikutnya [@zakerinasrabadi2024].

**Pengujian dinamis** memeriksa perangkat lunak dengan menjalankannya memakai masukan tertentu, lalu membandingkan keluarannya dengan yang diharapkan. Termasuk di dalamnya pengukuran perilaku saat dijalankan, misalnya waktu tanggap halaman dan perilaku pada akses bersamaan.

### 3.1.7 Tingkatan Pengujian

Pengujian dinamis lazim disusun berjenjang, dari bagian terkecil menuju sistem utuh.

1.  **Pengujian unit**, memeriksa satu fungsi atau satu kelas secara terpisah dari bagian lain.
2.  **Pengujian integrasi**, memeriksa apakah beberapa bagian yang masing-masing sudah benar tetap benar ketika disambungkan.
3.  **Pengujian sistem**, memeriksa perangkat lunak secara utuh melalui antarmuka yang dipakai pengguna, termasuk kewenangan tiap peran pengguna.

Valerian dkk. menerapkan ketiga tingkatan tersebut beserta validasi pada sebuah sistem informasi dan menguraikan pembagian peran tiap tingkatan [@valerian2025]. Amin Rahim Hidayat dkk. menerapkan pembagian serupa pada sebuah situs web dan menunjukkan bahwa cacat yang lolos pada tingkat unit masih dapat tertangkap pada tingkat berikutnya [@aminrahimhidayat2025]. Pembagian inilah yang dipakai pada Subbab 4.2.6.

### 3.1.8 Pengujian Antarmuka Web Secara Otomatis

Pengujian sistem melalui antarmuka dapat dijalankan manual maupun otomatis. Pengujian otomatis mengendalikan peramban melalui program, sehingga langkah yang sama dapat diulang persis ketika perangkat lunak berubah.

Di Meglio dkk. meninjau penerapan dan perawatan pengujian antarmuka web di industri, dan mencatat bahwa biaya perawatan skrip pengujian merupakan hambatan utama penerapannya [@dimeglio2026]. Pada pekerjaan ini perkakas yang dipakai adalah **Playwright**, yang bekerja dengan prinsip sama yaitu mengendalikan peramban sungguhan dari program, sehingga langkah pengujian dapat dijalankan ulang kapan pun.

### 3.1.9 Largest Contentful Paint

**Largest Contentful Paint (LCP)** adalah metrik yang mencatat lama waktu sejak halaman mulai dimuat sampai elemen isi terbesar pada layar benar-benar tampil. Metrik ini termasuk kelompok *Core Web Vitals* yang dipakai peramban untuk menilai pengalaman pemuatan halaman.

Wehner dkk. memeriksa hubungan antara *Core Web Vitals* dengan penilaian pengguna dan membahas batasan penafsirannya [@wehner2023]. Najoan dkk. memakai *Web Vitals* untuk menganalisis performa antarmuka sebuah situs web dan menunjukkan pemakaiannya sebagai alat ukur yang dapat diulang [@najoanrizki2026]. Pada laporan ini LCP dipakai sebagai alat ukur objektif untuk keluhan "halaman terasa lambat", menggantikan penilaian berdasarkan kesan.

Perlu dicatat bahwa LCP hanya berlaku pada pemuatan halaman. Untuk aksi seperti menekan tombol cari, LCP tidak diterbitkan peramban, sehingga yang diukur adalah lama waktu dari aksi ditekan sampai halaman hasilnya selesai dimuat.

## 3.2 Metode Pengumpulan Informasi

Informasi yang menjadi dasar pekerjaan dikumpulkan melalui enam cara berikut.

1.  **Observasi langsung.** Penulis mengamati penggunaan aplikasi oleh pemohon, petugas Pos, dan verifikator pembayaran, serta mencatat titik-titik yang menimbulkan kebingungan atau keluhan lambat. Observasi dilakukan terutama pada fase awal Kerja Praktek.
2.  **Analisis basis data.** Struktur basis data lingkungan pengembangan disalin dan dianalisis untuk memperoleh daftar tabel, kolom, indeks, *view*, serta jumlah baris per tabel. Analisis ini menghasilkan dokumen inventaris yang menjadi dasar perbandingan sebelum dan sesudah perombakan.
3.  **Penelusuran kode program.** Kode sumber ditelusuri untuk menemukan tempat aturan bisnis dijalankan, keberadaan *cache*, serta pola akses data.
4.  **Telaah riwayat perubahan.** Riwayat *commit* pada sistem kendali versi ditelaah untuk merekonstruksi kronologi pekerjaan, mengenali pola perbaikan yang berulang, dan memastikan atribusi pekerjaan secara akurat.
5.  **Telaah dokumen kebutuhan dan SOP pengguna.** Dokumen prosedur baku yang sudah berjalan di lapangan, misalnya SOP pemeriksaan izin barang masuk pada bagian Security, ditelaah sebagai kebutuhan tertulis yang menjadi pembanding atas rancangan sistem, sebagaimana diuraikan pada Subbab 4.2.1.
6.  **Diskusi dan rapat koordinasi.** Kebutuhan yang belum jelas dibahas bersama Pembimbing Lapangan dan tim pemilik sistem, antara lain melalui rapat tatap muka dan daring serta peninjauan rancangan antarmuka (*mockup*).
7.  **Pengujian sebagai sumber informasi.** Pengujian otomatis dipakai bukan hanya untuk memastikan kebenaran, melainkan juga untuk menemukan perilaku yang tidak sesuai harapan. Perilaku yang tidak sesuai harapan selama pengujian dicatat sebagai temuan.

Di samping keenam cara tersebut, isi tabel antrean surel dan catatan aktivitas yang tersimpan di basis data dipakai sebagai bukti objektif atas keluhan pengguna, karena memuat waktu kejadian beserta isi yang benar-benar dikirim aplikasi.

## 3.3 Metode Pengembangan Perangkat Lunak

Panduan penulisan laporan Kerja Praktek menempatkan subbab ini sebagai metode pengembangan perangkat lunak bagi mahasiswa yang memilih bidang *programmer*. Bidang pekerjaan pada laporan ini adalah *Web Programmer*, sehingga subbab ini memuat metode pengembangan yang dipakai, beserta metode verifikasi yang menyertainya.

Metode pengembangan yang berlangsung di tempat Kerja Praktek adalah **prototyping yang dijalankan secara inkremental**. Bjarnason dkk. menyusun model prototyping berbasis bukti empiris dan menguraikan bahwa prototipe berfungsi sebagai alat komunikasi untuk menyepakati kebutuhan yang belum jelas [@bjarnason2023]. Konsekuensinya bagi pengembangan adalah rancangan yang terus disesuaikan setelah pengguna melihat hasil sementara, dan konsekuensinya bagi verifikasi adalah pengujian yang harus dapat dijalankan ulang dengan murah setiap kali rancangan berubah.

Atas dasar itu, pekerjaan pada laporan ini dijalankan melalui enam langkah berikut. Langkah kedua sampai keempat berulang untuk tiap bagian yang dikerjakan.

1.  **Analisis keadaan dan kebutuhan.** Keluhan pengguna, struktur basis data, dan kode program dipelajari untuk menemukan akar masalah serta kebutuhan yang belum terlayani.

2.  **Perancangan.** Rancangan basis data, alur proses, dan antarmuka disusun lebih dulu, antara lain dalam bentuk ERD, bagan alir, dan *mockup* antarmuka.

3.  **Pembangunan prototipe.** Rancangan diwujudkan menjadi tabel, *view*, *package* PL/SQL, halaman web, dan layar aplikasi bergerak yang dapat dicoba.

4.  **Peninjauan dan penyesuaian.** Hasil sementara diperlihatkan kepada pemilik sistem; masukannya dipakai menyesuaikan rancangan pada putaran berikutnya.

5.  **Pengujian berjenjang.** Pengujian statik, unit, integrasi, sistem, dan dinamis dijalankan seperti diuraikan pada Subbab 3.1.5 sampai 3.1.9. Setiap temuan dicatat beserta langkah reproduksi, hasil yang diharapkan, hasil sebenarnya, tingkat keparahan, dan buktinya, lalu diuji ulang setelah diperbaiki.

6.  **Penyusunan rilis dan dokumentasi.** Perubahan basis data dikemas menjadi paket rilis bernomor yang memiliki pemeriksaan awal, skrip pemasangan, skrip pembatalan, dan verifikasi, disertai panduan pengguna.

Catatan pada langkah kelima dan paket rilis pada langkah keenam menjadi bukti verifikasi atas pekerjaan perancangan dan implementasi, dan disajikan pada Subbab 4.2.
