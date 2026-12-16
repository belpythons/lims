# Ringkasan Relevansi Referensi — Tugas Akhir LIMS Modular

Sebanyak **46 referensi** terbitan **2017–2026** telah diverifikasi melalui `verifikasi_pustaka.py` (**46 terverifikasi, 0 gagal**). Komposisi meliputi **42 artikel jurnal dan prosiding (91,3%)** serta **4 standar/pedoman resmi (8,7%)**, termasuk **13 jurnal nasional terakreditasi Sinta (Sinta 2–5)**. Seluruh metadata ber-DOI ditarik otomatis dari `doi.org` (CSL-JSON), OpenAlex, Crossref, DOAJ API, dan Unpaywall; standar non-DOI diverifikasi langsung via HTTP `200 OK` ke laman resmi penerbit.

> **Penomoran IEEE `[n]` belum ditetapkan di sini.** Nomor sitasi ditetapkan otomatis berdasarkan urutan kemunculan pertama saat pembangunan naskah (`proposal/build_proposal.py`) memakai kunci `[@kunci]`. Himpunan kunci di bawah memiliki paritas **100% (46/46)** dengan `terverifikasi.json`.

---

## A. Implementasi, Adopsi, Tantangan, dan LIMS *Open-Source*/Awan

| Kunci | Referensi | Dipakai untuk mendukung klaim |
|---|---|---|
| `heinle2017` | C. E. Heinle dkk., *GigaScience*, 2017 | Kebutuhan LIMS berbiaya rendah dengan kolom fleksibel dan kemudahan instalasi bagi laboratorium kecil tanpa staf TI khusus (*MetaLIMS*). |
| `bendou2017` | H. Bendou dkk., *Biopreservation and Biobanking*, 2017 | Kustomisasi LIMS *open-source* (*Bika/Baobab LIMS*) berbasis web klien-peladen untuk penegakan SOP dan standardisasi representasi data sampel. |
| `oakley2025` | T. Oakley dkk., *BMC Medical Informatics and Decision Making*, 25:32, 2025 | Tantangan adopsi LIMS pada lingkungan berkapasitas terbatas (biaya, infrastruktur, pelatihan pengguna) beserta strategi mitigasinya. |
| `oluwole2022` | O. G. Oluwole dkk., *Journal of Molecular Pathology*, 3(4), 2022 | Pelajaran implementasi LIMS multi-lokasi, kontrol mutu spesimen, serta peluang penskalaan (*up-scaling*) sistem. |
| `prabhuvenkatesh2024` | D. Prabhu Venkatesh dkk., *Cureus*, 2024 | Tinjauan komprehensif peran digitalisasi, otomatisasi, dan standardisasi LIMS dalam menekan kesalahan alur kerja serta mempercepat TAT. |
| `klaytong2025` | P. Klaytong dkk., *PLOS ONE*, 20(3), 2025 | Penilaian empiris tingkat pemanfaatan sistem otomatis dan LIMS pada laboratorium di Asia Tenggara sebagai konteks kesenjangan adopsi regional. |
| `saputra2020` | A. B. Saputra & A. Cahyono, *JISKA*, 5(1), 2020 (Sinta 3) | Pemetaan masalah pencatatan laboratorium konvensional berbasis Excel yang terfragmentasi dan perancangan arsitektur LIMS di Indonesia. |
| `wibisono2023` | A. Wibisono dkk., *SISFORMA*, 9(2), 2023 (Sinta 3) | Pengembangan LIMS terintegrasi untuk mengelola puluhan unit laboratorium dari level unit hingga pelaporan pimpinan dengan uji kelayakan pengguna. |

## B. Standar ISO/IEC 17025:2017, Akreditasi KAN/BSN, dan *Data Integrity* (ALCOA+ & 21 CFR Part 11)

| Kunci | Referensi | Dipakai untuk mendukung klaim |
|---|---|---|
| `leaman2020` | D. S. Leaman & B. Hackett, *NIST Handbook 150*, 2020 | Rujukan prosedur dan persyaratan umum akreditasi laboratorium pengujian/kalibrasi yang selaras dengan ISO/IEC 17025:2017. |
| `bsn2018` | Badan Standardisasi Nasional, *SNI ISO/IEC 17025:2017*, 2018 | Landasan regulasi nasional adopsi identik ISO/IEC 17025:2017 yang menjadi acuan akreditasi KAN (klausul 7.5 rekaman teknis & 7.11 kendali data). |
| `fda2018` | U.S. FDA, *Data Integrity and Compliance With Drug CGMP*, 2018 | Definisi resmi prinsip ALCOA, jejak audit elektronik, pelestarian data mentah instrumen, dan pencegahan manipulasi rekaman digital. |
| `mhra2018` | UK MHRA, *'GXP' Data Integrity Guidance and Definitions*, 2018 | Kerangka ALCOA+, tata kelola siklus hidup data mentah dan metadata, serta risiko sistem hibrida kertas-digital pada laboratorium. |
| `blasko2023` | P. Blaško dkk., *Standards*, 3(1), 2023 | Penerapan FMEA berbasis pemikiran risiko ISO/IEC 17025:2017 untuk memetakan dan memitigasi titik kegagalan proses pengujian. |
| `tziakou2023` | E. Tziakou dkk., *Accreditation and Quality Assurance*, 28, 2023 | Sintesis tantangan manajemen risiko harian di laboratorium terakreditasi ISO/IEC 17025 beserta teknik pengendalian kesalahannya. |
| `okezue2020` | M. A. Okezue dkk., *BMC Health Services Research*, 2020 | Bukti statistik penurunan jumlah dan tingkat keparahan ketidaksesuaian audit sebelum vs sesudah akreditasi ISO/IEC 17025. |
| `upendra2025` | V. Upendra, *WJAETS*, 17(2), 2025 | Perbandingan persyaratan *audit trail review* FDA 21 CFR Part 11 dan EU GMP Annex 11 untuk pencatatan kreasi, perubahan, dan penghapusan data. |
| `masripah2022` | Masripah dkk., *Jurnal Standardisasi*, 24(1), 2022 (Sinta 2) | Studi kasus pengendalian mutu laboratorium uji dan kalibrasi di Indonesia berdasarkan SNI ISO/IEC 17025:2017. |
| `wijaya2022` | G. F. Wijaya dkk., *Ultima InfoSys*, 13(1), 2022 (Sinta 3) | Adopsi klausul SNI ISO/IEC 17025:2017 langsung ke dalam perancangan kebutuhan fungsional LIMS di Indonesia. |
| `azzumar2021` | M. Azzumar & M. H. Habibie, *Instrumentasi*, 45(2), 2021 (Sinta 3) | Implementasi LIMS pada laboratorium metrologi nasional BSN untuk memenuhi pengendalian data klausul 7.11 ISO/IEC 17025:2017. |

## C. Integrasi Instrumen, Kromatografi Gas (GC), dan Manajemen Data Analitik

| Kunci | Referensi | Dipakai untuk mendukung klaim |
|---|---|---|
| `koga2024` | T. Koga & T. Miyawaki, *J. Chromatography Open*, 2024 | Evaluasi kinerja sistem identifikasi-kuantifikasi GC otomatis multi-senyawa dan kebutuhan penandaan pengecekan manual saat rasio puncak menyimpang. |
| `johnsen2017` | L. G. Johnsen dkk., *J. Chromatography A*, 2017 | Kompleksitas pengolahan data mentah kromatografi gas dan manfaat otomasi ekstraksi tabel puncak untuk mengurangi beban kerja analis. |
| `neubert2017` | S. Neubert dkk., *SLAS Technology*, 2017 | Arsitektur *Laboratory Execution System* (LES) sebagai lapisan perantara antara instrumen/sub-proses lab dan alur BPMN enterprise. |
| `grand2019` | A. Grand dkk., *Database*, 2019 | Integrasi data heterogen pada LIMS terdistribusi melalui modul kueri terpadu guna menekan waktu entri dan penelusuran data manual. |
| `soi2020` | T. H. Soi, *SAINSTECH*, 30(1), 2020 (Sinta 5) | Konteks keterbatasan perangkat lunak bawaan manufaktur GC di Indonesia dan efisiensi pelaporan hasil uji berbasis integrasi perangkat lunak. |

## D. Kesalahan Transkripsi Manual dan Penurunan *Turnaround Time* (TAT)

| Kunci | Referensi | Dipakai untuk mendukung klaim |
|---|---|---|
| `kaushik2018` | N. Kaushik dkk., *Open Access Emergency Medicine*, 2018 | Dampak langsung penurunan *turnaround time* (TAT) laboratorium terhadap kecepatan pengambilan keputusan operasional hilir. |
| `white2021` | E. White dkk., *BMJ Open Quality*, 10(3), 2021 | Penghapusan langkah administratif manual dan penambahan notifikasi antrean sampel via TI menurunkan rerata TAT serta variabilitas keterlambatan. |
| `guru2025` | R. R. Guru dkk., *Cureus*, 2025 | Bukti kuantitatif perbaikan nilai sigma kesalahan transkripsi pasca-analitik dan TAT setelah intervensi alur kerja terstruktur. |
| `ayu2026` | B. N. Ayu dkk., *RIGGS*, 5(2), 2026 (Sinta 5) | Tinjauan literatur Indonesia mengenai efektivitas integrasi sistem informasi laboratorium dalam memangkas TAT dan galat administrasi. |

## E. Manajemen Inventori Laboratorium (FEFO, Barcode, RFID)

| Kunci | Referensi | Dipakai untuk mendukung klaim |
|---|---|---|
| `salinas2026` | T. M. Salinas dkk., *PLOS ONE*, 21(5), 2026 | Keterbatasan pencatatan stok manual/spreadsheet dan desain sistem inventori reagen berbasis pemindaian *barcode* (*LIME*). |
| `denovya2026` | A. R. Denovya & A. Voutama, *J. Ilmiah Sistem Informasi*, 5(2), 2026 | Pengembangan sistem informasi inventori laboratorium kimia berbasis web memakai model *Prototype* untuk mencegah ketidaksesuaian stok mutasi. |
| `alberto2024` | F. E. Alberto, *Frontiers in Management Science*, 3(3), 2024 | Analisis kelayakan ekonomi dan ROI adopsi RFID untuk visibilitas stok waktu nyata, penurunan penyusutan (*shrinkage*), dan akurasi gudang. |
| `sriwulandarisamsul2023` | Sri Wulandari Samsul dkk., *IJODAS*, 4(2), 2023 (Sinta 2) | Penerapan metode *First Expired First Out* (FEFO) berbasis web dan notifikasi kedaluwarsa/kalibrasi pada gudang bahan medis/laboratorium. |
| `asmar2021` | Asmar & G. B. Putra, *Jurnal Ecotipe*, 8(1), 2021 (Sinta 3) | Rancang bangun sistem inventori alat dan bahan laboratorium berbasis *barcode* untuk menggantikan pencatatan manual peminjaman dan stok. |

## F. Alur Persetujuan Berjenjang, RBAC, dan Direktori Identitas (LDAP)

| Kunci | Referensi | Dipakai untuk mendukung klaim |
|---|---|---|
| `uddin2019` | M. Uddin dkk., *IEEE Access*, 7, 2019 | Model kendali akses dinamis berbasis alur otorisasi tugas dan *Task-Role-Based Access Control* untuk pemisahan tugas (*Segregation of Duties*). |
| `marian2026` | C. V. Marian dkk., *Information*, 17(1), 2026 | Desain dan evaluasi empiris alur persetujuan dokumen terintegrasi direktori identitas (*Active Directory*) yang memangkas waktu siklus persetujuan. |

## G. *Laboratory 4.0* dan Asisten AI di Laboratorium

| Kunci | Referensi | Dipakai untuk mendukung klaim |
|---|---|---|
| `yuen2025` | N. H.-Y. Yuen dkk., *Int. J. Engineering Business Management*, 2025 | Model konseptual **LIMS 4.0** dan identifikasi teknologi pemungkin untuk mengatasi kendala efisiensi operasional serta keandalan laboratorium pengujian komersial (berdasarkan abstrak resmi). |
| `li2024` | C. H. Li dkk., *Proc. IEEE ISPCE*, 2024 | Penggabungan prinsip *Industry 5.0* yang berpusat pada manusia dan kematangan proses ke dalam pengembangan LIMS 4.0 di industri TIC. |
| `li2025` | T. Li dkk., *Applied Sciences*, 15(13), 2025 | Kerangka laboratorium cerdas berbasis AI ("perangkat keras + perangkat lunak + AI") untuk penjadwalan dan pengelolaan sumber daya eksperimen. |

## H. Metodologi *Prototyping*, Pengujian *Black-Box*, Evaluasi SUS, dan Evolusi Skema Basis Data

| Kunci | Referensi | Dipakai untuk mendukung klaim |
|---|---|---|
| `bjarnason2023` | E. Bjarnason dkk., *Empirical Software Engineering*, 28(5), 2023 | Model empiris *Prototyping Aspects Model* (PAM) untuk merancang dan mengevaluasi iterasi prototipe perangkat lunak bersama pengguna. |
| `lewis2018` | J. R. Lewis, *Int. J. Human–Computer Interaction*, 34(7), 2018 | Tinjauan historis dan status *System Usability Scale* (SUS) sebagai kuesioner terstandar yang paling luas digunakan untuk menilai persepsi kegunaan (*perceived usability*), sementara ambang skor `68` dirujuk dari `fachrimunandar2025` dan `mahendra2022`. |
| `lorincz2026` | J. Lorincz dkk., *Sensors*, 26(2), 2026 | Evaluasi efektivitas pengujian *usability* dan SUS antara prototipe dan sistem web produksi (*live system*). |
| `chillon2024` | A. H. Chillón dkk., *IEEE Trans. Knowledge and Data Engineering*, 36(7), 2024 | Pendekatan sistematis evolusi skema basis data relasional untuk menjaga konsistensi skema dan data lintas lingkungan (H2/Oracle). |
| `mahendra2022` | G. S. Mahendra & I. K. A. Asmarajaya, *Sinkron*, 7(4), 2022 (Sinta 3) | Penerapan kombinasi pengujian fungsional *Black Box Testing* dan evaluasi persepsi pengguna *System Usability Scale* (SUS) di Indonesia. |
| `valerian2025` | A. Valerian dkk., *JATI*, 9(4), 2025 (Sinta 4) | Kerangka pengujian perangkat lunak bertingkat (*unit*, *integration*, *system*, dan *validation testing*) berbasis *black-box* pada aplikasi web. |
| `fachrimunandar2025` | Fachri Munandar & Harry Budi Santoso, *IJCS*, 14(1), 2025 (Sinta 4) | Perbaikan antarmuka sistem informasi berskala enterprise di Indonesia menggunakan evaluasi SUS dan prototipe *User-Centered Design*. |
| `syahrohim2026` | I. Syahrohim & J. Parhusip, *JITET*, 14(1), 2026 (Sinta 5) | Kombinasi pengujian *Black Box* (*Equivalence Partitioning* & *Boundary Value Analysis*) dengan SUS pada aplikasi web manajemen gudang. |
