# Pemahaman Konteks, Batasan, dan Hipotesis Penelitian LIMS

Dokumen ini merangkum pemahaman awal terhadap ruang lingkup riset, aturan integritas, hipotesis masalah, kandidat judul Tugas Akhir, serta temuan awal repositori *Laboratory Information Management System* (LIMS) sebelum pelaksanaan riset lanjutan, penyusunan proposal, dan pembuatan *pitch deck*.

---

## 1. Ringkasan Target Luaran

Pekerjaan Tugas Akhir atas nama **Belva Pranama Sriwibowo** (NIM **202312066**, Program Studi Teknik Informatika, Sekolah Tinggi Teknologi Bontang / STITEK, tahun pengajuan **2026**, pembimbing **Rianindya Chandra Hardika, S.T., M.Eng.**, NUPTK **6861772673130322**) mencakup tiga target utama yang saling terhubung:

1. **Riset Ulang Terverifikasi (Fase 1–7)**: pemetaan fitur aktual berbasis kode sumber (`01-peta-fitur-aplikasi.md`), penghitungan ulang metrik proyek, tinjauan pustaka berverifikasi API (`referensi/*` dan `02-tinjauan-literatur-catatan.md`, target 35–50 referensi tahun 2016–2026, minimal 60% artikel jurnal/prosiding, minimal 8 jurnal Sinta), pengumpulan minimal 60 keluhan pengguna LIMS *verbatim* (`03-keluhan-pengguna.csv`, rekap, dan grafik), analisis pasar dan segmentasi skala CV hingga *enterprise* (`04-pasar-vendor-segmentasi.md`), matriks keterlacakan dan *gap analysis* (`05-matriks-keterlacakan.md`), minimal 6 studi kasus sebelum–sesudah (`06-studi-kasus.md`), serta peta jalan pengembangan lanjutan dan ringkasan eksekutif (`07-future-development.md`, `08-ringkasan-eksekutif.md`).
2. **Proposal Tugas Akhir STITEK Bontang (`proposal/`)**: disusun melalui alur *markdown* (`naskah/*.md`) ke berkas `.docx` dan `.pdf` dengan format Buku Panduan Tugas Akhir STITEK revisi 2021 yang disisipi bagian Tinjauan Literatur serta Penelitian Terdahulu dan *State of the Art* (SOTA). Spesifikasi teknis meliputi kertas A4, huruf *Times New Roman* 12 pt, spasi ganda pada isi utama (spasi 1 pada tabel, keterangan gambar/tabel, dan daftar pustaka), margin atas 4 cm, kiri 4 cm, bawah 3 cm, kanan 3 cm, indentasi alinea 1 cm, daftar pustaka gaya IEEE terurut sesuai kemunculan pertama, jadwal penelitian 3 Agustus–30 November 2026, serta kelulusan seluruh pemeriksaan skrip kepatuhan otomatis.
3. ***Pitch Deck* Presentasi (`pitch-deck/`)**: presentasi berjumlah 14 *slide* untuk durasi ±20 menit bagi audiens penguji dan calon klien, dibangun dengan menyalin serta memodifikasi *template* resmi perusahaan berdesain krem-oranye-hitam (*DM Serif Display* dan *Open Sauce*), dilengkapi *speaker notes* per *slide* serta naskah lisan berpenanda waktu kumulatif (`naskah-pitch-20-menit.md`).

---

## 2. Aturan Keras yang Mengikat

Seluruh proses riset dan penulisan tunduk pada enam batasan mutlak:

1. **Nol Halusinasi Referensi & Kejujuran Bacaan**: setiap rujukan wajib memiliki DOI, URL, atau ISBN yang teresolusi langsung melalui API penerbit/akademik (*Crossref*, *OpenAlex*, *DOAJ*, *Unpaywall*). Klaim metode atau hasil terperinci hanya boleh dikutip dari artikel yang teks lengkap *open-access*-nya berhasil diunduh secara legal (`referensi/pdf/`); sumber berbayar (`metadata-only/`) tidak boleh diekstrapolasi dari abstrak atau cuplikan pencarian web, dan situs bajakan dilarang keras.
2. **Nol Kutipan Palsu**: setiap entri keluhan pengguna wajib berupa kutipan *verbatim* disertai URL spesifik dan tanggal akses (`YYYY-MM-DD`). Situs yang memblokir akses otomatis dicatat pada `riset/log-akses.md` dan diganti sumber primer yang dapat diakses sah.
3. **Anonimisasi Lokasi & Entitas (Nol Kebocoran)**: lokasi penelitian wajib ditulis sebagai **"Laboratorium sebuah perusahaan pengolahan gas alam cair (LNG) di Bontang, Kalimantan Timur"**. Sistem lama **PODS** diperbolehkan disebut sesuai arahan kerja, sedangkan nama perusahaan, singkatannya, alamat peladen, *port* internal, surel kantor, nama pegawai/kontributor di transkrip/survei, serta nama berkas bermerek lama wajib disamarkan menjadi `"Analis A"`, `"Supervisor B"`, `"Anggota Tim 1/2/3"`, atau `"Pelanggan Departemen Operasi"`.
4. **Fakta Aplikasi Berasal dari Kode**: klaim keberadaan fitur harus merujuk berkas kode sumber, baris, *template*, atau rute URL yang diverifikasi langsung di `src/`. Fitur yang belum selesai atau dinonaktifkan melalui *feature flag* wajib dilabeli `"Parsial"` atau `"Rencana"`/`"direncanakan"`.
5. **Kunci Cakupan Repositori**: direktori `src/`, `sql/`, `pom.xml`, `PROMPT-EKSEKUSI.md`, dan `acuan-kp/` tidak boleh diubah. Seluruh keluaran ditempatkan di `docs/tugas-akhir/`.
6. **Orisinalitas Prosa Akademik**: seluruh naskah ditulis dalam Bahasa Indonesia baku ragam pasif dengan istilah asing dicetak *miring*, tanpa menyalin atau memarafrasekan prosa dari `acuan-kp/` maupun dokumentasi repositori.

---

## 3. Hipotesis Masalah Inti

Berdasarkan telaah awal atas dokumen internal repositori—yakni catatan rapat perencanaan 20 Agustus 2026, dokumen alur analisis gas kromatografi (GC) 26 Agustus 2026, dan laporan survei kepuasan pelanggan tahun 2025—ditemukan indikasi kuat bahwa proses pengelolaan data pengujian di laboratorium masih terfragmentasi. Sistem lama **PODS** menurut penuturan `Anggota Tim 3` pada rapat 20 Agustus 2026 *"hanya mengubah catatan fisik jadi catatan digital"* dan terputus pada penerbitan nomor tiket permintaan tanpa merangkai alur preparasi, pengujian, validasi, hingga pelaporan.

Pada sisi instrumen, data hasil uji kromatografi gas sebelumnya didaftarkan secara datar sebagai sebelas parameter terpisah setara pH, sementara dua injeksi ulangan (*Running 1* dan *Running 2*) dirata-ratakan secara manual di luar sistem sebelum disalin ulang. Kondisi ini diperkuat hasil survei kepuasan pelanggan tahun 2025 (59 responden; skor rata-rata 4,51/5,00), yang mencatat 45% umpan balik bersifat korektif dengan porsi tertinggi pada aspek **Pelaporan (18%)** dan **Komunikasi (14%)**. Pelanggan melaporkan waktu tunggu sekitar 3 jam pada pengujian *gasing-up* kapal, keterlambatan unggah Laporan Hasil Uji (LHU), ketiadaan batas spesifikasi minimum–maksimum di tabel hasil, ketidakmampuan sistem baru `PODS` menarik rentang tanggal analisis gas/LNG secara serentak, serta ketiadaan notifikasi cepat untuk hasil *out-of-specification* (OOS).

Atas dasar bukti awal tersebut, dirumuskan hipotesis masalah inti: **perpindahan data hasil uji secara manual melalui banyak perantara (instrumen ke kertas/lembar sebar, lalu ke sistem lama dan dokumen LHU) memicu risiko kesalahan transkripsi, memperpanjang *turnaround time* (TAT), menghilangkan visibilitas status sampel secara *real-time*, serta melemahkan ketertelusuran jejak audit menurut standar ISO/IEC 17025:2017 (klausul 7.5, 7.11, dan 8.4)**. Pola masalah yang sama dialami oleh laboratorium skala kecil/CV hingga *enterprise*, dengan perbedaan utama pada volume transaksi dan tingkat ketatnya kepatuhan regulasi.

---

## 4. Tiga Kandidat Judul Tugas Akhir

Mengacu pada keputusan ruang lingkup yang memfokuskan kebaruan pada satu modul unggulan dalam payung **LIMS modular yang dapat diskalakan dari skala CV/laboratorium kecil hingga *enterprise***, diajukan tiga kandidat judul (masing-masing ≤ 20 kata) sebagai berikut:

| Urutan Bawaan | Fokus Modul Unggulan | Rumusan Kandidat Judul | Jumlah Kata |
|---|---|---|---|
| **1 (Utama)** | Integrasi Instrumen GC | *Integrasi Otomatis Data Kromatografi Gas pada Laboratory Information Management System Modular Skala CV hingga Enterprise untuk Menekan Kesalahan Transkripsi* | **19 kata** |
| **2** | Manajemen Inventori | *Manajemen Inventori Laboratorium Berbasis FEFO, RFID, dan Asisten AI pada Laboratory Information Management System Modular Skala CV hingga Enterprise* | **19 kata** |
| **3** | Alur Persetujuan & LDAP | *Alur Persetujuan Berjenjang Berbasis LDAP pada LIMS Modular Skala CV hingga Enterprise untuk Memangkas Turnaround Time Pengujian* | **17 kata** |

Penetapan peringkat akhir antar-ketiga kandidat akan diuji secara objektif pada Fase 5 berdasarkan frekuensi keluhan di literatur/pasar, kematangan implementasi di kode sumber, ketersediaan data evaluasi, serta posisi kebaruannya terhadap *State of the Art*.

---

## 5. Temuan Awal, Risiko, dan Hal yang Perlu Dipastikan

Pemeriksaan awal terhadap berkas repositori dan *template* presentasi mengungkap sejumlah temuan penting dan risiko yang perlu dikelola:

1. **Ketidaksinkronan Dokumentasi Lama dengan Kode Aktual**: dokumen lama seperti `docs/STRUKTUR.md` dan `docs/ROADMAP.md` masih mencantumkan penamaan paket serta prefiks kelas lama, konfigurasi awal berbasis H2, serta integrasi data kepegawaian HR (*Oracle HR `POS_REPORT_TO`*). Pada kode terkini (`commit 01468ec` dan sebelumnya), paket telah dimigrasi ke `com.lims.laboratory.lims` dengan prefiks kelas `Lims*`, basis data *default* beralih ke Oracle XE (`ddl-auto=validate`, profil `h2` tetap tersedia untuk pengembangan lokal), integrasi HR dicabut (`HrisPersonelClientBuntu`), modul *Environment Control* (`/env`) dan *Library* (`/library`) dikunci sementara melalui `LimsModulKosongFilter`, dan rute `/rfid` dialihkan ke stasiun *self-service* (`/inv/self-service`). Seluruh klaim dalam riset wajib mengikuti kode terkini, bukan dokumentasi lama.
2. **Karakteristik *Template Pitch Deck***: berkas *template* berukuran 50,8 × 28,575 cm (rasio 16:9, 11 *slide* bertata letak `Blank`) memakai *font* tertanam *DM Serif Display* dan *Open Sauce* serta palet `#F5F2E7`, `#FAA824`, `#000000`, dan `#555555`. Teks di dalamnya banyak terpecah ke dalam *run* berukuran satu atau beberapa karakter, sehingga pada Fase 9 wajib dilakukan penggabungan *run* ke `p.runs[0]` serta pembersihan menyeluruh atas seluruh teks *placeholder* bawaan.
3. **Keterbatasan Data Pengukuran Lapangan (`[BUTUH INPUT]`)**: data kuantitatif TAT sebelum–sesudah penerapan LIMS serta skor *System Usability Scale* (SUS) belum tersedia di repositori sehingga dalam proposal harus dinyatakan jujur sebagai metrik rencana evaluasi (bukan angka rekaan). Ketersediaan logo resmi STITEK untuk sampul proposal juga perlu diverifikasi saat kompilasi dokumen.
4. **Anomali Data pada Laporan Survei CSAT 2025**: pada halaman 4 dokumen PDF laporan survei pelanggan 2025, teks berbahasa Indonesia dan grafik *Figure-3* mencantumkan porsi umpan balik korektif Komunikasi sebesar **14%**, sedangkan paragraf terjemahan bahasa Inggris di halaman yang sama tertulis `43%`. Nilai **14%** ditetapkan sebagai rujukan sah karena konsisten dengan visualisasi grafik.
5. **Risiko Akses Eksternal dan Kepatuhan Anonimisasi**: beberapa situs ulasan perangkat lunak berpotensi membatasi pengumpulan otomatis, dan berkas mentah repositori memuat nama entitas/pegawai. Mitigasinya dilakukan melalui pencatatan pada `riset/log-akses.md`, penggunaan sumber primer terbuka yang sah, serta pemindaian kata terlarang secara otomatis sebelum tahap akhir.
