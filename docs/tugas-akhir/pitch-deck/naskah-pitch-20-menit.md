# Naskah Presentasi *Pitch Deck* 20 Menit (14 *Slide*)

**Judul Utama Tugas Akhir**: *Integrasi Otomatis Data Kromatografi Gas pada Laboratory Information Management System Modular Skala CV hingga Enterprise untuk Menekan Kesalahan Transkripsi*
**Penyusun**: Belva Pranama Sriwibowo (NIM 202312066) — Teknik Informatika, STITEK Bontang (2026)
**Pembimbing**: Rianindya Chandra Hardika, S.T., M.Eng. (NUPTK 6861772673130322)
**Audiens**: Dosen Penguji Proposal Tugas Akhir dan Calon Pengguna/Klien Laboratorium
**Total Durasi**: 20 menit (+ sesi tanya jawab)

---

<!-- SLIDE 1 -->
## Slide 1 — Sampul (*Cover*) `[00:00 – 00:30]` (0,5 menit)

Selamat pagi Bapak dan Ibu dosen penguji, Bapak pembimbing, serta rekan-rekan sekalian. Perkenalkan, saya Belva Pranama Sriwibowo, NIM 202312066, dari Program Studi Teknik Informatika STITEK Bontang. Pada kesempatan ini saya mempresentasikan proposal Tugas Akhir berjudul *Integrasi Otomatis Data Kromatografi Gas pada Laboratory Information Management System Modular Skala CV hingga Enterprise untuk Menekan Kesalahan Transkripsi*, di bawah bimbingan Bapak Rianindya Chandra Hardika, S.T., M.Eng.

---

<!-- SLIDE 2 -->
## Slide 2 — Daftar Isi `[00:30 – 01:00]` (0,5 menit)

Presentasi berdurasi dua puluh menit ini dibagi menjadi delapan kelompok bahasan di sepanjang empat belas *slide*: mulai dari visi penelitian pada *slide* 3, pemetaan masalah global dan masalah lokal teranonimkan pada *slide* 4 dan 5, solusi unggulan serta lima modul produk pada *slide* 6 dan 7, alur kerja dan studi kasus pada *slide* 8 dan 9, segmentasi pasar serta keunggulan *State of the Art* pada *slide* 10 dan 11, hingga peta jalan riset, metodologi evaluasi, dan penutup pada *slide* 12 sampai 14.

---

<!-- SLIDE 3 -->
## Slide 3 — Visi `[01:00 – 02:00]` (1,0 menit)

Visi dari pengembangan LIMS modular ini adalah mewujudkan operasional laboratorium pengujian—mulai dari skala CV dan laboratorium kecil hingga industri *enterprise*—yang bebas dari penyalinan angka manual dan selalu siap menghadapi audit SNI ISO/IEC 17025:2017. Dengan menyatukan impor otomatis berkas kromatografi gas, alur sampel *end-to-end*, sistem manajemen mutu, dan inventori cerdas dalam satu platform modular tanpa biaya lisensi per kursi, laboratorium kecil tidak terbebani biaya berlangganan mahal, sementara laboratorium besar tetap memiliki kendali penuh atas integritas datanya.

---

<!-- SLIDE 4 -->
## Slide 4 — Masalah Global `[02:00 – 04:00]` (2,0 menit)

Mengapa penelitian ini mendesak? Berdasarkan telaah kami terhadap 46 pustaka terverifikasi (2017–2026) dan korpus 68 keluhan pengguna LIMS nyata, ada empat masalah utama di tingkat global dan regional. Pertama, laporan *1LIMS 2026* terhadap 110 laboratorium QA/QC membuktikan bahwa 90 persen laboratorium belum terintegrasi penuh dengan instrumennya dan separuhnya masih memakai *Excel* harian. Kedua, studi *Klaytong dkk.* (2025) di Asia Tenggara menemukan bahwa meskipun 88 persen laboratorium memakai LIMS komersial, 73 persen tetap mengetik manual hasil alat otomatis. Ketiga, dari 68 keluhan yang kami rekap, antarmuka rumit (14,7 persen) dan kinerja lambat (11,8 persen) menempati posisi teratas. Keempat, biaya lisensi dan *add-on* menyumbang 60 persen keluhan di laboratorium skala kecil, sementara survei *Astrix* mencatat 47 persen pengguna berencana mengganti LIMS-nya.

---

<!-- SLIDE 5 -->
## Slide 5 — Masalah Lokal (Teranonimkan) `[04:00 – 06:00]` (2,0 menit)

Kondisi serupa terjadi secara nyata di lokasi penelitian, yaitu laboratorium sebuah perusahaan pengolahan gas alam cair (LNG) di Bontang, Kalimantan Timur. Pertama, sistem lama *Pipeline Optimization & Data System* atau `PODS` hanya menggantikan formulir kertas menjadi nomor tiket permintaan tanpa rantai status ke tahap preparasi hingga pelaporan, serta membolehkan teks bebas tanpa katalog. Kedua, sebelum perbaikan, sebelas senyawa kromatografi gas berdiri sejajar dengan parameter tunggal seperti pH sehingga analis harus mencentang satu per satu, merata-ratakan multi-injeksi di luar sistem, dan belum menyimpan berkas *CSV* mentah sebagai bukti audit. Ketiga, meski skor rata-rata Survei Kepuasan Pelanggan Lab 2025 terhadap 59 responden mencapai 4,51 dari 5,00, sebanyak 45 persen komentar bersifat korektif—didominasi Pelaporan 18 persen dan Komunikasi 14 persen. Keempat, responden melaporkan waktu tunggu analisis gas pengisian kapal sekitar tiga jam, LHU pindaian kamera tanpa batas spesifikasi minimum–maksimum, dan kegagalan menarik tren lintas tanggal.

---

<!-- SLIDE 6 -->
## Slide 6 — Solusi & Modul Unggulan `[06:00 – 07:30]` (1,5 menit)

Untuk menjawab akar masalah tersebut, kami menetapkan modul unggulan **Integrasi Otomatis Data Kromatografi Gas (GC)** di dalam payung LIMS modular yang dapat berjalan dari profil basis data ringan *H2* hingga *Oracle XE*. Ada tiga pilar solusi yang sudah terwujud di kode aplikasi. Pertama, *parser* `LimsGcReader` membaca keluaran *CSV* GC multi-injeksi dan memetakan sebelas lebih sub-parameter senyawa di bawah induk `GAS-COMP`, menghitung rata-rata secara dinamis, serta menandai bila instrumen memicu `Manual Mod.`. Kedua, setiap injeksi disimpan sebagai objek baca-saja `LimsGcRun` beserta arsip *raw CSV* sesuai prinsip ALCOA+ dan penanda otomatis *off-spec* melalui `LimsSpecTitik`. Ketiga, arsitektur berbasis *Java 8 / Spring Boot 2.7.18* dan *Thymeleaf* ini membundel 41 aset statis lokal agar berjalan luring di intranet, mendukung login DAO dan LDAP, serta bebas biaya lisensi per kursi.

---

<!-- SLIDE 7 -->
## Slide 7 — Produk: 5 Modul LIMS `[07:30 – 09:30]` (2,0 menit)

Di balik modul unggulan GC tersebut, platform ini dibangun dengan 180 berkas Java utama (57.892 baris kode), 67 berkas uji otomatis, 174 *template* HTML, dan 57 tabel Oracle yang menggerakkan lima modul aktif. Modul pertama adalah **Sampel & Data Lab**, mencakup siklus tujuh tahap hingga cetak LHU/CoA, impor GC dan Excel/CSV generik, serta grafik tren. Modul kedua adalah **QMS ISO/IEC 17025:2017**, yang mengelola dokumen terkendali, audit internal dan eksternal multi-bukti, survei kepuasan pelanggan, validasi metode, ketidakpastian, dan matriks kompetensi personel. Modul ketiga adalah **Manpower & Scheduling** untuk jadwal *shift*, *on-duty*, dan agenda lab. Modul keempat adalah **Maintenance & Calibration**, termasuk jadwal kalibrasi, disposisi kerusakan via surel, dan pemantauan inspeksi 193 *bomb cylinder*. Modul kelima adalah **Laboratory Inventory**, yang menghitung stok dinamis dari mutasi `INV_TRX` berkaidah FEFO, cetak *barcode* Code128, kiosk *self-service* RFID, dan asisten AI baca-saja dengan *fallback* mesin aturan luring.

---

<!-- SLIDE 8 -->
## Slide 8 — Cara Kerja: Alur Sampel & Titik Integrasi GC `[09:30 – 11:30]` (2,0 menit)

Alur kerja operasional di aplikasi berjalan berkesinambungan dalam lima fase utama. Pada **Fase 1 (Registrasi & Persetujuan)**, pengguna mendaftarkan sampel rutin maupun non-rutin memakai katalog terstruktur—khusus gas alam memakai induk `GAS-COMP` yang otomatis memuat parameter tujuh titik *stream* gas—lalu melewati antrean persetujuan sampel. Pada **Fase 2 (Reception & Preparasi)**, petugas mencetak label *barcode* Code128 dan menyalurkan sampel ke analis dengan penjagaan isolasi `tolakUbah` agar analis lain tidak menyunting sampel rekan kerjanya. Pada **Fase 3 (Entri Hasil & Impor GC CSV)**, analis mengunggah berkas *CSV* setiap injeksi GC melalui `LimsGcReader`; sistem menampilkan pratinjau nilai `Norm. Amount` dan `HHV`, membiarkan analis mencentang injeksi valid, dan menghitung rata-rata otomatis. Pada **Fase 4 (Validasi Mutu)**, supervisor meninjau tabel komposisi melintang yang sama, memeriksa penanda `Manual Mod.`, serta sorotan *off-spec* merah. Terakhir pada **Fase 5 (Approval & LHU/CoA)**, laporan resmi diterbitkan, berkas *raw CSV* tetap dapat diunduh sebagai bukti audit, dan data masuk ke *Routine Result* serta *Trending*.

---

<!-- SLIDE 9 -->
## Slide 9 — Studi Kasus Sebelum → Sesudah `[11:30 – 14:00]` (2,5 menit)

Mari kita tinjau tiga studi kasus inti dari tujuh studi kasus yang kami dokumentasikan di riset, dengan memisahkan secara jujur kondisi sebelum yang terverifikasi, solusi di kode, dan target evaluasi yang belum diukur di lapangan. Pada **Kasus 1 (GC Multi-Injeksi)**, sebelumnya analis melakukan 11–14 langkah centang dan salin manual tanpa arsip *raw CSV*, dengan waktu tunggu analisis gas kapal sekitar tiga jam. Setelah perbaikan melalui `LimsGcReader` dan `LimsGcRun`, berkas mentah tersimpan utuh dan rata-rata terhitung otomatis; target evaluasi TA kami adalah nol kesalahan salin serta pengukuran langsung TAT dan SUS. Pada **Kasus 2 (Tiket `PODS` & Persetujuan)**, sistem lama berhenti pada nomor tiket tanpa batas spek dan memicu 45 persen umpan balik korektif CSAT; kini tersedia tujuh tahap status dan *off-spec*, sementara secara jujur kami catat metode `tetapkanAtasan()` pasca-pencabutan basis data HR menurunkan persetujuan ke peran berwenang hingga master atasan resmi tersedia. Pada **Kasus 3 (Inventori & Audit 17025)**, pencatatan stok statis rawan selisih dan kompetensi terpisah dari alokasi; kini stok dihitung dinamis dari `INV_TRX` berkaidah FEFO/RFID dan QMS menyimpan multi-bukti audit, dengan target evaluasi akurasi stok 100 persen dan skor SUS minimal 68.

---

<!-- SLIDE 10 -->
## Slide 10 — Target Pelanggan & Paket Produk `[14:00 – 15:30]` (1,5 menit)

Dari sisi komersial dan adopsi pasar, *MarketsandMarkets* memproyeksikan pasar LIMS global mencapai USD 5,19 miliar pada 2030 dengan pertumbuhan 12,5 persen CAGR—bahkan Asia-Pasifik tumbuh 13,7 persen—sementara di Indonesia tercatat 1.500 laboratorium penguji dan 342 laboratorium kalibrasi terakreditasi KAN. Untuk menjawab kebutuhan lintas skala tanpa biaya kursi USD, kami merumuskan tiga paket dengan indikasi harga bertanda asumsi. Pertama, **LIMS Lite** untuk CV atau lab kecil maksimal sepuluh staf: mencakup sampel inti, impor CSV/XLS generik, dan inventori FEFO di atas H2 atau PostgreSQL dengan estimasi Rp 15–30 juta per tahun. Kedua, **LIMS Pro** untuk PT jasa uji terakreditasi KAN (11–50 staf): menambahkan impor GC multi-injeksi, QMS ISO 17025 lengkap, kalibrasi, dan *manpower* dengan estimasi Rp 45–95 juta per tahun. Ketiga, **LIMS Enterprise** untuk industri proses besar (>50 staf): melengkapi paket Pro dengan kiosk RFID, *bomb cylinder*, asisten AI, serta integrasi LDAP/Oracle dengan estimasi Rp 180–450 juta pada tahun pertama—jauh di bawah biaya tambahan instrumen atau templat vendor global maupun risiko *Python 2.7 EOL* pada *open-source* lama.

---

<!-- SLIDE 11 -->
## Slide 11 — Keunggulan Kompetitif & *State of the Art* `[15:30 – 17:00]` (1,5 menit)

Perbandingan dengan 14 penelitian terdahulu (2017–2026) serta vendor pembanding menegaskan tiga keunggulan utama penelitian ini. Pertama, integrasi *CSV* kromatografi gas multi-injeksi plus arsip *raw data* ALCOA+ melampaui studi `Soi (2020)` yang bergantung pada *LabVIEW* proprietari dan `Koga & Miyawaki (2024)` yang berhenti di analisis instrumen tanpa alur LIMS. Kedua, penyatuan lima modul aktif—termasuk QMS ISO/IEC 17025 dan inventori FEFO/RFID/AI berbasis mutasi `INV_TRX`—melampaui repositori pasif `OwnCloud` pada `Azzumar & Habibie (2021)`, *spreadsheet* awan `LIME` pada `Salinas dkk. (2026)`, maupun *SENAITE* yang masih bertumpu pada *Python 2.7 EOL*. Ketiga, arsitektur *intranet-ready* dengan 41 aset statis luring menjawab kendala internet lambat pada `Oakley dkk. (2025)` serta skalabel dari H2 ke Oracle tanpa biaya per kursi. Dari 26 kebutuhan di matriks keterlacakan, 53,8 persen sudah berstatus *Tercover* penuh dan 23,1 persen *Parsial*, serta kandidat judul integrasi GC ini meraih skor kelayakan tertinggi 19,5 dari 20.

---

<!-- SLIDE 12 -->
## Slide 12 — *Roadmap* Riset (Agu–Nov 2026) & *Future Development* `[17:00 – 18:30]` (1,5 menit)

Peta jalan kami terbagi menjadi jadwal pelaksanaan Tugas Akhir empat bulan dan peta pengembangan jangka lanjutan (*Now / Next / Later*). Pada **Agustus hingga September 2026**, kegiatan berfokus pada observasi `PODS`, pemodelan hierarki `GAS-COMP`, implementasi *parser* `LimsGcReader`, migrasi skema Oracle XE, serta pembangunan modul QMS, *Manpower*, *Maintenance*, dan *Inventory*. Pada **Oktober hingga November 2026**, fokus bergeser ke penyempurnaan *off-spec*, *trending*, verifikasi 67 berkas tes otomatis dan *Black-box*, pengukuran lapangan SUS dan TAT, hingga seminar hasil pada minggu keempat November. Selanjutnya pada horison **Now–Next**, kesenjangan yang ditutup meliputi *bulk report* satu putaran gas rutin, bundel luring kamera *QuaggaJS*, otorisasi tombol `hasAction` dan aktivasi CSRF, delegasi peran berbatas waktu, tanda tangan elektronik BSrE/PSrE pada LHU, serta adaptor migrasi PostgreSQL. Pada horison **Later**, sistem diarahkan menuju migrasi Spring Boot 3 / Java 17+, SaaS *multi-tenant*, konektor instrumen non-GC, dan perluasan asisten AI lintas modul.

---

<!-- SLIDE 13 -->
## Slide 13 — Metodologi & Evaluasi `[18:30 – 19:30]` (1,0 menit)

Secara metodologis, penelitian ini menerapkan model pengembangan ***Prototyping*** merujuk kerangka *Prototyping Aspects Model* (`Bjarnason dkk., 2023`) selama 3 Agustus hingga 30 November 2026 melalui iterasi cepat bersama analis dan supervisor laboratorium. Evaluasi keberhasilan sistem dirancang secara terukur dan jujur dalam tiga pilar pengujian. Pilar pertama adalah **Pengujian Fungsional *Black-Box*** terhadap seluruh alur sampel hingga impor GC dan pencatatan QMS/inventori, melengkapi 67 kelas uji otomatis yang sudah berjalan di repositori. Pilar kedua adalah **Evaluasi Kegunaan** menggunakan kuesioner *System Usability Scale* (SUS) kepada pengguna akhir dengan tolok ukur kelayakan standar skor SUS minimal 68. Pilar ketiga adalah **Pengukuran Efisiensi Operasional**, yaitu membandingkan jumlah langkah penyalinan manual, potensi kesalahan transkripsi, serta *turnaround time* (TAT) sebelum dan sesudah penerapan impor otomatis *CSV* GC menggunakan data log uji nyata pada tahap evaluasi.

---

<!-- SLIDE 14 -->
## Slide 14 — Penutup & Kontak Akademik `[19:30 – 20:00]` (0,5 menit + Tanya Jawab)

Demikian pemaparan rancangan penelitian Tugas Akhir mengenai integrasi otomatis data kromatografi gas pada *Laboratory Information Management System* modular skala CV hingga *enterprise*. Saya, Belva Pranama Sriwibowo, NIM 202312066, dari Program Studi Teknik Informatika STITEK Bontang mengucapkan terima kasih atas perhatian Bapak dan Ibu penguji serta hadirin sekalian. Informasi institusi dapat diakses melalui laman resmi `stitek.ac.id`, dan kontak email akademik mahasiswa akan dilengkapi pada penanda yang tersedia. Waktu dan tempat selanjutnya saya kembalikan untuk sesi tanya jawab dan masukan penyempurnaan. Terima kasih.
