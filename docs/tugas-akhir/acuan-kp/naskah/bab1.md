# BAB I PENDAHULUAN

## 1.1 Latar Belakang

PT Badak NGL mengoperasikan kilang pencairan gas alam di Bontang, Kalimantan Timur, yang termasuk dalam kategori objek vital nasional. Status tersebut membawa konsekuensi langsung pada pengendalian keluar-masuk orang dan barang: setiap pekerja kontraktor yang memasuki area kilang wajib memiliki tanda pengenal (*badge*) yang masa berlakunya terkendali, dan setiap barang yang dibawa masuk wajib memiliki izin yang dapat ditelusuri. Kelalaian pada dua titik ini bukan sekadar persoalan administrasi, melainkan persoalan keselamatan dan keamanan fasilitas. Kajian mengenai metodologi penilaian ancaman pada sistem otomasi industri menunjukkan bahwa titik lemah keamanan yang tidak dinilai sejak awal kerap menjadi pintu masuk gangguan yang dampaknya merambat ke sistem produksi secara keseluruhan [@chawla2023].

Untuk menjawab kebutuhan tersebut, Information Technology Section di bawah Business Support Department mengembangkan aplikasi **Security Suite (SES)**, sebuah sistem informasi berbasis web yang menggantikan pencatatan manual perizinan keamanan. Aplikasi ini menangani pengajuan badge pekerja kontraktor, stiker kendaraan, serta perizinan terkait rumah hunian, dan dibangun di atas pustaka *platform* internal perusahaan dengan basis data Oracle.

Permasalahan muncul justru setelah aplikasi dirilis ke lingkungan produksi. Dalam penggunaan sehari-hari, SES menampilkan keluhan yang berulang pada tiga aspek teknis utama serta pengalaman antarmuka. Pertama, **waktu tanggap aplikasi lambat dan tanpa *cache* peramban**; halaman `/request/new` membutuhkan waktu 9,3 detik, fitur pergantian pengguna (`/switchuser`) memakan 3 sampai 5 detik, dan satu halaman mengirimkan muatan (*payload*) sebesar 2,93 MB ke peramban akibat aset logo sidebar berukuran `9092 × 7646` piksel (± 1 MB) yang dikirim ulang pada setiap permintaan. Kedua, **surel pemberitahuan terkirim kembar dan kerap kehabisan waktu (*time out*)**; administrator menerima dua surel untuk satu kejadian yang sama karena aplikasi intranet dan internet sama-sama menjalankan penjadwal di atas satu antrean, sementara kolom isi surel menyimpan hasil render bergambar berat. Ketiga, **fondasi basis data belum dipakai penuh** dan **rancangan antarmuka membingungkan pengguna** pada alur pengajuan yang panjang dan bercabang sehingga pemohon kerap tidak mengetahui tahap yang sedang berjalan.

Ketiga keluhan tersebut tidak berdiri sendiri. Penelitian mengenai evaluasi *usability* dan pengalaman pengguna pada antarmuka sistem informasi menunjukkan bahwa perbaikan atribut antarmuka berpengaruh nyata terhadap kinerja dan kepuasan pengguna, sehingga keluhan "membingungkan" perlu diperlakukan sebagai temuan yang terukur, bukan sekadar selera [@fachrimunandar2025]. Pada sisi lain, studi mengenai optimasi kueri basis data dan *response time* aplikasi web memperlihatkan bahwa optimasi pada lapisan basis data memberikan penurunan *response time* yang signifikan pada aplikasi secara keseluruhan [@anon2025]. Artinya, gejala "aplikasi lambat" yang dirasakan pengguna di lapisan antarmuka sangat mungkin berakar di lapisan yang jauh lebih dalam.

Selama menjalani Kerja Praktek di Information Technology Section, penulis memperoleh kesempatan menangani langsung keluhan-keluhan tersebut. Penanganan awal dilakukan dengan cara yang lazim, yaitu memperbaiki gejala satu per satu: menambahkan mekanisme *caching* bertingkat untuk menekan waktu muat halaman, serta memperbaiki satu per satu kueri yang terlapor lambat dari produksi. Pola perbaikan ini ternyata memperlihatkan keterbatasannya sendiri. Setiap perbaikan menutup satu gejala, sementara gejala serupa muncul kembali di halaman lain. Kondisi inilah yang mendorong penulis mengusulkan agar penanganan diarahkan pada akar masalah, bukan pada gejalanya.

Penelusuran terhadap struktur basis data dan kode program menemukan tiga akar masalah yang saling berkaitan. Pertama, **skema basis data terfragmentasi**: terdapat 76 tabel pada skema lama, 52 di antaranya milik modul SES, dengan sebelas tabel dipakai hanya untuk menjalankan mesin persetujuan buatan sendiri yang menyimpan *orang* sebagai penentu persetujuan, bukan *posisi* atau jabatan. Akibatnya, setiap kali terjadi rotasi jabatan, data penugasan persetujuan menjadi usang. Kedua, **fondasi yang sudah tersedia di basis data belum dipakai penuh**. *View* presentasi, indeks, dan *package* PL/SQL bukan hal baru pada sistem ini; semuanya sudah ada sejak awal. Persoalannya, sebagian halaman masih membaca tabel secara langsung alih-alih melewati *view*, dan aturan yang sama ditulis ulang di beberapa tempat, sehingga mekanisme *caching* yang ditambahkan berfungsi sebagai penambal atas kueri yang memang mahal. Ketiga, **indeks yang tersedia belum menutup kolom** yang justru paling sering dipakai untuk menyaring dan mengurutkan data, diperparah oleh pengiriman aset statis tanpa *cache* peramban dan penjadwal surel ganda pada dua proyek terpisah.

Perlu ditegaskan bahwa akar masalahnya bukanlah ketiadaan indeks. Skema lama justru memiliki 106 indeks, 91 di antaranya pada tabel modul SES. Persoalannya terletak pada rancangan yang terlalu terpecah dan pada penempatan aturan bisnis, bukan pada jumlah indeks. Tinjauan sistematis mengenai perancangan dan penyetelan skema basis data secara otomatis menegaskan bahwa pemilihan indeks hanya bermakna apabila rancangan skema dan pola kuerinya sudah tepat [@mozaffari2024].

Di luar ketiga akar masalah tersebut, ditemukan pula satu kesenjangan fungsional. Alur **izin barang masuk** sebenarnya sudah dirancang dalam bentuk tiga belas tabel berawalan SES_MAT_, tetapi seluruh tabel transaksionalnya berisi nol baris pada saat basis data disalin. Artinya, rancangan itu tidak pernah benar-benar dipakai, dan proses perizinan barang masuk masih berjalan di atas surat fisik bertanda tangan tanpa alternatif pencatatan di dalam sistem. Padahal, sistem informasi pencatatan barang masuk dan keluar berbasis web telah terbukti meningkatkan ketertelusuran pada berbagai organisasi [@munawaroh2025].

Berdasarkan uraian tersebut, laporan ini membahas pekerjaan yang penulis lakukan selama Kerja Praktek pada dua modul utama: perbaikan modul **Badge** (menuntaskan performa dengan optimasi aset dan *cache* peramban satu tahun, memperbaiki pengiriman surel agar hanya satu sisi yang mengirim dengan isi HTML ringan serta batas waktu sepuluh detik, merancang ulang skema basis data agar lebih ringkas, dan memaksimalkan pemakaian *view*, indeks, serta *package* PL/SQL yang sudah tersedia) serta pembangunan modul **Izin Barang Masuk** dari nol pada tiga sisi aplikasi, termasuk aplikasi bergerak bagi petugas gerbang, sebagai pengganti surat fisik bertanda tangan.

## 1.2 Tujuan dan Manfaat

### 1.2.1 Tujuan

Tujuan pelaksanaan Kerja Praktek ini adalah sebagai berikut.

1.  Mengidentifikasi akar masalah di balik keluhan lambatnya waktu tanggap tanpa *cache*, terkirimnya surel pemberitahuan secara kembar dan *time out*, fondasi basis data yang belum dipakai penuh, serta membingungkannya rancangan antarmuka pada aplikasi Security Suite dengan bukti yang dapat ditelusuri dari basis data dan kode program.
2.  Merancang ulang skema basis data modul Badge dan Izin Barang Masuk agar lebih ringkas, konsisten, dan mudah dipahami, serta menyusun indeks berdasarkan pola kueri yang benar-benar dipakai.
3.  Memaksimalkan pemakaian *view*, indeks, dan *package* PL/SQL yang sudah tersedia di basis data sehingga seluruh kanal aplikasi mengacu pada satu sumber kebenaran, sekaligus menekan *payload* dan waktu tanggap melalui optimasi aset dan *cache* peramban.
4.  Memperbaiki pengiriman surel pemberitahuan agar hanya satu sisi aplikasi yang mengirim dengan isi HTML ringan dan tidak lagi gagal karena kehabisan waktu.
5.  Membangun modul Izin Barang Masuk sebagai pengganti alur perizinan barang yang sebelumnya berjalan di atas surat fisik bertanda tangan dan belum memiliki alternatif pencatatan di dalam sistem.
6.  Menguji hasil pekerjaan secara berlapis dan melaporkan hasilnya secara terukur, termasuk bagian yang belum selesai.

### 1.2.2 Manfaat

**Bagi perusahaan.** Skema basis data yang lebih ringkas menurunkan biaya pemeliharaan dan mempermudah penelusuran data. Pemakaian penuh *view* dan *package* di basis data membuat perilaku aplikasi konsisten baik ketika diakses dari jaringan internal, portal vendor, maupun aplikasi bergerak. Modul Izin Barang Masuk memberikan ketertelusuran atas barang yang memasuki area kilang, mulai dari pengajuan sampai pencatatan di gerbang.

**Bagi penulis.** Kerja Praktek ini memberikan pengalaman langsung menangani sistem yang sudah berjalan di produksi dengan data dan pengguna nyata, mulai dari menelusuri akar masalah, merancang ulang basis data, menulis *package* PL/SQL, mengarahkan seluruh pembacaan tampilan lewat *view*, sampai menyusun rilis dan mengujinya.

**Bagi institusi pendidikan.** Laporan ini dapat menjadi rujukan penerapan materi basis data, rekayasa perangkat lunak, dan pemrograman web pada permasalahan nyata di lingkungan industri.

## 1.3 Lingkup Pekerjaan

### 1.3.1 Jenis dan Tanggung Jawab Pekerjaan

Bidang pekerjaan yang dipilih pada Kerja Praktek ini adalah **Web Programmer**, sebagaimana tercantum pada daftar bidang pekerjaan Kerja Praktek Program Studi Teknik Informatika. Tanggung jawab yang melekat pada bidang tersebut adalah merancang struktur data yang menopang aplikasi web, menulis kode program pada sisi peladen maupun antarmuka, serta memastikan hasilnya berjalan benar melalui pengujian berlapis sebelum diserahkan.

Penempatan ini berangkat dari kondisi nyata di lapangan: aplikasi Security Suite sudah dirilis dengan modul Badge dan sudah dipakai di lingkungan produksi, namun muncul keluhan berulang berupa waktu tanggap yang lambat, surel pemberitahuan yang terkirim kembar, dan pengalaman pemakaian yang belum memuaskan. Pekerjaan penulis adalah menelusuri akar keluhan tersebut sampai ke struktur basis data, merancang ulang bagian yang menjadi sebabnya, menuliskannya menjadi kode dan *package* PL/SQL, membangun modul Izin Barang Masuk yang belum ada, lalu memverifikasi seluruhnya melalui pengujian berlapis.

### 1.3.2 Batasan Pekerjaan

Agar pembahasan terfokus, laporan ini dibatasi sebagai berikut.

1.  Objek pekerjaan dibatasi pada **modul Badge** dan **modul Izin Barang Masuk**. Modul Stiker Kendaraan dan modul Perizinan Rumah turut tersentuh karena berbagi satu basis data, tetapi tidak dibahas kecuali sebatas yang diperlukan.
2.  Pekerjaan yang dilaporkan mencakup **perancangan ulang skema basis data**, **penulisan *package* PL/SQL dan *view* presentasi**, **perbaikan pengiriman surel**, **optimasi *payload*, *cache* peramban, dan waktu tanggap**, serta **pembangunan modul Izin Barang Masuk pada tiga sisi aplikasi**. Verifikasinya dilaporkan berlapis, dari pengujian statik sampai pengukuran waktu tanggap.
3.  Pengujian dilaporkan sebagai **sarana verifikasi** atas pekerjaan perancangan dan implementasi, bukan sebagai pokok pembahasan tersendiri.
4.  Pengerjaan dan pengujian dijalankan pada **lingkungan pengembangan lokal**. Rilis basis data sampai 261213 sudah dipasang pada lingkungan pengembangan perusahaan, tetapi belum dijalankan pada lingkungan produksi, sehingga angka waktu tanggap yang dilaporkan tidak dapat dipakai menyimpulkan perilaku di produksi.
5.  Laporan ini tidak membahas konfigurasi perangkat keras, jaringan, maupun administrasi basis data di tingkat sistem, karena kewenangan tersebut berada pada Database Administrator perusahaan.

## 1.4 Waktu dan Tempat Pelaksanaan

Kerja Praktek dilaksanakan pada:

Tabel 1.1. Waktu dan tempat pelaksanaan Kerja Praktek

  ---------------------------------------------------------------------------------
  **Keterangan**        **Uraian**
  --------------------- -----------------------------------------------------------
  Waktu pelaksanaan     3 Agustus 2026 -- 30 November 2026

  Tempat                PT Badak NGL, Bontang, Kalimantan Timur

  Departemen            Business Support

  Seksi                 Information Technology Section

  Bidang pekerjaan      *Web Programmer*

  Pembimbing Lapangan   Dzulfikar Luthfi Al Manfaluthi (Specialist Application)
  ---------------------------------------------------------------------------------

Pelaksanaan dibagi menjadi beberapa fase. Rentang 3 Agustus sampai 9 September 2026 digunakan untuk memahami cara penggunaan aplikasi oleh pengguna, mempelajari pustaka *platform* internal, membaca dokumentasi, dan mengaudit struktur basis data; pada rentang ini penulis belum menghasilkan perubahan kode pada aplikasi Security Suite yang menjadi objek laporan ini. Kontribusi kode pada Security Suite dimulai pada 10 September 2026 dan berlanjut sampai akhir periode. Rincian kronologi disajikan pada Subbab 4.1.
