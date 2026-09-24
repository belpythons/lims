# Daftar Uji Browser — dijalankan di akhir

## Persiapan
- **Profil:** H2 (`application-h2.properties`)
- **Launch Config:** `blims-h2`
- **Port:** `8099`
- **Base URL:** `http://localhost:8099/blims`
- **Akun Uji:**
  - Login Admin: `admin` (kata sandi sesuai database/seeder, untuk verifikasi hak akses penuh & fitur input/edit/delete/upload)
  - Login Non-Admin: (misal akun analis / reviewer / user biasa) untuk verifikasi pembatasan hak akses ("hanya admin")

## Daftar Berkas Dummy yang Dibutuhkan
1. File PDF contoh laporan/metode/formulir (mis. dari folder `dummy file/` atau dokumen dummy lokal).
2. File Excel respons survei pelanggan Google Form (`.xlsx` atau `.xls` format 7 kolom kepuasan + 1 kolom umpan balik).
3. File dokumen Word/Excel/PDF pendukung (.docx / .xlsx / .pdf).

## Urutan Uji yang Disarankan
1. **Pemeriksaan Tampilan & Wrapper:** `FX-03` (uji wrap teks & elipsis di seluruh modul QMS).
2. **External Laboratory & Vendor:** `FX-01` (Subkontrak) $\rightarrow$ `FX-02` (Vendor Document Tracking).
3. **Quality Assurance (Audit & CSAT):** `QA-01` $\rightarrow$ `QA-02` $\rightarrow$ `QA-03` (Internal Audit) $\rightarrow$ `QA-04` (External Audit) $\rightarrow$ `QA-05` $\rightarrow$ `QA-06` (Customer Related & CSAT Analytics).
4. **Method & Standard:** `MS-01` (Metode Uji) $\rightarrow$ `MS-02` (Standar Acuan 5 Folder) $\rightarrow$ `MS-03` (Validasi Metode) $\rightarrow$ `MS-04` (Estimasi Ketidakpastian) $\rightarrow$ `MS-05` (Pembersihan Standar Eksternal & Redirection).

---

## FX-01 — Laboratorium Subkontrak: kolom tabel sesuai GAMBAR A
- [ ] Buka `http://localhost:8099/blims/qms/p/subkontrak`.
- [ ] Klik kartu tahun berjalan (mis. `Tahun 2026`).
- [ ] Verifikasi header tabel persis: `No.` · `Nama Perusahaan / Instansi` · `Alamat` · `No. Telp/Fax` · `Keterangan` · `Action`.
- [ ] Verifikasi teks panjang seperti nama panjang *Baristand Industri Samarinda* dan alamat *PT TÜV NORD Indonesia* membungkus ke bawah (wrap) dan tidak terpotong (ellipsis/clipping).
- [ ] (Login Admin) Klik tombol **Tambah Baris**, isi form dengan data dummy baru (mis. PT Lab Mandiri), pilih keterangan dari datalist, lalu klik **Simpan**. Pastikan baris bertambah.
- [ ] (Login Admin) Klik tombol **Edit** pada baris yang baru dibuat, ubah No. Telp, klik **Simpan**. Pastikan data ter-update.
- [ ] Klik tombol **Buka** pada salah satu baris. Di halaman detail per baris, pastikan pada form **Vendor Evaluation**, field *Alamat dan Nomor Telp.* terisi otomatis (prefilled) sesuai data baris.
- [ ] (Login Admin) Klik tombol **Hapus** pada baris yang baru ditambah. Pastikan baris terhapus.
- [ ] (Login Non-Admin) Buka halaman tahun, pastikan tombol **Tambah Baris**, **Edit**, dan **Hapus** tidak muncul.

---

## FX-02 — Vendor Document Tracking: tampilkan dokumen yang sudah di-submit di Subkontrak
- [ ] Buka `http://localhost:8099/blims/qms/p/vendor-document-tracking`.
- [ ] Pastikan tabel menampilkan dokumen manual (`QMS_VENDORDOC`) serta dokumen yang otomatis ditarik dari Subkontrak (berlabel hijau `Subkontrak` di bawah nama perusahaan).
- [ ] Verifikasi dokumen Subkontrak (seperti SOW, Invoice, Berita Acara dari PT Mutuagung Lestari / PT Sucofindo) memiliki tombol **Preview** dan **Download** yang berfungsi membuka/mengunduh berkas.
- [ ] Klik tautan **Subkontrak** pada baris dokumen otomatis. Pastikan browser diarahkan langsung ke halaman detail baris subkontrak (`/qms/subk/row/{rowId}`).
- [ ] Di halaman baris subkontrak (`/qms/subk/row/{rowId}`), pada kartu **Vendor Evaluation**, klik tombol **Cetak Evaluasi**. Pastikan terbuka halaman pratinjau cetak A4 FL/CTR.03.
- [ ] Di kartu **Vendor Evaluation**, klik **Unggah Berkas** pada slot *Berkas Vendor Evaluation (Bertanda Tangan)*, pilih file PDF dummy, lalu simpan.
- [ ] Kembali ke `http://localhost:8099/blims/qms/p/vendor-document-tracking`. Pastikan berkas *Vendor Evaluation* untuk vendor tersebut kini berstatus berkas terunggah lengkap dengan tombol Preview/Download.
- [ ] Uji filter tahun (mis. pilih `2025` atau `2026`), filter perusahaan, dan filter jenis dokumen (mis. pilih `SOW` atau `Vendor Evaluation`). Pastikan hasil filter mencakup kedua sumber data secara akurat.
- [ ] Pastikan nama file dan judul dokumen tidak terpotong (tidak ada elipsis di tengah kata).

---

## FX-03 — Nama dokumen / teks terpotong (elipsis) (NO 41)
- [ ] Buka `http://localhost:8099/blims/qms/subk/{id}` (mis. Tahun 2026).
  - Buka console browser (`F12`), jalankan:
    ```js
    [...document.querySelectorAll('main td, main .fn')].filter(e=>e.scrollWidth>e.clientWidth+1 && getComputedStyle(e).textOverflow==='ellipsis').length === 0
    ```
    Pastikan mengembalikan nilai `true` (0 sel terpotong).
  - Pastikan nama perusahaan panjang membungkus ke bawah tanpa elipsis (`...`).
- [ ] Buka `http://localhost:8099/blims/qms/subk/row/{id}`.
  - Verifikasi seluruh nama file checklist (SOW, Kuesioner, Surat Balasan, dll.) yang memiliki nama panjang membungkus secara rapi dan tidak berakhiran `...`.
- [ ] Buka `http://localhost:8099/blims/qms/p/vendor-document-tracking`.
  - Verifikasi nama perusahaan, nama dokumen, dan nama file panjang membungkus rapi.
- [ ] Buka `http://localhost:8099/blims/qms/kum/{id}` dan `http://localhost:8099/blims/krd/{id}`.
  - Verifikasi seluruh nama berkas dan judul rekaman ditampilkan penuh.
- [ ] Buka `http://localhost:8099/blims/qms/audit/{id}` dan `http://localhost:8099/blims/extaudit/{id}`.
  - Verifikasi seluruh nama berkas checklist dan tabel temuan ditampilkan penuh tanpa elipsis.
- [ ] Buka `http://localhost:8099/blims/qms/p/monthly-report` dan `http://localhost:8099/blims/qms/p/customer-survey`.
  - Verifikasi judul laporan bulanan dan survei pelanggan tidak terpotong.
- [ ] Uji responsivitas pada lebar 1400px (Desktop) dan 375px (Mobile viewport) untuk memastikan seluruh teks membungkus dan tabel tidak rusak.

---

## QA-01 — Internal Audit: Auditor isian panjang & header bisa diedit
- [ ] (Login Admin) Buka `http://localhost:8099/blims/qms/p/internal-audit`.
- [ ] Klik tombol **Buat Audit**.
  - Pastikan field **Auditor** berupa kotak isian panjang (`<textarea>`) dengan placeholder "Satu nama per baris, mis. 4 asesor".
  - Isi form:
    - Lingkup / Judul: `Uji Verifikasi QA-01 Metadata Audit`
    - Tahun: `2026`
    - Tgl. Pelaksanaan: pilih tanggal hari ini
    - Area / Bagian: `Laboratorium Pengujian dan Kalibrasi`
    - Auditor:
      ```
      Dr. Pratama (Lead Auditor)
      Ir. Santoso (Auditor Teknis)
      Novi S.Si (Auditor Sistem Mutu)
      Ferry A.Md (Anggota Asesor)
      ```
    - Standar Acuan: `ISO/IEC 17025:2017`
    - Catatan: `Testing audit metadata editable`
  - Klik **Buat Audit**.
- [ ] Di halaman detail audit yang baru dibuat (`/qms/audit/{id}`):
  - Verifikasi pada kartu header: nama ke-4 auditor/asesor tampil bertingkat per baris rapi (`white-space: pre-line`).
  - Verifikasi terdapat tombol **Edit Metadata** di sebelah status audit.
- [ ] Klik tombol **Edit Metadata**:
  - Pastikan modal Edit terbuka dan seluruh data sebelumnya terisi (prefilled).
  - Ubah judul menjadi: `Uji Verifikasi QA-01 Metadata Audit (REVISI JUDUL PANJANG TIDAK TERPOTONG)`
  - Ubah Standar Acuan menjadi: `ISO/IEC 17025:2017 & ISO 9001:2015`
  - Klik **Simpan Perubahan**.
- [ ] Verifikasi halaman me-refresh dengan notifikasi hijau, judul baru tampil lengkap tanpa terpotong, dan standar acuan ter-update.
- [ ] Gulir ke bawah ke bagian **Riwayat & Catatan Perubahan (Audit Log)**: pastikan terdapat entri log `Update` yang mencatat pembaruan metadata audit.
- [ ] (Login Non-Admin) Buka URL detail audit yang sama:
  - Pastikan tombol **Edit Metadata** tidak ditampilkan.

---

## QA-02 — Internal Audit: 6 dokumen checklist, hapus Agenda & Riwayat Berkas
- [ ] Buka halaman detail audit (`http://localhost:8099/blims/qms/audit/{id}`).
- [ ] Pada kartu **Checklist Internal Audit**:
  - Pastikan tertera "X dari 6 dokumen terpenuhi — sesuai PM/008 §4.2 & §5 Lampiran".
  - Verifikasi terdapat tepat 6 slot dokumen:
    1. Surat Undangan (`FL/ADK.05`)
    2. Agenda Internal Audit (tanpa kode formulir FL)
    3. Check List Internal Audit Mutu Laboratorium (`FL/ADK.02`)
    4. Laporan Temuan Ketidaksesuaian (`FL/ADK.01`)
    5. Daftar Status Tindakan Perbaikan dan Pencegahan (`FL/ADK.03`)
    6. Notulen Rapat & Daftar Hadir (`FL/FIL.01`)
- [ ] (Login Admin) Klik tombol **Unggah** pada slot *Agenda Internal Audit*:
  - Pilih file PDF dummy dari `dummy file/`.
  - Klik **Unggah**.
  - Verifikasi ring kelengkapan bertambah (+17% atau 1/6) dan slot Agenda Internal Audit berubah status menjadi terunggah (ikon centang hijau, tombol Preview/Download/Ganti muncul).
- [ ] Klik tombol **Preview** dan **Download** pada slot *Agenda Internal Audit* yang baru diunggah untuk memastikan berkas dapat dibuka dan diunduh.
- [ ] Pastikan **TIDAK ADA** kartu *Agenda Internal Audit* (tabel topik dan tombol Isi Agenda Baku / Tambah Agenda sudah hilang).
- [ ] Pastikan **TIDAK ADA** kartu *Riwayat Berkas Checklist* (hanya kartu Riwayat Laporan Audit dan Audit Log yang tetap ada).
- [ ] Buka `http://localhost:8099/blims/qms/p/internal-audit` (daftar audit):
  - Verifikasi bar kelengkapan atau badge persentase audit tersebut menghitung dari total 6 dokumen.

---

## QA-03 — Internal Audit: tabel Temuan persis GAMBAR 2
- [ ] Buka halaman detail audit (`http://localhost:8099/blims/qms/audit/{id}`).
- [ ] Pada kartu **Temuan Audit**:
  - Verifikasi **TIDAK ADA** baris info catatan "PM/008: koreksi atas temuan ditutup maks. 30 hari kerja...".
  - Verifikasi header tabel memiliki urutan persis:
    `No` · `Uraian` · `Jenis Temuan` · `Nama Bagian` · `PIC` · `Tgl Rencana` · `Tindakan Perbaikan Terbaru` · `Status` · `Aksi`
  - Verifikasi header "Wakil LPK" sudah tidak ada, digantikan dengan **PIC**.
- [ ] Klik salah satu header kolom (misal `Tgl Rencana` atau `Status`).
  - Pastikan urutan baris temuan berubah terurut (sorting fungsi).
- [ ] (Login Admin) Klik tombol **Tambah Temuan**:
  - Verifikasi pada modal Tambah Temuan **TIDAK ADA** field "Bukti Objektif / Evidence".
  - Pastikan pilihan status memuat: `Open`, `Dalam Tindakan`, `Memenuhi`, `Tidak Memenuhi`, `Closed` (tidak ada "In Progress").
  - Isi form: Uraian `Uji Temuan QA-03`, Klausul `7.5`, Area `Wet Lab`, Asesor `Ratu Ulfiati`, Jenis Temuan `Pengendalian Dokumen`, Status `Open`.
  - Klik **Simpan**.
- [ ] Pada baris temuan yang baru dibuat:
  - Verifikasi di kolom **Aksi** terdapat 3 tombol ikon rapi sejajar: Tindakan (konstruksi), Edit (pensil), Hapus (tong sampah).
  - Klik tombol **Tindakan Perbaikan** (ikon konstruksi).
  - Isi form tindakan perbaikan: Tanggal Tindakan `hari ini`, PIC `Aulia dan Ferry`, Analisis Penyebab `Salah prosedur lama`, Koreksi `Revisi formulir`, Tindakan Korektif `Sosialisasi SOP`, dan lampirkan berkas bukti dummy.
  - Klik **Simpan Tindakan**.
- [ ] Verifikasi di tabel temuan:
  - Kolom **PIC** kini menampilkan `Aulia dan Ferry`.
  - Kolom **Tindakan Perbaikan Terbaru** menampilkan blok *Analisis Penyebab*, *Koreksi*, *Tindakan Korektif*, dan tautan *Bukti* dengan ikon download yang berfungsi.
- [ ] Klik tombol **Ubah Temuan** (ikon edit pensil), ubah status menjadi `Dalam Tindakan`, lalu simpan. Verifikasi badge status berubah menjadi kuning `Dalam Tindakan`.

---

## QA-04 — External Audit: samakan dengan Internal Audit terbaru
- [ ] Buka `http://localhost:8099/blims/qms/p/external-audit` (daftar external audit).
- [ ] Verifikasi filter di atas tabel memuat filter dropdown: **Semua Tahun**, **Semua Status**, **Semua Badan**, dan **Semua Jenis Asesmen**.
- [ ] (Login Admin) Klik tombol **Buat Audit**:
  - Verifikasi field **Lead Assessor / Tim Asesor** berupa `textarea` multi-baris.
  - Verifikasi terdapat dropdown **Jenis Asesmen** (`Asesmen Awal`, `Surveillance`, `Asesmen Ulang / Reakreditasi`).
  - Isi form: Lingkup `Asesmen Reakreditasi KAN ISO/IEC 17025`, Tahun `2026`, Tgl Pelaksanaan `2026-10-15`, Badan Audit `KAN`, Jenis Asesmen `Surveillance`, Lead Assessor:
    ```
    Dr. Budi Santoso (Lead Assessor)
    Ir. Rahmat Hidayat (Technical Assessor)
    ```
    Skema `ISO/IEC 17025:2017`, Hasil `Direkomendasikan`, Status `Planned`.
  - Klik **Buat Audit**.
- [ ] Pada kartu ringkasan di daftar audit:
  - Verifikasi badge **Jenis Asesmen** (mis. `Surveillance`) muncul di bawah judul audit.
  - Verifikasi teks kelengkapan checklist tertulis `X/6 dokumen checklist` (bukan 5).
- [ ] Buka halaman detail audit eksternal tersebut (`http://localhost:8099/blims/qms/extaudit/{id}`):
  - Verifikasi di header terdapat tombol **Edit Metadata** (hanya untuk Admin/canWrite).
  - Verifikasi di baris metadata menampilkan: **Jenis Asesmen** (`Surveillance`) dan **Lead Assessor / Tim Asesor** tampil rapi tiap baris (tanpa terpotong / wrapping rapi).
- [ ] Klik tombol **Edit Metadata**:
  - Ubah Jenis Asesmen menjadi `Asesmen Ulang / Reakreditasi` dan tambahkan nama asesor ketiga `Siti Aminah M.Si`.
  - Klik **Simpan Perubahan**.
  - Verifikasi metadata terupdate langsung di halaman detail.
- [ ] Pada kartu **Checklist External Audit**:
  - Verifikasi terdapat 6 slot checklist termasuk slot kedua **Agenda External Audit**.
  - Coba unggah file dummy pada slot Agenda External Audit, pastikan ring persentase bertambah dan tombol preview/download berfungsi.
- [ ] Pastikan **TIDAK ADA** kartu berikut di halaman detail:
  - Kartu *Siklus Asesmen Ulang* (sudah dihapus)
  - Kartu *Memo* (sudah dihapus)
  - Kartu *Riwayat Berkas Checklist* (sudah dihapus)
- [ ] Pada kartu **Temuan Audit**:
  - Verifikasi tabel temuan memiliki 9 kolom GAMBAR 2: `No`, `Uraian`, `Jenis Temuan`, `Nama Bagian`, `PIC`, `Tgl Rencana`, `Tindakan Perbaikan Terbaru`, `Status`, `Aksi`.
  - Klik tombol **Tambah Temuan**, pastikan tidak ada field Bukti Objektif di modal dan pilihan status adalah 5 status standar (`Open`, `Dalam Tindakan`, `Memenuhi`, `Tidak Memenuhi`, `Closed`).
  - Tambahkan temuan, isi tindakan perbaikan (ikon konstruksi), dan ubah status temuan. Verifikasi kolom PIC, Tindakan Terbaru, dan Status tampil sesuai GAMBAR 2.
- [ ] (Login Non-Admin):
  - Buka halaman detail external audit, pastikan tombol *Buat Audit*, *Edit Metadata*, *Unggah Dokumen*, *Tambah Temuan*, dan kolom *Aksi* tidak muncul / terproteksi.

---

## QA-05 — Customer Related: halaman awal kartu per tahun
- [ ] Buka `http://localhost:8099/blims/qms/p/customer-feedback`.
- [ ] Verifikasi halaman utama menampilkan grid kartu per tahun (gaya Kaji Ulang Manajemen / Subkontrak), bukan tabel register umpan balik mentah.
- [ ] Verifikasi kartu tahun diurutkan secara menurun (mis. 2026, 2025, dst.).
- [ ] Pada kartu tahun yang sudah memiliki survei/data CSAT:
  - Verifikasi tampil judul survei, status survei (mis. `Published` / `Draft`), jumlah responden (mis. `12 responden`), rata-rata skor kepuasan, kategori mutu (`Excellent`/`Good`/`Moderate`/`Poor`), serta jumlah keluhan insidental.
  - Klik tombol **Buka**. Pastikan browser diarahkan ke halaman detail tahun `/qms/p/customer-feedback/year/{year}`.
- [ ] Pada kartu tahun yang belum memiliki survei:
  - Verifikasi badge status tertulis "Belum dibuat" / "Belum ada survei".
  - (Login Admin) Klik tombol **Buat & Isi**. Pastikan survei baru otomatis dibuat dan diarahkan ke halaman tahun tersebut.
- [ ] (Login Non-Admin):
  - Pastikan tombol **Buat & Isi** untuk tahun kosong tidak dapat diakses / diarahkan ke mode view-only.

---

## QA-06 — Customer Related: 1 halaman analisa, 3 grafik langsung & klasifikasi otomatis
- [ ] Buka `http://localhost:8099/blims/qms/p/customer-feedback/year/2026` (atau klik Buka pada tahun yang aktif).
- [ ] Verifikasi halaman merupakan **1 halaman penuh tanpa tab**:
  - Di atas: Kartu **Form** (link Google Form & unggah spreadsheet) di kiri, Kartu **Laporan** (laporan bertandatangan) di kanan.
  - Tidak ada tab "Kuesioner & Import", "Dashboard Analitik", "Umpan Balik", "Laporan & Memorandum".
  - Tidak ada tombol "Detail & Visualisasi".
- [ ] (Login Admin) Pada Kartu **Form**, simpan link Google Form dummy, lalu klik **Simpan Link**. Verifikasi link tersimpan.
- [ ] Pada Kartu **Form**, unggah file Excel respons Google Form (`.xlsx` dari `dummy file/` atau file contoh 59 respons):
  - Klik **Unggah & Analisa**.
  - Pastikan setelah unggah, halaman langsung me-refresh dan menampilkan analisa seketika tanpa perlu menekan tombol impor terpisah.
- [ ] Verifikasi seksi **Total Nilai** (GAMBAR 6):
  - Menampilkan kartu Rata-rata Skor (mis. `4.46 / 5.00` atau sesuai data).
  - Menampilkan kartu Kategori Mutu (`Excellent` hijau / `Good` toska / `Moderate` kuning / `Poor` merah) sesuai rentang GAMBAR 7.
- [ ] Verifikasi **Grafik 1** ("Satisfactory Level from all Parameters" — GAMBAR 2):
  - Tampil sebagai Horizontal Bar Chart untuk 7 parameter.
  - Sumbu X bernilai 1.00 s.d. 5.00.
  - Klik tombol **Unduh PNG** pada Grafik 1: pastikan berkas gambar `.png` berhasil terunduh ke komputer lokal.
- [ ] Verifikasi **Grafik 2** ("Trend of Satisfactory Level" — GAMBAR 3):
  - Tampil grafik tren lintas tahun dengan warna konsisten per parameter.
  - Klik tombol **Unduh PNG**: pastikan berkas `.png` terunduh.
- [ ] Verifikasi **Grafik 3** ("Feedback from Customer" — GAMBAR 4):
  - Kiri: Pie Chart "Positive Feedback" vs "Need Corrective Action".
  - Kanan: Donut Chart "Corrective Category Breakdown" (rincian sub-kategori korektif).
  - Klik tombol **Unduh PNG** pada kedua chart: pastikan terunduh.
- [ ] Pada tabel **Klasifikasi Umpan Balik & Tindak Lanjut (RTL)**:
  - Pastikan responden terklasifikasi otomatis (`Positif` hijau / `Korektif` merah) dengan sub-kategori terisi.
  - (Login Admin) Klik tombol **Edit** pada salah satu baris responden:
    - Ubah Klasifikasi menjadi `Korektif`, pilih Sub-Kategori `Reporting`, isi PIC `Analis Lab`, isi No. Form RTL `RTL-2026-TEST`, centang *Wajibkan Tindak Lanjut*.
    - Klik **Simpan Klasifikasi**.
    - Verifikasi baris tersebut berubah menjadi `Manual` dan nilai tersimpan.
  - Unggah ulang file spreadsheet yang sama: pastikan baris yang di-override `Manual` tadi **tidak tertimpa** kembali ke nilai otomatis.
- [ ] Pada seksi paling bawah **Catatan Keluhan & Umpan Balik Khusus (Insidental)**:
  - Verifikasi seksi berada dalam accordion yang bisa dibuka/tutup (`<details>`).
  - Klik tombol **Catat Feedback**, isi formulir keluhan insidental dummy, klik **Simpan**.
  - Pastikan data keluhan muncul di tabel bawah tahun tersebut dan KPI keluhan terhitung akurat.
- [ ] (Login Non-Admin):
  - Buka halaman tahun yang sama: pastikan tombol form link, unggah spreadsheet/laporan, tombol edit klasifikasi voice, dan tombol catat feedback tersembunyi / terproteksi.

---

## MS-01 — Metode Uji: filter kolom, No. Terbit, Status & input admin saja
- [ ] Buka `http://localhost:8099/blims/qms/p/metode-uji`.
- [ ] Klik salah satu jenis dokumen, misal **TKI** (`/qms/metode/TKI`).
- [ ] Klik salah satu laboratorium, misal **Gas Laboratory** (`/qms/metode/TKI/gas`).
- [ ] Verifikasi susunan header kolom tabel:
  `No.` · `No. Dokumen` · `Judul Dokumen` · `Revisi` · `No. Terbit` · `Tgl Terbit` · `Keterangan` · `Status` · `Berkas & Aksi`.
- [ ] Verifikasi tepat di bawah header kolom terdapat baris input filter (`tr.flt`):
  - Ketik kata kunci (misal `GAS` atau `C4`) pada input filter No. Dokumen: pastikan tabel menyaring baris secara instan.
  - Ketik kata kunci pada filter Judul Dokumen: pastikan baris tersaring dan judul panjang tetap membungkus rapi (wrap tanpa terpotong).
  - Pilih Status `Withdrawn` pada dropdown filter: pastikan hanya baris berstatus Withdrawn yang tampil.
  - Reset / kosongkan semua filter: pastikan seluruh baris kembali tampil lengkap.
- [ ] (Login Admin):
  - Pastikan form **Tambah** di atas tabel tampil dengan field No. Dokumen, Judul Dokumen, Revisi, No. Terbit, Tgl. Terbit, Keterangan, dan Status.
  - Isi form: No. Dokumen `C4.1.1-99/BP32/2026`, Judul `Pengujian Khusus QA-MS01`, Revisi `1`, No. Terbit `2`, Tgl. Terbit `24/09/2026`, Keterangan `Uji Metode Dummy`, Status `Active`.
  - Klik **Tambah**. Pastikan baris baru bertambah di tabel dengan No. Terbit `2` dan badge status `Active` (hijau).
  - Pada baris baru tsb, klik tombol **Edit**:
    - Modal Edit terbuka dengan data prefilled.
    - Ubah Status menjadi `Withdrawn` dan No. Terbit menjadi `3`.
    - Klik **Simpan Perubahan**.
    - Pastikan badge status baris berubah menjadi `Withdrawn` (merah) dan No. Terbit terupdate.
  - Coba unggah file dummy pada kolom Berkas: pastikan tombol Preview & Download berfungsi.
  - Klik tombol **Hapus** pada baris tsb: pastikan baris terhapus.
- [ ] (Login Non-Admin):
  - Buka halaman `/qms/metode/TKI/gas`.
  - Pastikan form **Tambah**, tombol **Edit**, tombol **Hapus**, dan tombol **Unggah** berkas tidak tampil.
  - Tombol **Preview** dan **Download** berkas tetap dapat diakses.

---

## MS-02 — Standar Acuan: 5 folder (SNI, ASTM, GPA, SM, ISO) bergaya tabel TKI
- [ ] Buka `http://localhost:8099/blims/qms/p/standar-acuan`.
- [ ] Verifikasi halaman menampilkan **5 kartu folder**:
  - `SNI` (Standar Nasional Indonesia)
  - `ASTM` (American Society for Testing and Materials)
  - `GPA` (Gas Processors Association)
  - `SM` (Standard Methods)
  - `ISO` (International Organization for Standardization)
  Beserta counter jumlah dokumen terdaftar di tiap folder.
- [ ] Klik folder **ASTM** (`http://localhost:8099/blims/qms/acuan/ASTM`):
  - Verifikasi judul halaman: "Daftar Standar Acuan - ASTM (American Society for Testing and Materials)".
  - Verifikasi tabel register memiliki 9 kolom:
    `No.` · `No. Dokumen` · `Judul Dokumen` · `Revisi` · `No. Terbit` · `Tgl Terbit` · `Keterangan` · `Status` · `Berkas & Aksi`.
- [ ] Uji baris filter kolom (`tr.flt`):
  - Ketik `D1945` pada filter No. Dokumen: pastikan tabel menyaring baris secara instan.
  - Ketik kata kunci pada filter Judul Dokumen: pastikan judul panjang membungkus rapi tanpa terpotong (NO 41).
  - Pilih Status `Active` atau `Withdrawn` pada dropdown filter: pastikan baris tersaring sesuai status.
  - Kosongkan filter: seluruh data kembali tampil.
- [ ] Klik tombol **Preview** dan **Download** pada baris dokumen yang memiliki berkas terunggah: pastikan dokumen dapat dibuka dan diunduh.
- [ ] (Login Admin):
  - Pastikan formulir **Tambah** di atas tabel tampil.
  - Isi data: No. Dokumen `ASTM D7833-20`, Judul `Standard Test Method for Determination of Hydrocarbons in Natural Gas by GC`, Revisi `2020`, No. Terbit `1`, Tgl Terbit `01/06/2020`, Keterangan `Uji Gas Tambahan`, Status `Active`.
  - Klik **Tambah**. Pastikan baris bertambah di tabel.
  - Klik tombol **Edit** pada baris yang baru ditambah:
    - Modal Edit terbuka dengan data prefilled.
    - Ubah No. Terbit menjadi `2` dan Status menjadi `Withdrawn`.
    - Klik **Simpan Perubahan**.
    - Pastikan data terupdate di tabel dengan badge `Withdrawn` merah.
  - Klik tombol **Unggah** berkas pada baris tersebut, pilih file PDF dummy: pastikan berkas tersimpan dan tombol Preview/Download muncul.
  - Klik tombol **Hapus** pada baris tersebut: pastikan baris terhapus.
- [ ] (Login Non-Admin):
  - Buka `http://localhost:8099/blims/qms/acuan/ASTM`.
  - Pastikan formulir **Tambah**, tombol **Edit**, tombol **Hapus**, dan formulir **Unggah** berkas tidak muncul.
  - Tombol **Preview** dan **Download** tetap dapat diakses.
- [ ] Uji folder lain: buka `SNI`, `GPA`, `SM`, dan `ISO` untuk memastikan struktur tabel dan filter berfungsi seragam di semua folder.

---

## MS-03 — Verifikasi & Validasi Metode: tabel isian admin + unggah report
- [ ] Buka `http://localhost:8099/blims/qms/p/validasi-metode`.
- [ ] Verifikasi di bagian atas terdapat **3 kartu KPI**:
  - `TOTAL PARAMETER UJI` (mis. 20)
  - `SUDAH ADA VERIFIKASI/VALIDASI` (mis. 14)
  - `BELUM ADA VERIFIKASI/VALIDASI` (mis. 6)
- [ ] Verifikasi header tabel memiliki susunan kolom:
  `No.` · `Bidang Pengujian` · `Bahan Uji` · `Nama Parameter` · `Satuan` · `Metode` · `Report Verifikasi / Validasi` · `Aksi`.
- [ ] Verifikasi baris filter kolom (`tr.flt`):
  - Ketik `Gas` pada filter Bidang: pastikan hanya bidang Gas Lab yang tampil.
  - Ketik `LNG` pada filter Bahan: pastikan hanya bahan LNG yang tampil.
  - Ketik `Hidrokarbon` pada filter Parameter: pastikan nama parameter panjang membungkus rapi (NO 41).
  - Pilih `Sudah Ada Report` pada dropdown filter report: pastikan hanya baris dengan berkas report aktif yang tampil.
  - Pilih `Belum Ada Report`: pastikan hanya baris berbadge "Belum ada" yang tampil.
  - Kosongkan filter: seluruh baris kembali tampil.
- [ ] Klik tombol **Preview** dan **Download** pada baris parameter yang memiliki report: pastikan file PDF report terbuka dan terunduh dengan benar.
- [ ] (Login Admin):
  - Pastikan form **Tambah** di atas tabel tampil dengan field Bidang Pengujian, Bahan Uji, Nama Parameter, Satuan, Metode, dan Keterangan.
  - Isi form: Bidang `Gas Laboratory`, Bahan `Natural Gas Uji Coba`, Nama Parameter `Merkuri Trace Analysis`, Satuan `ug/Nm3`, Metode `ASTM D5954-20`, Keterangan `Uji Validasi Tambahan`.
  - Klik **Tambah**. Pastikan baris bertambah di tabel dan KPI `TOTAL PARAMETER UJI` serta `BELUM ADA VERIFIKASI/VALIDASI` bertambah (+1).
  - Pada baris baru tsb, klik tombol **Edit**:
    - Modal Edit terbuka dengan data prefilled.
    - Ubah Satuan menjadi `ng/L` dan Keterangan menjadi `Revisi Keterangan`.
    - Klik **Simpan Perubahan**.
    - Pastikan data terupdate di tabel.
  - Pada baris baru tsb, klik formulir **Unggah** di kolom Aksi, pilih file PDF dummy, klik **Unggah**:
    - Pastikan berkas tersimpan, tombol Preview & Download muncul, dan KPI `SUDAH ADA VERIFIKASI/VALIDASI` bertambah (+1) sementara `BELUM ADA VERIFIKASI/VALIDASI` berkurang (-1).
  - Klik tombol **Hapus** pada baris tsb:
    - Muncul dialog konfirmasi "Hapus parameter ini? Parameter ini dan seluruh laporannya (baik Verifikasi/Validasi maupun Ketidakpastian) akan dihapus."
    - Klik OK. Pastikan baris terhapus dan KPI kembali berkurang.
- [ ] (Login Non-Admin):
  - Buka `http://localhost:8099/blims/qms/p/validasi-metode`.
  - Pastikan form **Tambah**, tombol **Edit**, tombol **Hapus**, dan form **Unggah** berkas tidak tampil.
  - Tombol **Preview** dan **Download** tetap dapat diakses.

---

## MS-04 — Estimasi Ketidakpastian: tabel isian admin + unggah report
- [ ] Buka `http://localhost:8099/blims/qms/p/ketidakpastian`.
- [ ] Verifikasi di bagian atas terdapat **3 kartu KPI**:
  - `TOTAL PARAMETER UJI` (mis. 20)
  - `SUDAH ADA ESTIMASI KETIDAKPASTIAN` (mis. 10)
  - `BELUM ADA ESTIMASI KETIDAKPASTIAN` (mis. 10)
- [ ] Verifikasi daftar parameter uji yang tampil persis sama dengan yang ada di menu *Verifikasi & Validasi Metode* (`/qms/p/validasi-metode`).
- [ ] Verifikasi header kolom ke-7 tertulis **Report Ketidakpastian** (bukan Report Verifikasi/Validasi).
- [ ] Verifikasi baris filter kolom (`tr.flt`) berfungsi menyaring Bidang, Bahan, Nama Parameter, Satuan, Metode, dan Status Report Ketidakpastian.
- [ ] Verifikasi independensi slot report:
  - Cari parameter yang memiliki report di Validasi Metode tapi belum di Estimasi Ketidakpastian: pastikan di halaman ini statusnya bertuliskan badge abu-abu "Belum ada".
  - (Login Admin) Unggah file PDF report ketidakpastian pada baris tersebut: pastikan berkas tersimpan dan tombol Preview/Download muncul.
  - Buka kembali `http://localhost:8099/blims/qms/p/validasi-metode`: pastikan berkas laporan validasi pada baris tersebut tetap utuh dan tidak terpengaruh.
- [ ] (Login Admin):
  - Uji penambahan parameter baru dari formulir di atas halaman `/qms/p/ketidakpastian`.
  - Pastikan parameter baru langsung muncul di kedua menu (`/qms/p/ketidakpastian` dan `/qms/p/validasi-metode`).
  - Uji tombol **Edit** parameter dari modal.
  - Uji tombol **Hapus** parameter: pastikan konfirmasi penghapusan muncul dan parameter terhapus dari kedua menu beserta seluruh laporannya.
- [ ] (Login Non-Admin):
  - Buka `http://localhost:8099/blims/qms/p/ketidakpastian`.
  - Pastikan formulir **Tambah**, tombol **Edit**, tombol **Hapus**, dan formulir **Unggah** berkas tidak muncul.
  - Tombol **Preview** dan **Download** tetap dapat diakses.

---

## MS-05 — Hapus menu Daftar Standar Eksternal & Migrasi ke Standar Acuan
- [ ] Buka `http://localhost:8099/blims/qms`.
- [ ] Periksa navbar / menu samping kategori **Method & Standard**:
  - Pastikan submenu **Daftar Standar Eksternal** sudah tidak ada.
  - Pastikan hanya ada 4 submenu:
    1. Metode Uji (Test Method)
    2. Standar Acuan (Reference Standard)
    3. Validasi & Verifikasi Metode
    4. Estimasi Ketidakpastian
- [ ] Ketik URL lama di address bar browser: `http://localhost:8099/blims/qms/p/standar-eksternal`.
  - Pastikan halaman otomatis me-redirect ke `http://localhost:8099/blims/qms/p/standar-acuan` (tidak menampilkan 404 atau halaman kosong).
- [ ] Buka folder-folder di Standar Acuan (misal `ASTM`, `SNI`, `GPA`, `SM`, `ISO`):
  - Pastikan data standar eksternal yang sebelumnya ada telah muncul di folder yang sesuai dengan status `Active` (jika dulu Berlaku) atau `Withdrawn` (jika dulu Digantikan/Ditarik).
  - Pastikan berkas lampirannya dapat dibuka lewat tombol **Preview** dan **Download**.




