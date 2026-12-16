# Studi Kasus Operasional LIMS: Pelacakan Masalah ke Kode Aplikasi

Dokumen ini menyajikan **7 studi kasus** yang dilacak balik dari bukti internal teranonimkan di lokasi penelitian (**Laboratorium sebuah perusahaan pengolahan gas alam cair (LNG) di Bontang, Kalimantan Timur**) serta bukti riset publik pada korpus `03-keluhan-pengguna.csv` (`K01`–`K68`) dan pustaka terverifikasi (`referensi/terverifikasi.json`). Setiap kasus disusun mengikuti delapan komponen analisis standar, dengan pemisahan tegas antara **nilai sebelum yang terverifikasi** dan **target evaluasi rencana penelitian** (tanpa angka evaluasi pasca-uji fiktif).

---

## Kasus 1 (Internal): Input Hasil Kromatografi Gas (GC) Manual *versus* Impor CSV Multi-Injeksi

1. **Judul Kasus & Skala Organisasi**:
   Otomatisasi Pembacaan dan Perata-rataan Multi-Injeksi Kromatografi Gas (GC) pada Laboratorium Industri Energi (*Enterprise* — > 50 staf, operasi lintas *shift*).
2. **Skenario Masalah (Sebelum)**:
   Setiap analisis komposisi gas alam/LNG pada instrumen GC menghasilkan belasan nilai senyawa (seperti Nitrogen, Metana, $\text{CO}_2$, Etana, Propana, hingga *Higher Heating Value*/HHV) dalam satuan persen melalui dua atau lebih pengulangan injeksi (*Running 1* dan *Running 2*). Sebelum perbaikan, master pengujian mendaftarkan 11 senyawa `G-*` sejajar dengan parameter tunggal seperti pH sehingga analis harus mencentang kotak senyawa satu per satu saat registrasi. Pada tahap entri hasil, analis harus merata-ratakan dua hasil injeksi di luar sistem (atau memakai perangkat lunak instrumen secara terpisah) lalu mengetikkan angkanya satu demi satu ke formulir, sementara berkas CSV mentah tiap injeksi tidak tersimpan di sistem sebagai bukti audit dan unggahan CSV kedua sebelumnya menimpa unggahan pertama.
3. **Bukti**:
   - **Internal (`K19`, Catatan Alur Gas/GC, 26 Agu 2026)**: *"parameternya itu kayak pH dll, sedangkan komposisi itu kayak oxygen, nitrogen dll itu sub parameter nya… kalau dari non routine register itu mana ada yang kayak gitu, otomatis parameternya nggak nyambung."*
   - **Internal (`K15`, Transkrip Rapat 20 Agu 2026, Bagian 11)**: *"Gimana caranya aku bisa tahu file-nya rata-rata sebelum dua tadi yang sebelum dirata-rata untuk di gas? … file raw-nya yang sebelum dirata-rata itu kan dua tadi itu yang mana file-nya sebagai apa ya sebagai evidence aja kok itu rata-ratanya rata-rata dari ini loh."*
   - **Internal (`K16`, `K20`, `K10`)**: Kegagalan pemetaan kolom CSV awal (`K16`), penimpaan unggahan kedua sebelum perbaikan (`K20`), dan waktu tunggu hasil analisis *gasing-up* kapal mencapai sekitar 3 jam (`K10`).
   - **Literatur**: `[@fda2018]` & `[@mhra2018]` *(Sumber Penuh)* mengenai kewajiban penyimpanan *raw data* kromatografi (ALCOA+); `[@koga2024]` *(Terbatas Abstrak)* mengenai penandaan verifikasi manual pada anomali GC; `[@soi2020]` *(Terbatas Abstrak)* mengenai keterbatasan format perangkat lunak bawaan GC di Indonesia.
4. **Akar Masalah**:
   Struktur master parameter uji bersifat datar tanpa relasi induk–anak (`parentId`), belum adanya *parser* khusus untuk format keluaran tetap *Gas Analysis Report* (`Norm. Amount (%)` dan baris `TOTAL`/`HHV`), serta ketiadaan entitas penyimpan per injeksi yang memisahkan rekaman mentah baca-saja dari nilai rata-rata tersimpan.
5. **Penyelesaian di Aplikasi**:
   - **Modul**: *Sample & Lab Data* (Registrasi, *Preparation*, *Result Entry*, *Validation*, *Reporting*).
   - **Alur Sesudah**: Pada registrasi, `LimsGasSeeder` (`LimsGasSeeder.java:54-98`) dan admin parameter (`LimsParamAdminController.java:52`) mengelompokkan senyawa di bawah parameter induk `GAS-COMP`, sehingga 7 titik *stream* gas otomatis memuat 98 *chip* parameter terkait pada `/laboratory/register-routine`. Pada `/laboratory/result-entry`, analis mengunggah berkas CSV tiap injeksi; `LimsGcReader` (`LimsGcReader.java:43-383`) mengekstrak `Norm. Amount (%)`, `HHV`, *total*, serta mendeteksi penanda `Manual Mod.` dari instrumen. Setiap berkas disimpan sebagai objek `LimsGcRun` (`LimsGcRun.java:43`) berstatus baca-saja dan tampil sebagai tabel komposisi melintang di `templates/lims/result-entry.html`. Analis mencentang injeksi yang dipakai, sistem menghitung baris rata-rata secara otomatis tanpa menghilangkan berkas mentah (dapat diunduh melalui `/laboratory/result-entry/gc-run/{runId}/berkas` dan `gc-berkas.html`), lalu supervisor meninjau tabel melintang yang sama di `/laboratory/validation` (`LimsController.java:4087,4183`).
6. **Indikator Keberhasilan**:
   - **Nilai Sebelum (Terverifikasi)**: 11–14 langkah pencentangan/pengetikan per senyawa per injeksi; 0 berkas CSV mentah tersimpan per injeksi di sistem lama; waktu tunggu layanan gas pengisian kapal dilaporkan ~3 jam (`K10`).
   - **Target Evaluasi (Rencana Pengukuran TA)**: (a) kelulusan 100% skenario uji *Black-box* impor multi-injeksi GC, (b) reduksi langkah penyalinan manual dan tingkat kesalahan transkripsi menjadi 0% pada jalur impor otomatis, (c) penurunan *turnaround time* (TAT) tahap *Result Entry* yang diukur langsung sebelum *vs* sesudah menggunakan sampel uji di laboratorium, dan (d) skor *System Usability Scale* ($\text{SUS} \ge 68$).
7. **Kesesuaian dengan Riset Global**:
   Sejalan dengan temuan global bahwa **90%** laboratorium QA/QC belum terintegrasi penuh dengan instrumennya dan separuh laboratorium masih memakai *Excel* harian (`K68`), serta temuan regional Asia Tenggara bahwa 73%–27% laboratorium masih mengetik ulang hasil instrumen otomatis secara manual (`[@klaytong2025]`, `K64`).
8. **Sisa Masalah → *Future Development***:
   Keputusan mutu laboratorium mengenai pengisian nilai senyawa yang tidak terdeteksi GC (`0` atau tanda khusus agar sampel tidak tertahan di `Result Entry`), pengisian batas spesifikasi & satuan HHV (`G1`–`G5`), serta pembangunan *bulk report* satu putaran gas rutin lintas 7 titik (`ALUR-GAS-GC.md` §6).

---

## Kasus 2 (Internal): Permintaan Uji Lintas Departemen & Persetujuan Atasan

1. **Judul Kasus & Skala Organisasi**:
   Pengendalian Alur Permintaan Pengujian Lintas Departemen dan Tantangan Penentuan Rantai Atasan Pasca-Pencabutan HR (*Enterprise* — multi-departemen pemohon).
2. **Skenario Masalah (Sebelum)**:
   Departemen operasi, pemeliharaan, atau teknik mengajukan permintaan uji non-rutin (*Request Laboratory Service* / RLS) ke laboratorium. Menurut kebijakan organisasi, permintaan dari unit lain harus disetujui terlebih dahulu oleh atasan pemohon (*supervisor* atau *manajer*) sebelum diterima oleh laboratorium agar beban uji tidak liar. Pada sistem lama `PODS`, pengajuan hanya berhenti pada penerbitan nomor tiket tanpa mekanisme kontrol persetujuan berjenjang yang mengikat dan tanpa notifikasi otomatis yang terhubung ke antrean penerimaan laboratorium.
3. **Bukti**:
   - **Internal (`K13`, Transkrip Rapat 20 Agu 2026, Bagian 7)**: *"Harusnya kan request processing pekerjaan sampai ke reporting itu kan satu chain yang enggak bisa putus kan. Kita cuman request doang. Jadi dapat nomor tiket."*
   - **Internal (`docs/ROADMAP.md` §3 & `LimsApprovalMailService.java:75-89`)**: Permintaan dari departemen lain membutuhkan persetujuan atasan pemohon, namun pada 26 Agustus 2026 integrasi view `Oracle HR` (`POS_REPORT_TO`) dicabut atas instruksi klien karena data HR dianggap bukan sumber resmi untuk LIMS.
   - **Literatur**: `[@marian2026]` *(Sumber Penuh)* mengenai pemangkasan waktu siklus melalui integrasi *approval workflow* dengan direktori identitas (*Active Directory*); `[@uddin2019]` *(Sumber Penuh)* mengenai pemisahan tugas dinamis (*Segregation of Duties*) pada alur otorisasi tugas.
4. **Akar Masalah**:
   Ketiadaan sumber data struktural resmi hubungan atasan–bawahan setelah pencabutan tabel kepegawaian eksternal (`HR_USER`), serta belum adanya fitur delegasi peran sementara ketika atasan penyetuju sedang cuti atau dinas luar.
5. **Penyelesaian di Aplikasi**:
   - **Modul**: *Sample & Lab Data* (*Register*, *Sample Approval*, *Reception*) serta *Platform & Security* (LDAP/DAO).
   - **Alur Sesudah**: Permintaan non-rutin didaftarkan melalui `/laboratory/register` (`LimsController.java:1199`) menggunakan katalog *Substance* tervalidasi (menggantikan ketikan bebas). Permintaan otomatis masuk ke antrean `/laboratory/sample-approval` (`LimsController.java:1809,1906`, `templates/lims/sample-approval.html`). Sesuai desain defensif pada `LimsApprovalMailService.tetapkanAtasan()` (`LimsApprovalMailService.java:74-97`), sistem tidak menebak nama atasan secara sewenang-wenang setelah `HrisPersonelClientBuntu` (`HrisPersonelClientBuntu.java:23`) memutus koneksi HR; alih-alih, hak persetujuan diteruskan ke peran berwenang (`ADMIN`/`MANAGER`/`SUPERVISOR`) melalui `bolehSetujuSample()` sebelum diteruskan ke loket penerimaan `/laboratory/reception`.
6. **Indikator Keberhasilan**:
   - **Nilai Sebelum (Terverifikasi)**: 0 tahapan persetujuan atasan terstruktur di `PODS`; risiko surel approval menyasar orang yang salah saat jabatan dipegang ganda atau data HR tidak sinkron (`LimsApprovalMailService.java:105-111`).
   - **Target Evaluasi (Rencana Pengukuran TA)**: (a) 100% permintaan non-rutin tertahan di status menunggu persetujuan sebelum dapat diterima oleh analis/penerima sampel pada uji *Black-box*, (b) waktu siklus persetujuan terukur pada alur digital dibandingkan persetujuan kertas/tiket terpisah, dan (c) nol penolakan palsu pada akun berwenang.
7. **Kesesuaian dengan Riset Global**:
   Mendukung temuan `[@marian2026]` bahwa pengaitan alur persetujuan dengan direktori identitas korporat menurunkan waktu siklus persetujuan dokumen, sekaligus mencerminkan keharusan tata kelola izin dinamis yang dikemukakan `[@uddin2019]`.
8. **Sisa Masalah → *Future Development***:
   Membangun master hierarki penyetuju resmi non-HR (atau sinkronisasi atribut `manager` LDAP resmi) agar notifikasi surel otomatis ke atasan langsung pemohon kembali aktif (`N15`), menambahkan otorisasi granular tingkat tombol `hasAction`/`requireAction` (`N16`), serta menambahkan fitur delegasi peran berbatas waktu otomatis saat supervisor cuti (`N21`).

---

## Kasus 3 (Internal & Nasional): Reagen/Standar Kedaluwarsa & Stok Tidak Sinkron

1. **Judul Kasus & Skala Organisasi**:
   Pengendalian Stok Berbasis Mutasi (`INV_TRX`), Kaidah FEFO, dan Kiosk *Self-Service* RFID untuk Mencegah Pemakaian Bahan Kedaluwarsa (*Enterprise* lintas unit serta Lab Kimia skala kecil–menengah di Indonesia).
2. **Skenario Masalah (Sebelum)**:
   Laboratorium kimia dan pengujian energi menyimpan ratusan item reagen, pelarut, bahan standar kalibrasi, serta barang habis pakai di berbagai rak. Ketika pencatatan keluar-masuk barang dilakukan secara manual atau melalui lembar sebar terpisah, analis kesulitan mengetahui *batch* mana yang tanggal kedaluwarsanya paling dekat, lokasi rak tempat bahan tersimpan sering tidak akurat (*location drift*), serta saldo stok tercatat di tabel utama kerap berselisih dengan jumlah fisik maupun log transaksi keluar-masuk. Selain itu, penggunaan antarmuka inventori yang kaku di komputer meja memperlambat transaksi cepat di area gudang laboratorium saat petugas membawa perangkat *tablet*.
3. **Bukti**:
   - **Internal (`K18`, Transkrip Rapat 20 Agu 2026, Bagian 9–10)**: *"Karena di inventory aku juga minta request tablet… tampilan yang di web juga masih kayak timpa-timpa gitu."*
   - **Internal (`docs/RECENT-UPDATES.md`, 23 Sep 2026)**: Pencatatan model relasional lama dengan kolom `current_stock` statis terbukti rawan selisih dari mutasi dan kehilangan pelacakan per *lot/batch* maupun kaidah FEFO; *seeder* awal hanya menulis lokasi rak sebagai teks bebas sehingga layar Master Rak tampak kosong.
   - **Publik (`K66`, `[@denovya2026]` *(Sumber Penuh)*)**: *"Pengelolaan inventaris pada laboratorium kimia yang masih dilakukan secara manual berpotensi menimbulkan berbagai permasalahan seperti kesalahan pencatatan stok, ketidaksesuaian data, serta keterlambatan dalam penyusunan laporan."*
   - **Literatur**: `[@sriwulandarisamsul2023]` *(Sumber Penuh)* mengenai pencegahan bahan kedaluwarsa dengan FEFO; `[@salinas2026]` *(Sumber Penuh)* mengenai kelemahan *spreadsheet* awan dan aplikasi pemindai demo pada inventori reagen; `[@alberto2024]` *(Sumber Penuh)* mengenai ROI dan akurasi stok *real-time* berbasis RFID.
4. **Akar Masalah**:
   Penyimpanan saldo stok sebagai angka statis terpisah dari riwayat transaksi (*double source of truth*), tidak adanya pencatatan atribut *batch/lot* dan tanggal kedaluwarsa per unit transaksi, serta ketiadaan mekanisme pengambilan mandiri cepat (*self-service*) dan pencarian ketersediaan bahan secara cepat di gudang.
5. **Penyelesaian di Aplikasi**:
   - **Modul**: *Laboratory Inventory* (`/inv/*`).
   - **Alur Sesudah**: Arsitektur data mempertahankan desain mutasi terpadu (`INV_ITEM`, `INV_BATCH`, `INV_RAK`, `INV_TRX`), di mana saldo stok **tidak pernah disimpan statis**, melainkan selalu dihitung secara dinamis dari penjumlahan transaksi `INV_TRX` (`LimsInvGudangController.java:502,593,755`). Fitur `stock-out` (`templates/lims/inv-stock-out.html`) memprioritaskan pengeluaran *batch* berkaidah **FEFO** (*First Expired First Out*), sementara `LimsInvWarningJob` (`LimsInvWarningJob.java:25,38`) memantau stok minimum dan mendekati kedaluwarsa (`/inv/low-stock`). Kemasan bahan dicetak label *barcode* Code128 per lot (`/inv/batch/{id}/label`, `BarcodeService.java:16`), barang ber-tag EPC RFID dilayani melalui stasiun kiosk *self-service* (`/inv/kiosk`, `/inv/self-service`, `LimsRfidService.java:39`), dan petugas dapat menanyakan posisi rak, stok, maupun rekomendasi FEFO melalui *Lab Assistant AI* (`/inv/chat`, `LabAssistantService.java:34`) yang memanggil 8 fungsi baca-saja (`InventoryTools.java:38`) dengan *fallback* mesin aturan *offline* (`LimsChatBotService.java:24`).
6. **Indikator Keberhasilan**:
   - **Nilai Sebelum (Terverifikasi)**: Selisih stok tercatat *vs* mutasi dan hilangnya pelacakan per *lot* pada model kolom `current_stock` statis (`docs/RECENT-UPDATES.md`); cacat UI `inv-chat.html` yang sebelumnya selalu gagal *render* telah diperbaiki dan tervalidasi oleh `LabAssistantFallbackTest` serta `InventoryRouteFilterTest`.
   - **Target Evaluasi (Rencana Pengukuran TA)**: (a) akurasi kesesuaian saldo stok sistem *vs* total `INV_TRX` sebesar 100%, (b) 0 pemakaian *batch* kedaluwarsa yang lolos tanpa peringatan pada skenario uji *Black-box* FEFO, dan (c) kelulusan uji *usability* (SUS ≥ 68) pada perangkat komputer dan *tablet* gudang.
7. **Kesesuaian dengan Riset Global**:
   Menjawab langsung tantangan yang dilaporkan `[@salinas2026]` (latensi dan risiko salah entri *spreadsheet* pada *LIME*) serta keterbatasan `[@denovya2026]` dan `[@sriwulandarisamsul2023]` yang belum menyatukan FEFO, *barcode*/RFID *self-service*, dan asisten kueri cerdas dalam satu LIMS berbasis basis data relasional tervalidasi.
8. **Sisa Masalah → *Future Development***:
   Membundel pustaka pemindaian kamera peramban *QuaggaJS* secara luring agar *tablet* gudang dapat memindai *barcode* langsung lewat kamera (`N17`), mengoptimalkan kueri stok di SQL memakai `children(M_TRX)` alih-alih penyaringan di Java (`docs/RECENT-UPDATES.md`), serta mengaktifkan kunci API Gemini atau model bahasa lokal bila diperlukan (*flag* `app.ai.enabled=false`).

---

## Kasus 4 (Internal): Persiapan Audit ISO/IEC 17025:2017 di Modul QMS

1. **Judul Kasus & Skala Organisasi**:
   Digitalisasi Pengendalian Dokumen Mutu, Matriks Kompetensi Personel, Kalibrasi Alat, dan Tindak Lanjut Temuan Audit sesuai SNI ISO/IEC 17025:2017 (*Enterprise* — laboratorium terakreditasi KAN).
2. **Skenario Masalah (Sebelum)**:
   Sebelum sistem terpadu berjalan, rekaman persyaratan manajemen dan teknis ISO/IEC 17025:2017—seperti daftar dokumen induk, jadwal kaji ulang manajemen, catatan pelatihan dan sertifikasi personel, riwayat validasi metode dan estimasi ketidakpastian, jadwal kalibrasi peralatan serta inspeksi 193 *bomb cylinder*, hingga bukti tindak lanjut temuan audit internal/eksternal—tersebar di berbagai folder bersama, berkas *Excel* terpisah, dan arsip kertas. Saat menghadapi audit surveilans atau reakreditasi, koordinator mutu dan supervisor harus menelusuri bukti lintas berkas secara manual, sementara saat mendisposisikan sampel pengujian tertentu, supervisor belum memiliki rujukan terpusat mengenai siapa analis yang memiliki sertifikasi kompetensi aktif untuk metode tersebut.
3. **Bukti**:
   - **Internal (`K17`, Transkrip Rapat 20 Agu 2026, Bagian 9)**: *"…setelah disposisi netuin siapa yang ngerjain kerjaan kan… kalau yang bersangkutan itu ada ada kompetensi personel enggak? Belum ada, belum ada. Harusnya nanti dia ngelink kompetensi personel."*
   - **Internal (`K06`, `K11`, `docs/laporan/STATUS.md`)**: Hasil pemantauan lingkungan belum terpantau bersama (`K06`), perlunya pembaruan pemantauan peralatan usang (`K11`), dan unggahan dokumen QMS produksi perlu dilindungi dalam repositori terpusat.
   - **Publik & Literatur**: `K45` (*open-source* LIMS terkendala validasi/audit); `K57` (*eLabNext* memerlukan sistem eQMS terpisah); `[@bsn2018]` *(Terbatas Metadata)* & `[@leaman2020]` *(Sumber Penuh)* mengenai klausul 6.2, 6.4, 7.5, dan 7.11 ISO/IEC 17025:2017; `[@okezue2020]` *(Sumber Penuh)* mengenai dampak signifikan akreditasi ISO 17025 terhadap penurunan temuan ketidaksesuaian ($\chi^2 = 74$, $p = 9{,}99 \times 10^{-5}$); `[@masripah2022]` *(Sumber Penuh)* mengenai 14 hambatan risiko mutu pada lab terakreditasi di Indonesia; `[@azzumar2021]` *(Sumber Penuh)* mengenai digitalisasi klausul 7.11 di SNSU-BSN.
4. **Akar Masalah**:
   Pengelolaan rekaman mutu berbasis berkas statis dan *spreadsheet* terpisah tidak memiliki relasi antar-entitas (dokumen–audit–metode–personel–alat) serta menyulitkan penelusuran bukti korektif multi-dokumen saat asesmen berlangsung.
5. **Penyelesaian di Aplikasi**:
   - **Modul**: *QMS ISO/IEC 17025:2017* (`/qms/*`) dan *Maintenance & Calibration* (`/mnt/*`).
   - **Alur Sesudah**: Modul QMS menyediakan pusat kendali terstruktur untuk dokumen induk (`LimsQmsIndukController.java:96`), dokumen terkendali (`LimsQmsDocController.java:106`), kaji ulang manajemen dan dokumen (`LimsQmsKumController.java:155`, `LimsQmsKrdController.java:111`), audit internal dan eksternal beserta unggahan multi-bukti tindakan perbaikan (`/qms/p/internal-audit`, `/qms/p/external-audit`, `LimsQmsAuditController.java:169`), survei CSAT dan umpan balik pelanggan (`/qms/p/customer-survey`), register metode uji, validasi metode, dan ketidakpastian (`/qms/p/metode-uji`, `/qms/p/ketidakpastian`), matriks kompetensi, pelatihan, DRHS, dan otorisasi personel (`/qms/p/competency-matrix`, `LimsQmsCompetencyController.java:94`), serta penyusunan *Monthly Report* bertanda tangan (`/qms/p/monthly-report`). Modul *Maintenance* melengkapinya dengan register aset, jadwal kalibrasi/PM, disposisi surel kerusakan (`LimsMntController.java:438`, `LimsMntDisposisiMail.java:30`), dan pemantauan ketebalan/foto boroskop 193 *bomb cylinder* (`/mnt/cylinder`, `LimsMntCylinderController.java:276`).
6. **Indikator Keberhasilan**:
   - **Nilai Sebelum (Terverifikasi)**: Rekaman kompetensi, pelatihan, dan hasil audit tersebar di *Excel*/berkas terpisah; 0 keterkaitan antara kompetensi personel dan antrean alokasi sampel (`K17`).
   - **Target Evaluasi (Rencana Pengukuran TA)**: (a) kelulusan seluruh skenario *Black-box* pengunggahan bukti audit, pencarian dokumen terkendali, dan rekap kompetensi personel, (b) waktu penelusuran bukti audit simulasi (berkas dokumen + sertifikat kompetensi + rekaman kalibrasi alat) lebih cepat dibanding pencarian folder manual, dan (c) skor $\text{SUS} \ge 68$ dari koordinator mutu/supervisor.
7. **Kesesuaian dengan Riset Global**:
   Melampaui pendekatan repositori berkas *OwnCloud* pada `[@azzumar2021]` maupun keterbatasan *eLabNext* (`K57`) yang memisahkan ELN dari eQMS, karena LIMS ini menyatukan operasional sampel, alat kalibrasi, dan seluruh rekaman mutu klausul 6–8 ISO/IEC 17025:2017 dalam satu aplikasi.
8. **Sisa Masalah → *Future Development***:
   Menghubungkan secara langsung status sertifikasi di `/qms/p/competency-matrix` sebagai penanda/filter otomatis pada layar alokasi analis (`N18`), serta membuka kunci *feature flag* modul *Environment Control* (`/env/*`) dan *Library* (`/library/*`) setelah validasi akhir pengguna (`N20`).

---

## Kasus 5 (Internal): Sistem Lama (`PODS`/Excel) Tanpa Visibilitas Status Sampel, Batas Spesifikasi, & Tren Historis

1. **Judul Kasus & Skala Organisasi**:
   Transformasi dari Sistem Tiket Terputus (`PODS`) dan Laporan Pindaian Kamera ke Alur Sampel *End-to-End*, Penanda *Off-Spec* Otomatis, dan Analitik Tren Historis (*Enterprise*).
2. **Skenario Masalah (Sebelum)**:
   Sistem lama `PODS` di lokasi penelitian hanya menggantikan formulir permintaan uji berbasis kertas menjadi tiket permintaan digital (*Request Laboratory Service*). Setelah nomor tiket terbit, rantai visibilitas terputus: pelanggan dari departemen operasi maupun teknik tidak dapat memantau apakah sampel sudah diterima, sedang dipreparasi, dianalisis, atau menunggu validasi. Pada tahap pengajuan, pemohon mengetik jenis sampel secara bebas tanpa katalog standar sehingga rentan salah ketik atau teks tidak baku. Ketika hasil terbit, dokumen sering kali masih dibagikan dalam format pindaian kamera (*camscan*), terkadang terlupa dikirim via surel, tidak menampilkan batas spesifikasi minimum–maksimum (misalnya nilai *foam tendency* pada sampel *amine*), serta tidak memungkinkan pengguna menarik data hasil analisis gas/LNG lintas rentang tanggal sebagai grafik tren historis.
3. **Bukti**:
   - **Internal (`K13` & `K14`, Transkrip Rapat 20 Agu 2026, Bagian 7)**: `PODS` *"hanya mengubah catatan fisik jadi catatan digital… ini baru putus. Harusnya kan request processing pekerjaan sampai ke reporting itu kan satu chain yang enggak bisa putus kan. Kita cuman request doang"* (`K13`), dan *"enggak ada katalog jadi user bisa suka-suka nulis di sini kan. Pesan cinta pun bisa ditulis di sini"* (`K14`).
   - **Internal (Survei Kepuasan Pelanggan Lab 2025, 59 responden)**: Skor rata-rata 4,51/5,00 namun **45%** umpan balik bersifat korektif (Pelaporan **18%**, Komunikasi **14%**), mencakup LHU lambat (`K01`), masukan lambat (`K02`), permintaan fitur tren periode (`K03`), ketiadaan batas min/maks (`K04`, `K05`), hasil dibagikan berupa pindaian kamera & terlupa dikirim (`K07`, `K08`), ketidakmampuan membaca analisis gas/LNG lintas rentang tanggal sekaligus (`K09`), dan perlunya pemetaan urgensi (`K12`).
   - **Literatur**: `[@prabhuvenkatesh2024]` *(Terbatas Abstrak)* & `[@ayu2026]` *(Sumber Penuh)* mengenai pentingnya otomatisasi siklus lengkap sampel untuk memangkas TAT; `[@white2021]` *(Sumber Penuh)* mengenai eliminasi langkah manual dan notifikasi antrean yang menekan variabilitas TAT; `[@grand2019]` *(Terbatas Abstrak)* mengenai fitur kueri lintas-periode.
4. **Akar Masalah**:
   Sistem `PODS` didesain sebagai sistem pencatatan tiket satu tahap (*single-step ticketing*) tanpa mesin status (*workflow state machine*), tanpa master katalog *Substance*/spesifikasi per titik, dan tanpa modul analitik lintas waktu.
5. **Penyelesaian di Aplikasi**:
   - **Modul**: *Sample & Lab Data* (*Workflow 7 Tahap*, *List Sample*, *Reporting*, *Routine Result*, *Trending*, *My Dashboard*).
   - **Alur Sesudah**: Aplikasi mengikat seluruh siklus sampel dalam satu rantai status berurutan (*Registered → Approved → Received → Prepared → Tested → Validated → Approved/Reported*) yang dapat dipantau bersama melalui `/laboratory/samples` (`LimsController.java:969`, `templates/lims/samples.html`). Master *Substance* dan *Test Parameter* (`LimsParamAdminController.java:52`) menghilangkan ketikan bebas, sedangkan `LimsSpecTitik` (`LimsSpecTitik.java:29`) menyimpan batas spesifikasi minimum–maksimum per titik sehingga layar `Reporting` (`/laboratory/reporting`, `LimsController.java:4600`) langsung menandai hasil di luar spesifikasi (*off-spec*) dan menerbitkan CoA/LHU digital terstandar (`coa.html`, `/laboratory/reporting/coa/{sampleId}`) plus ekspor CSV. Untuk kebutuhan historis, `/laboratory/routine-result` (`LimsRoutineResultController.java:47,110,165`) dan `/laboratory/trending` (`LimsController.java:4912,5036`) memungkinkan penarikan agregat multi-tanggal serta visualisasi grafik tren (termasuk histori *Lube Oil* 2020–2026).
6. **Indikator Keberhasilan**:
   - **Nilai Sebelum (Terverifikasi)**: 45% umpan balik CSAT 2025 bersifat korektif (Pelaporan 18%, Komunikasi 14%); 0 fitur penarikan tren rentang tanggal gas/LNG di `PODS`; format LHU masih berupa pindaian kamera pada sebagian kiriman (`K07`).
   - **Target Evaluasi (Rencana Pengukuran TA)**: (a) kelulusan uji *Black-box* seluruh 7 transisi status sampel, penandaan *off-spec*, dan penarikan tren rentang tanggal, (b) waktu penyiapan laporan LHU dan penelusuran data historis lebih singkat dibanding proses manual `PODS`, dan (c) skor $\text{SUS} \ge 68$.
7. **Kesesuaian dengan Riset Global**:
   Mencerminkan pola transisi dari sistem pencatatan awal terputus menuju LIMS terintegrasi seperti yang dilaporkan di Indonesia oleh `[@saputra2020]` dan `[@wibisono2023]` serta di tingkat internasional oleh `[@white2021]` yang membuktikan eliminasi tahapan manual dan notifikasi status menurunkan keterlambatan TAT secara berkelanjutan.
8. **Sisa Masalah → *Future Development***:
   Menambahkan pengamanan tanda tangan digital tersertifikasi (BSrE/PSrE) dan enkripsi PDF anti-sunting pada CoA (`N23`), otomatisasi surel pemberitahuan LHU terbit & OOS ke pemohon (`N14`), serta penuntasan *bulk report* satu putaran gas rutin (`N22`).

---

## Kasus 6 (Publik — Skala Kecil / CV): Hambatan Biaya Lisensi, *Add-on*, dan Inersia Kertas/Spreadsheet pada Laboratorium Kecil

1. **Judul Kasus & Skala Organisasi**:
   Mengatasi Hambatan Biaya Lisensi per Kursi, Biaya *Add-on*, dan Ketergantungan *Spreadsheet* pada Laboratorium Pengujian Skala Kecil/CV (*Kecil/CV* — 2–10 staf).
2. **Skenario Masalah (Sebelum)**:
   Laboratorium pengujian skala kecil, CV jasa lingkungan/kalibrasi rintisan, atau laboratorium riset/akademik sering kali ingin beralih dari catatan kertas dan *Microsoft Excel* yang rawan selisih stok dan kesalahan salin. Namun, saat mengevaluasi LIMS SaaS komersial berharga transparan maupun vendor rintisan, mereka menghadapi model harga berbasis kurs USD per pengguna per bulan dengan biaya tambahan (*add-on*) untuk setiap format instrumen non-CSV, setiap templat laporan CoA baru, hingga penguncian fitur wajib seperti *Audit Trail* di paket *Enterprise*. Di sisi lain, alternatif *open-source* gratis tetap menuntut biaya jasa konfigurasi Linux, tidak memiliki dukungan mudah tanpa tim TI khusus, atau hanya berupa *spreadsheet* awan yang rentan kesalahan pengguna. Akibatnya, laboratorium kecil bertahan pada kertas dan *Excel* atau kembali ke cara manual ketika anggaran langganan terhenti.
3. **Bukti**:
   - **Publik (`K37`, LabSoftwareGuide — *Benchling*)**: *"Pricing is structured for funded biotech — not well-suited to early-stage startups or academic labs with limited budgets"*
   - **Publik (`K53`, TheBestLIMS — *CloudLIMS*)**: *"Several services are billed on top of the per-user subscription: instrument formats beyond CSV and XLS, new report templates, software integrations, extra storage, training beyond 7 hours and data export"* (biaya tambahan USD 1.200/tahun per instrumen non-CSV/XLS dan USD 1.500 per templat laporan baru).
   - **Publik (`K50`, TheBestLIMS — *QBench*)**: *"The pricing page lists Audit Trail in the Enterprise plan column only."*
   - **Publik (`K46`, Bika Lab Systems — Analisis Diskusi *Open-Source*)**: *"They say it's free, but actually it's not… Most of the field is managed by paper notebooks and boss-spoken orders xd"*
   - **Publik (`K65`, `[@salinas2026]` *(Sumber Penuh)*)**: *"However, despite their growing popularity, these laboratory management systems may have shortcomings such as high cost, steep learning curves, and lack of customization"* — sekaligus melaporkan kelemahan *spreadsheet* awan LIME (latensi dan pesan *"DEMO"* pada pemindai gratis).
   - **Literatur**: `[@heinle2017]` *(Terbatas Abstrak)* mengenai kebutuhan LIMS ringan tanpa staf TI khusus; `[@saputra2020]` *(Sumber Penuh)* mengenai transisi dari Excel di Indonesia.
4. **Akar Masalah**:
   Ketidakcocokan model bisnis *Enterprise SaaS* berbasis kursi USD dan penguncian fitur kepatuhan (*Audit Trail*) dengan daya beli laboratorium kecil/CV, ditambah absennya paket perangkat lunak terpasang ringan yang sudah menyatukan pencatatan sampel, impor berkas instrumen, LHU, dan inventori dalam satu instalasi.
5. **Penyelesaian di Aplikasi**:
   - **Modul & Kemasan**: Paket usulan **LIMS Lite** (`04-pasar-vendor-segmentasi.md` §4), memanfaatkan inti *Sample & Lab Data* + *Laboratory Inventory* Dasar + profil basis data ringan `h2` (atau *single-node* PostgreSQL pada pengembangan lanjut) dalam satu berkas `executable WAR` tanpa biaya lisensi per pengguna maupun biaya *add-on* per templat.
   - **Bukti Kode Aktual**: Profil `h2` siap pakai tanpa administrator basis data eksternal (`application.properties`, `LimsContohSeeder` untuk inisialisasi awal), 41 aset statis lokal yang dapat berjalan *offline* tanpa bergantung koneksi internet cepat (`K63`), `LimsResultImporter` (`LimsResultImporter.java:41-410`) yang mendukung impor CSV/TXT/XLS/XLSX generik tanpa biaya per instrumen, pencetakan LHU/CoA standar (`coa.html`), serta manajemen stok FEFO + label *barcode* Code128 (`LimsInvGudangController.java:502`, `BarcodeService.java:16`).
6. **Indikator Keberhasilan**:
   - **Nilai Pembanding Pasar (Terverifikasi)**: `QBench` USD 16.500–25.500/tahun + pelatihan USD 5.000–10.000; `CloudLIMS` hingga USD 310/pengguna/bulan + *add-on* USD 1.200–1.500; sedangkan **LIMS Lite** diusulkan pada kisaran indikatif `[Asumsi]` Rp 15–30 juta/tahun *flat* ($\le 10$ pengguna) tanpa biaya per kursi maupun penguncian *Audit Trail*.
   - **Target Evaluasi (Rencana Pengukuran TA)**: (a) verifikasi instalasi profil `h2` (`java -jar` / `mvn spring-boot:run -Dspring-boot.run.profiles=h2`) berjalan mandiri di mesin spesifikasi standar dengan seluruh 67 kelas uji otomatis lulus, (b) pengujian *Black-box* alur sampel → impor CSV/XLS → LHU → stok keluar FEFO berjalan tanpa ketergantungan internet, dan (c) skor $\text{SUS} \ge 68$ pada skenario pengguna baru tanpa pelatihan panjang.
7. **Kesesuaian dengan Riset Global**:
   Secara langsung menjawab keluhan terbanyak pada skala kecil di korpus keluhan (**60% keluhan skala kecil** atau `6/10` entri berada di kategori `biaya/lisensi`), serta melampaui keterbatasan *MetaLIMS* (`[@heinle2017]`) dan *LIME* (`[@salinas2026]`) dengan menghadirkan alur sampel + LHU + basis data relasional + FEFO secara terpadu.
8. **Sisa Masalah → *Future Development***:
   Menyediakan adaptor migrasi skema **PostgreSQL** terkelola (Flyway/Liquibase) untuk menggantikan ketergantungan berkas tunggal H2 pada pemakaian produksi berkelanjutan (`N24`), serta dukungan *multi-tenant* jika ingin ditawarkan sebagai *shared cloud* berbiaya rendah.

---

## Kasus 7 (Publik — Skala Menengah / PT): Biaya Kustomisasi, Ketergantungan *End-of-Life* LIMS *Open-Source*, & Kegagalan Integrasi Instrumen

1. **Judul Kasus & Skala Organisasi**:
   Alternatif Modern Berbiaya Terprediksi terhadap Kompleksitas Kustomisasi Vendor Komersial dan Risiko Keamanan *Open-Source* Usang pada Laboratorium Menengah (*Menengah / PT* — 11–50 staf).
2. **Skenario Masalah (Sebelum)**:
   Laboratorium jasa pengujian komersial, laboratorium lingkungan terregistrasi KLHK, atau lab QA/QC perusahaan manufaktur skala menengah membutuhkan modul sampel penuh, kepatuhan akreditasi SNI ISO/IEC 17025:2017, serta integrasi data instrumen analitik. Ketika memilih LIMS *enterprise* tradisional, mereka terbentur waktu implementasi 7–12 bulan dan kerumitan kustomisasi yang tidak sebanding dengan ukuran lab. Sebaliknya, ketika mencoba LIMS *open-source* populer seperti *SENAITE/Bika LIMS*, mereka menghadapi ketergantungan pada tumpukan *Python 2.7* yang sudah mencapai *End-of-Life* (EOL), bug kalkulasi pembagian bilangan bulat, degradasi performa CPU pada modul penyimpanan, serta ketiadaan paket validasi dan alur kerja instrumen GC multi-injeksi tanpa skrip tambahan.
3. **Bukti**:
   - **Publik (`K32`, TheBestLIMS — *STARLIMS SelectScience*)**: *"A 2021 SelectScience reviewer from a testing lab (Invivoscribe) found STARLIMS setup and use took a lot of time and effort for a relatively simple lab, after sales promises."*
   - **Publik (`K48`, TheBestLIMS — *QBench G2*)**: *"Nine of the 23 G2 reviews we read report limits on customization or on changing the configuration: settings only QBench can change, fields or client-facing report outputs that cannot be tailored…"*
   - **Publik (`K47`, `K43`, `K44`, *SENAITE/Bika*)**: *"SENAITE 2.x runs on Python 2.7, which no longer receives security fixes… CDC states that Zimbabwe moved from Bika LIMS because it could not cope with the surge in viral load results"* (`K47`); pelambatan CPU akibat *widget* penyimpanan (`K43`); bug pembagian bilangan bulat di Python 2 (`K44`).
   - **Publik (`K64`, `[@klaytong2025]` *(Sumber Penuh)* & `K68`, *1LIMS 2026*)**: Meski **88%** lab di Thailand memakai LIMS komersial, 73% tetap mengetik manual hasil inkubasi (`K64`), dan **50%** lab QA/QC menengah masih mengandalkan *Excel* karena hanya 10% terintegrasi dengan instrumennya (`K68`).
   - **Literatur**: `[@wijaya2022]` *(Sumber Penuh)* mengenai penerjemahan klausul SNI ISO/IEC 17025:2017 di Indonesia; `[@oakley2025]` *(Sumber Penuh)* mengenai tantangan infrastruktur, internet lambat (`K63`), dan keberlanjutan biaya (`K62`).
4. **Akar Masalah**:
   Kesenjangan antara dua ekstrem pasar: vendor komersial menengah–*enterprise* memaksa biaya lisensi tinggi dan kustomisasi tertutup (`K32`, `K48`), sedangkan solusi *open-source* lama menanggung utang teknis bahasa usang (*Python 2.7* EOL) dan keterbatasan konektor instrumen (*GC* maupun alat analitik rutin).
5. **Penyelesaian di Aplikasi**:
   - **Modul & Kemasan**: Paket usulan **LIMS Pro** (`04-pasar-vendor-segmentasi.md` §4) berbasis arsitektur Java/Spring Boot yang menyatukan seluruh 5 modul aktif tanpa biaya per instrumen atau per templat CoA.
   - **Bukti Kode Aktual**: Menyediakan *parser* GC multi-injeksi (`LimsGcReader.java:43-383`) dan impor generik multi-format (`LimsResultImporter.java:41-410`), admin parameter dan batas spesifikasi mandiri tanpa menulis ulang kode (`LimsParamAdminController.java:52`), QMS ISO/IEC 17025:2017 terintegrasi (`LimsQms*Controller.java`), *Maintenance & Calibration* (`LimsMntController.java:438`), serta *Manpower & Scheduling* (`LimsMpsController.java:251`). Aplikasi juga menyertakan 67 berkas uji otomatis (`src/test/java`) untuk verifikasi berkelanjutan, serta tidak mengalami bug pembagian bilangan bulat seperti `K44` karena perhitungan menggunakan tipe presisi *floating-point*/`BigDecimal` di Java.
6. **Indikator Keberhasilan**:
   - **Nilai Pembanding Pasar (Terverifikasi)**: Menghilangkan risiko *Python 2.7 EOL* (`K47`) dan beban *add-on* `QBench`/`CloudLIMS`/`LabKey` (USD 16.500–59.400/tahun); estimasi indikatif `[Asumsi]` paket **LIMS Pro** berkisar Rp 45–95 juta/tahun dengan cakupan QMS + GC + Kalibrasi lengkap.
   - **Target Evaluasi (Rencana Pengukuran TA)**: (a) kelulusan 100% dari 67 berkas tes unit/integrasi otomatis di `src/test/java` ditambah skenario *Black-box* lintas 5 modul, (b) bukti pengurangan langkah manual impor hasil instrumen (GC CSV dan XLS/CSV generik), dan (c) pencapaian skor $\text{SUS} \ge 68$.
7. **Kesesuaian dengan Riset Global**:
   Menjawab temuan survei *Astrix* (`K67`, 47% pengguna LIMS berencana mengganti sistemnya karena rumit dan kurang terintegrasi) dan *1LIMS* (`K68`), sekaligus menjawab kebutuhan laboratorium terakreditasi KAN di Indonesia (`[@masripah2022]`; `[@wijaya2022]`).
8. **Sisa Masalah → *Future Development***:
   Aplikasi LIMS saat ini masih berdiri di atas **Spring Boot 2.7.18 / Java 8** yang dukungan resminya telah berakhir (`pom.xml:10,25`), sehingga harus dimigrasikan ke **Spring Boot 3.x / Java 17+** (`N25`) agar tidak mengulang risiko keamanan *end-of-life* seperti pada `SENAITE 2.x` (`K47`). Selain itu, perlu penambahan tanda tangan digital tersertifikasi BSrE/PSrE (`N23`) dan konektor instrumen non-GC (`N19`) untuk memenuhi kebutuhan penuh segmen PT jasa pengujian.
