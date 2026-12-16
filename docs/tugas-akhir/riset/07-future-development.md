# Peta Jalan Pengembangan Lanjutan (*Future Development*) — Now / Next / Later

Peta jalan ini diturunkan secara sistematis dari hasil *gap analysis* (`05-matriks-keterlacakan.md`), catatan terbuka pada `docs/ROADMAP.md` dan `docs/RECENT-UPDATES.md`, kebutuhan operasional gas rutin (`docs/laporan/ALUR-GAS-GC.md`), serta prasyarat komersialisasi kemasan **Lite / Pro / Enterprise** (`04-pasar-vendor-segmentasi.md` §4.1). Setiap butir dikaitkan langsung dengan bukti keluhan pengguna (`Kxx`) dan/atau pustaka ilmiah terverifikasi pada `referensi/terverifikasi.json`.

---

## Ringkasan Peta Jalan Lintas Horison

| Horison | Fokus Strategis | Target Segmen | Butir Utama |
|---|---|---|---|
| **NOW** *(0–3 Bulan)* | Penutupan *gap* operasional lab aktif, evaluasi empiris Proposal TA, dan pengaktifan fitur yang sudah hampir selesai | Lokasi penelitian (*Enterprise*) & fondasi *Lite/Pro* | Evaluasi *Black-box*/SUS/TAT, *Bulk Report* Gas Rutin, Bundel Luring QuaggaJS & Kueri `children(M_TRX)`, Penanda Kompetensi di Alokasi, Aktivasi Modul `env` & `library` |
| **NEXT** *(3–9 Bulan)* | Penguatan keamanan otorisasi, tata kelola persetujuan non-HR, keabsahan hukum LHU, dan kesiapan basis data komersial bebas lisensi | *Enterprise* & komersialisasi **LIMS Pro / Lite** | RBAC Granular `hasAction` + CSRF, Delegasi Peran Berbatas Waktu, Rantai Atasan Non-HR, Tanda Tangan Digital LHU, Adaptor Migrasi PostgreSQL & Uji WebLogic |
| **LATER** *(9–18+ Bulan)* | Modernisasi tumpukan inti, skalabilitas *cloud multi-tenant*, konektivitas alat non-GC, dan kapabilitas *LIMS 4.0* | Skala CV (*Shared SaaS*) hingga *Enterprise* Multi-Lab | Migrasi Spring Boot 3 / Java 17+, Arsitektur *Multi-Tenant* SaaS, Konektor Instrumen Non-GC & REST API/ELN, Aplikasi Pendamping *Mobile*/Tablet & Gerbang RFID, Analitik Mutu & AI Lintas Modul |

---

## 1. NOW (Jangka Pendek: 0–3 Bulan — Penyelesaian Operasional & Evaluasi Empiris)

1. **Evaluasi Fungsional (*Black-Box*), Kegunaan (*SUS*), dan *Turnaround Time* (TAT) Empiris**
   - **Latar Belakang & Bukti**: Keluhan keterlambatan hasil (`K01`, `K02`, `K10`) serta antarmuka yang sempat membingungkan (`K18`, `K20`, `K24`, `K30`) menuntut bukti kuantitatif pasca-implementasi di lapangan. Sesuai `[@lorincz2026]` *(Sumber Penuh)*, pengujian *usability* dan SUS wajib diukur langsung pada sistem produksi nyata agar mencerminkan pengalaman pengguna sesungguhnya.
   - **Tindakan Teknis**: Menjalankan skenario *Black-box testing* (`[@mahendra2022]`; `[@valerian2025]`; `[@syahrohim2026]`), survei SUS terhadap analis dan supervisor (target $\text{SUS} \ge 68$, `[@lewis2018]`; `[@fachrimunandar2025]`), serta pengukuran komparatif TAT dan jumlah kesalahan transkripsi sebelum *vs* sesudah memakai modul GC (`[@kaushik2018]`; `[@white2021]`; `[@guru2025]`).

2. ***Bulk Report* Satu Putaran Gas Rutin & Kelengkapan Master Spesifikasi Gas**
   - **Latar Belakang & Bukti**: Pelanggan teknik mengeluhkan ketidakmampuan sistem menarik hasil analisis gas/LNG lintas rentang waktu secara serentak (`K09`) serta absennya batas spesifikasi min–maks (`K04`, `K05`). Dokumen `docs/laporan/ALUR-GAS-GC.md` §5–6 mencatat bahwa pembuatan laporan satu tabel penuh lintas 7 titik *stream* gas masih tertahan menunggu jawaban resmi lab mengenai daftar senyawa baku, batas spesifikasi, satuan HHV, jadwal shift gas, dan kebijakan nilai senyawa tidak terdeteksi (`0` *vs* tanda khusus).
   - **Tindakan Teknis**: Melengkapi master `LimsSpecTitik` dan jadwal rutin gas (`LimsGasSeeder`) bersama pihak lab, lalu membangun halaman rekap satu putaran gas rutin di bawah `/laboratory/reporting` dan `/laboratory/routine-result`.

3. **Bundel Luring Pustaka Kamera *QuaggaJS* & Optimalisasi Kueri Stok `INV_TRX`**
   - **Latar Belakang & Bukti**: Pada `docs/RECENT-UPDATES.md` (23 Sep 2026), input *barcode* manual telah berjalan namun pemindaian via kamera peramban belum aktif karena pustaka *QuaggaJS* belum dibundel ke aset statis lokal; selain itu, penghitungan stok masih memuat seluruh baris `M_TRX` lalu menyaring di Java. Kebutuhan perangkat *tablet* di gudang (`K18`) dan keluhan selisih stok manual (`K66`, `[@salinas2026]`, `[@denovya2026]`) menuntut pemindaian cepat tanpa ketergantungan internet (`K63`).
   - **Tindakan Teknis**: Membundel `quagga.min.js` ke `src/main/resources/static/js/` agar bebas peladen CDN eksternal, serta mengganti pemanggilan `LimsService.masters(M_TRX)` pada kalkulasi stok dengan `children(module, parentId)` di lapisan SQL.

4. **Penandaan Kompetensi Personel pada Layar Alokasi Analis (`N18`)**
   - **Latar Belakang & Bukti**: Pada `K17` (Transkrip Bagian 9), analis dan supervisor menegaskan bahwa saat mendisposisikan sampel, sistem harus memeriksa apakah analis tersebut telah mengantongi sertifikasi kompetensi metode uji terkait sesuai klausul 6.2 SNI ISO/IEC 17025:2017 (`[@bsn2018]`; `[@wijaya2022]`).
   - **Tindakan Teknis**: Menghubungkan `LimsQmsCompetencyController` dengan endpoint alokasi di `LimsController` untuk menampilkan indikator kualifikasi (mis. lencana terverifikasi atau peringatan belum tersertifikasi) saat memilih analis tanpa menghambat skenario darurat berizin supervisor.

5. **Validasi Konten dan Aktivasi Modul Terkunci (`/env/*` dan `/library/*`) (`N20`)**
   - **Latar Belakang & Bukti**: Keluhan `K06` menyoroti hasil pemantauan lingkungan yang belum terpantau bersama. Pengontrol `LimsEnvController` dan `LimsLibraryController` beserta 9 *template* HTML telah lengkap di kode, namun masih diblokir `LimsModulKosongFilter` (`lims.modul.env.aktif=false`, `lims.modul.library.aktif=false`).
   - **Tindakan Teknis**: Melakukan uji *Black-box* dan peninjauan tata letak bersama koordinator lingkungan/QMS, kemudian mengaktifkan kedua *flag* secara bertahap di konfigurasi produksi.

---

## 2. NEXT (Jangka Menengah: 3–9 Bulan — Keamanan Granular, Persetujuan, & Kesiapan Komersial Pro/Lite)

1. **Hak Akses Granular Per Aksi (`requireAction` / `hasAction`) dan Aktivasi CSRF (`N16`)**
   - **Latar Belakang & Bukti**: Penjagaan akses saat ini masih berbasis halaman (`app_role_page`) dan kepemilikan analis (`tolakUbah`, `K21`). Sebagaimana diuraikan pada `docs/ROADMAP.md` §3 dan `SecurityConfig.java:46`, sistem belum memisahkan hak lihat *vs* hak ubah di dalam satu halaman yang sama, serta masih menonaktifkan CSRF. Literatur keamanan alur kerja (`[@uddin2019]`; `[@upendra2025]`) menekankan pentingnya pemisahan tugas dinamis (*Segregation of Duties*) pada level aksi dan tinjauan jejak audit atas penciptaan, perubahan, serta penghapusan data.
   - **Tindakan Teknis**: Mengimplementasikan `requireAction(url, "CREATE"|"UPDATE"|"DELETE"|"SUBMIT")` di lapisan pengontrol, mengekspor helper `hasAction(...)` ke Thymeleaf untuk menyembunyikan tombol tak berwenang, serta menginventarisasi seluruh formulir dan panggilan *fetch* (`xlSimpanDiTempat`) agar `csrf().disable()` dapat dicabut dengan aman.

2. **Delegasi Peran Sementara Berbatas Waktu (`N21`)**
   - **Latar Belakang & Bukti**: Keluhan keterlambatan persetujuan dan pengelolaan peran manual saat atasan berhalangan (`docs/ROADMAP.md` §2–3; `K23`) menunjukkan bahwa meskipun tabel `app_user_role` telah mengizinkan peran ganda, belum ada mekanisme kedaluwarsa otomatis saat supervisor cuti. Model `[@uddin2019]` menuntut pembatasan konteks waktu tugas agar tidak terjadi penumpukan hak akses permanen.
   - **Tindakan Teknis**: Menambahkan kolom `valid_from`, `valid_until`, dan `delegated_by` pada tabel relasi peran pengguna, dilengkapi *scheduler* pencabutan otomatis dan pencatatan penuh di `LogController` / `ActivityLogInterceptor`.

3. **Rantai Atasan Persetujuan Berjenjang Non-HR (`N15`)**
   - **Latar Belakang & Bukti**: Pasca-pencabutan view `Oracle HR` (`POS_REPORT_TO`) pada 26 Agustus 2026 (`HrisPersonelClientBuntu.java:23`), metode `LimsApprovalMailService.tetapkanAtasan()` (`LimsApprovalMailService.java:74-97`) mengosongkan identitas atasan sehingga notifikasi surel tidak lagi terkirim otomatis ke atasan langsung pemohon (`K13`). Studi `[@marian2026]` membuktikan bahwa keterhubungan alur persetujuan dengan direktori identitas resmi memangkas waktu siklus persetujuan dokumen secara signifikan.
   - **Tindakan Teknis**: Menyediakan tabel master struktur persetujuan internal per departemen/unit (dikelola melalui `/admin/users` atau sinkronisasi atribut `manager` LDAP resmi bila diizinkan TI korporat) serta mengaktifkan dukungan multi-penyetuju paralel pada `superiorNikList`.

4. **Tanda Tangan Elektronik Tersertifikasi (BSrE/PSrE) dan Proteksi PDF LHU (`N23`)**
   - **Latar Belakang & Bukti**: Pengguna internal mengeluhkan laporan yang dibagikan berupa pindaian kamera (`K07`) serta menginginkan LHU digital tidak dapat disunting pihak luar (`transkrip rapat internal 20 Agu 2026` [130–137]). Di Indonesia, laboratorium uji lingkungan teregistrasi KLHK dan lab terakreditasi KAN (`[@leaman2020]`; `[@bsn2018]`) membutuhkan jaminan keaslian laporan dan jejak tanda tangan digital sesuai prinsip integritas data (`[@fda2018]`).
   - **Tindakan Teknis**: Mengintegrasikan pustaka pembangun PDF (*OpenPDF/PDFBox*) dengan pembubuhan sertifikat elektronik (BSrE/PSrE atau TTE internal korporat) dan kode QR verifikasi keaslian dokumen di `/laboratory/reporting/coa/{sampleId}`.

5. **Adaptor Migrasi Skema PostgreSQL & Pengujian *Deployment* WebLogic (`N24`, `N26`)**
   - **Latar Belakang & Bukti**: Saat ini skema produksi mengandalkan `Oracle10gDialect` (`sql/03_lims_oracle.sql`: 57 tabel, 44 *sequence*) sementara segmen CV dan PT menengah sangat sensitif terhadap biaya lisensi basis data (`K37`, `K50`, `K53`, `K65`; `04-pasar-vendor-segmentasi.md` §4.1). Selain itu, `docs/ROADMAP.md` §4.2 mencatat berkas `weblogic.xml` belum pernah diuji pada peladen WebLogic nyata.
   - **Tindakan Teknis**: Menerapkan skrip migrasi versi terstruktur (Flyway atau Liquibase, mengacu konsep evolusi skema terkontrol `[@chillon2024]`) untuk mendukung **PostgreSQL** secara setara dengan Oracle XE pada paket **LIMS Lite/Pro**, disertai uji *deployment* `.war` di WebLogic bila dipersyaratkan klien *enterprise*.

---

## 3. LATER (Jangka Panjang: 9–18+ Bulan — Modernisasi Platform, SaaS *Multi-Tenant*, & LIMS 4.0)

1. **Migrasi Tumpukan Teknologi ke Spring Boot 3.x dan Java 17/21 LTS (`N25`)**
   - **Latar Belakang & Bukti**: Ketergantungan pada Spring Boot `2.7.18` dan Java `1.8` (`pom.xml:10,25`) menimbulkan risiko keamanan jangka panjang karena kedua versi tersebut telah melewati masa dukungan resmi sumber terbuka—serupa dengan keluhan risiko keamanan *Python 2.7 EOL* pada *SENAITE 2.x* (`K47`) maupun gangguan server aplikasi lama pada *Clarity LIMS* (`K60`). Hal ini juga dicatat secara jujur pada `docs/ROADMAP.md` §4.1.
   - **Tindakan Teknis**: Melakukan migrasi namespace `javax.*` → `jakarta.*`, pembaruan `Spring Security 6` (menggantikan `antMatchers` menjadi `requestMatchers`), serta peningkatan ke JDK 17/21 LTS dengan regresi penuh pada seluruh 67 kelas uji otomatis.

2. **Arsitektur *Multi-Tenant* SaaS untuk Segmen CV & Lab Kecil (`N24`)**
   - **Latar Belakang & Bukti**: Studi `[@heinle2017]` dan `[@oluwole2022]` serta keluhan biaya segmen kecil (`K37`, `K50`, `K52`, `K62`) menunjukkan bahwa laboratorium kecil/menengah membutuhkan layanan siap pakai berbiaya bulanan rendah tanpa mengelola peladen sendiri, sementara isolasi data antar-organisasi tetap mutlak.
   - **Tindakan Teknis**: Menambahkan kolom `tenant_id` beserta filter Hibernate/SQL terisolasi per penyewa, manajemen kuota penyimpanan berkas QMS/GC per *tenant*, dan otomatisasi *provisioning* paket **LIMS Lite** di infrastruktur *cloud* domestik (Indonesia).

3. **Integrasi Instrumen Non-GC Langsung & REST API Terbuka / ELN (`N19`, `N26`)**
   - **Latar Belakang & Bukti**: Survei *1LIMS 2026* (`K68`) dan riset Asia Tenggara (`[@klaytong2025]`, `K64`) membuktikan bahwa **90%** lab belum terhubung penuh dengan instrumennya; keluhan pada *SampleManager*, *LabKey*, *LabVantage*, dan *Matrix Gemini* (`K29`, `K36`, `K42`, `K58`) juga menyoroti sulitnya integrasi instrumen non-standar dan sistem eksternal tanpa API modern.
   - **Tindakan Teknis**: Membangun layanan agen ringan lokal (*edge file-watcher* dan konverter serial RS-232/TCP/OPC-UA) mengacu arsitektur lapisan *Laboratory Execution System* (`[@neubert2017]`) untuk instrumen non-GC (spektrometer, titrator, ICP/AAS, *moisture analyzer*), serta menyediakan REST API terdokumentasi OpenAPI 3 dengan token OAuth2/JWT untuk koneksi ERP, ELN, dan portal pelanggan eksternal.

4. **Aplikasi Pendamping *Mobile*/Tablet Lapangan & Aktivasi Gerbang RFID Terkontrol (`N17`, `N26`)**
   - **Latar Belakang & Bukti**: Pengguna internal meminta dukungan layar *tablet* di gudang inventori dan perbaikan tumpang-tindih UI (`K18`), sementara studi di daerah berjaringan lambat (`[@oakley2025]`, `K63`) serta analisis ROI RFID (`[@alberto2024]`) menekankan pentingnya antarmuka ringan di perangkat bergerak dan pelacakan barang tanpa kontak (*non-line-of-sight*).
   - **Tindakan Teknis**: Menyediakan antarmuka *Progressive Web App* (PWA) berkapasitas luring sementara (*offline queue*) untuk pencatatan sampling lapangan/gudang, serta opsi pengaktifan ulang *endpoint* gerbang RFID (`/rfid`, `/api/gate/**`) yang terintegrasi dengan alarm pergerakan bahan keluar rak tanpa izin.

5. **Analitik Mutu Prediktif & Perluasan *Lab Assistant AI* Lintas Modul (`N12`, `N06`)**
   - **Latar Belakang & Bukti**: Konsep **LIMS 4.0** dan laboratorium cerdas berbasis AI (`[@yuen2025]`; `[@li2024]`; `[@li2025]`) serta manajemen risiko FMEA ISO 17025 (`[@blasko2023]`; `[@tziakou2023]`) mendorong pergeseran dari sekadar pencatatan pasca-kejadian menuju deteksi dini penyimpangan. Saat ini *Lab Assistant* (`LabAssistantService.java`) baru melayani 8 fungsi baca-saja modul Inventori dengan `app.ai.enabled=false` bawaan.
   - **Tindakan Teknis**: Memperluas fungsi alat baca-saja (*tool-calling*) ke modul Sampel dan QMS (mis. deteksi pergeseran tren menuju batas spesifikasi sebelum OOS, pengingat dini kalibrasi/uji profisiensi, dan peramalan kebutuhan stok reagen berdasarkan tren uji), dengan tetap mempertahankan opsi model bahasa lokal (*on-premise LLM*) dan *fallback* mesin aturan deterministik demi keamanan data intranet.
