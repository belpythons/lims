# Rekapitulasi Analisis Suara Pengguna LIMS (Internal & Publik)

Dokumen ini merangkum pengolahan kuantitatif dan tematik terhadap **68 butir keluhan/temuan pengguna terverifikasi** yang tersimpan pada [`03-keluhan-pengguna.csv`](03-keluhan-pengguna.csv) (diperoleh pada 15 Desember 2026). Seluruh angka, tabel tabulasi silang (*cross-tab*), persentase, serta grafik pada [`03-keluhan-kategori.png`](03-keluhan-kategori.png) dihitung secara terprogram langsung dari berkas CSV tersebut sehingga bebas perbedaan aritmetika.

## 1. Ringkasan Komposisi Sumber Data

| Sumber Bukti | Jumlah Baris | Persentase | Rincian Cakupan |
|---|---:|---:|---|
| **Internal (Teranonimkan)** | **22** | **32,4%** | 12 keluhan/saran terpilih dari 59 responden Survei Kepuasan Pelanggan Lab 2025 (`K01`–`K12`), 6 temuan Transkrip Rapat LIMS 20 Agu 2026 (`K13`–`K18`), serta 4 catatan teknis alur gas GC dan status implementasi (`K19`–`K22`). |
| **Publik (HTTP `200 OK`)** | **46** | **67,6%** | Ulasan pengguna teragregasi (G2, TrustRadius, Capterra, SelectScience, SoftwareSuggest, SoftwareConnect), dokumentasi resmi & pelacak isu (*GitHub SENAITE*, *Illumina Clarity Known Issues*), survei industri (*Astrix 2020*, *1LIMS 2026*), serta 4 artikel jurnal akses terbuka terverifikasi (`[@oakley2025]`, `[@klaytong2025]`, `[@salinas2026]`, `[@denovya2026]`) pada `K23`–`K68`. |
| **Total** | **68** | **100,0%** | **28 URL publik unik (100% HTTP `200 OK`) + 3 kanal rujukan internal teranonimkan (`internal://`)**. |

Distribusi sentimen pada keseluruhan korpus terdiri atas **35** entri bersentimen `negatif` (51,5%), **32** entri bersentimen `campuran` (47,1%, umumnya memuji stabilitas inti tetapi mengeluhkan biaya/UI/kustomisasi), dan **1** entri bersentimen `positif-kritis` (1,5%, menilai layanan secara umum baik namun menuntut perbaikan spesifik). Seluruh pemrosesan dokumen internal telah melewati penyaringan daftar hitam anonimisasi (**0 kemunculan** nama perusahaan, unit internal, situs spesifik, maupun identitas personal).

---

## 2. Tabulasi Silang Kategori Keluhan × Skala Organisasi

Catatan: Nilai `CV` pada kolom `skala_organisasi` tidak muncul terpisah karena laboratorium kecil dan rintisan lokal/akademik dikelompokkan konsisten ke dalam kategori `kecil` (10 baris; termasuk studi laboratorium kimia Indonesia `K66` dan lab rintisan/akademik `K37`, `K41`, `K44`, `K46`, `K50`, `K53`, `K55`, `K59`, `K65`).

| Kategori Keluhan | `enterprise` | `menengah` | `kecil` | `tidak disebut` | Total | Persentase |
|---|---:|---:|---:|---:|---:|---:|
| **UI/UX rumit** | 7 | 2 | 1 | 0 | **10** | **14,7%** |
| **kinerja/lambat** | 4 | 3 | 1 | 0 | **8** | **11,8%** |
| **biaya/lisensi** | 0 | 1 | 6 | 0 | **7** | **10,3%** |
| **integrasi instrumen** | 5 | 2 | 0 | 0 | **7** | **10,3%** |
| **kepatuhan/audit trail** | 5 | 1 | 0 | 1 | **7** | **10,3%** |
| **kustomisasi sulit** | 4 | 2 | 0 | 0 | **6** | **8,8%** |
| **laporan/CoA kaku** | 5 | 1 | 0 | 0 | **6** | **8,8%** |
| **implementasi lama/gagal** | 2 | 2 | 0 | 0 | **4** | **5,9%** |
| **input manual/transkripsi** | 2 | 1 | 1 | 0 | **4** | **5,9%** |
| **skalabilitas** | 2 | 1 | 0 | 0 | **3** | **4,4%** |
| **pelatihan** | 1 | 0 | 0 | 1 | **2** | **2,9%** |
| **vendor lock-in/migrasi data** | 1 | 1 | 0 | 0 | **2** | **2,9%** |
| **dukungan vendor** | 1 | 0 | 0 | 0 | **1** | **1,5%** |
| **inventori** | 0 | 0 | 1 | 0 | **1** | **1,5%** |
| **Total Keseluruhan** | **39** | **17** | **10** | **2** | **68** | **100,0%** |

![Distribusi Kategori Keluhan Pengguna LIMS](03-keluhan-kategori.png)

### Distribusi Frekuensi Menurut Vendor / Sistem

| Vendor / Kategori Sistem | Jumlah Entri | Persentase | ID Terkait |
|---|---:|---:|---|
| LIMS Lokal/Umum | 15 | 22,1% | `K15`, `K16`, `K17`, `K18`, `K19`, `K20`, `K21`, `K22`, `K62`, `K63`, `K64`, `K65`, `K66`, `K67`, `K68` |
| PODS / Sistem Lama | 14 | 20,6% | `K01`, `K02`, `K03`, `K04`, `K05`, `K06`, `K07`, `K08`, `K09`, `K10`, `K11`, `K12`, `K13`, `K14` |
| SENAITE/Bika | 5 | 7,4% | `K43`, `K44`, `K45`, `K46`, `K47` |
| LabWare | 4 | 5,9% | `K23`, `K24`, `K25`, `K26` |
| STARLIMS | 4 | 5,9% | `K30`, `K31`, `K32`, `K33` |
| Benchling | 3 | 4,4% | `K37`, `K38`, `K39` |
| CloudLIMS | 3 | 4,4% | `K51`, `K52`, `K53` |
| LabKey | 3 | 4,4% | `K40`, `K41`, `K42` |
| LabVantage | 3 | 4,4% | `K27`, `K28`, `K29` |
| QBench | 3 | 4,4% | `K48`, `K49`, `K50` |
| SampleManager | 3 | 4,4% | `K34`, `K35`, `K36` |
| Clarity LIMS | 2 | 2,9% | `K60`, `K61` |
| Labguru | 2 | 2,9% | `K54`, `K55` |
| Matrix Gemini | 2 | 2,9% | `K58`, `K59` |
| eLabNext | 2 | 2,9% | `K56`, `K57` |

---

## 3. Lima Kategori Keluhan Teratas beserta Kutipan Representatif

Berdasarkan tabulasi silang di atas, lima kategori teratas mencakup **39 dari 68 keluhan (57,4%)** dengan dua peringkat tertinggi berdiri sendiri (`UI/UX rumit` dan `kinerja/lambat`) serta tiga kategori berbagi peringkat ketiga (`kepatuhan/audit trail`, `integrasi instrumen`, dan `biaya/lisensi`):

### 3.1 UI/UX rumit (10 temuan; 14,7%)

Keluhan antarmuka yang tidak intuitif, padat, tidak konsisten antarmodul, tidak responsif pada perangkat layar kecil/tablet, atau memaksa alur kerja kaku mendominasi baik pada sistem warisan internal maupun LIMS komersial mapan.

- **`K09` (PODS / Sistem Lama, enterprise, Internal (Survei Kepuasan Pelanggan Lab 2025, Responden R48))**: *"Saat ini proses membaca datai PODS untuk analisa gas/LNG tidak bisa langsung dibaca secara sekaligus untuk range waktu yang ditentukan. Ini berbeda dengan PODS versi lama yang bisa membaca beberapa data sekaligus dalam periode waktu yang ditentukan…"* — Responden R48 memberi skor terendah karena sistem lama tidak mampu menampilkan data analisa gas/LNG secara agregat rentang tanggal dan lambat menginfokan hasil menyimpang (teranonimkan).
- **`K24` (LabWare, enterprise, TheBestLIMS (Ringkasan 23 Ulasan G2 — LabWare LIMS))**: *"Seven of the 23 G2 reviews we read describe the interface as dated, inconsistent from module to module, unintuitive or occasionally unclear."* — Hampir sepertiga ulasan G2 menilai antarmuka LabWare usang dan tidak konsisten antarmodul.
- **`K30` (STARLIMS, enterprise, TheBestLIMS (Ringkasan 17 Ulasan G2 — STARLIMS))**: *"Six of the 17 G2 reviews we read criticise the interface: four that of the LIMS itself, described as unfriendly, crowded, not beautiful or in need of simplification, and two that of the SDMS or ELN components."* — Ulasan G2 2023–2026 mengkritik antarmuka STARLIMS yang padat dan kurang ramah pengguna pada modul inti maupun SDMS/ELN.
- **`K56` (eLabNext, menengah, TheBestLIMS (Ringkasan 22 Ulasan G2 — SciSure / eLabNext))**: *"Five of the 22 G2 reviews we read report navigation problems: links or tabs that lead nowhere (three) or notebooks and documents that are hard to locate (two)… Three of the 22 G2 reviews we read find adding files tedious, one file at a time, including to an existing sample page."* — Pengguna eLabNext mengeluhkan tautan/tab navigasi membingungkan serta unggah berkas lampiran satu per satu pada halaman sampel.

### 3.2 kinerja/lambat (8 temuan; 11,8%)

Keterlambatan muncul pada dua sisi: waktu respons aplikasi saat memuat dataset besar/penyimpanan sampel (*bottleneck* server atau basis data) dan keterlambatan penyelesaian analisis (*turnaround time*) operasional.

- **`K10` (PODS / Sistem Lama, enterprise, Internal (Survei Kepuasan Pelanggan Lab 2025, Responden R49))**: *"BEBERAPA WAKTU LALU SAAT ANAYSIS GASING UP KAPAL ASING WAKTU YANG DIBUTUHKAN UNTUK MEMPEROLEH HASIL CUKUP LAMA SEKITAR 3 JAM"* — Responden R49 melaporkan waktu tunggu hasil analisis gas pengisian kapal mencapai sekitar 3 jam (teranonimkan).
- **`K31` (STARLIMS, enterprise, TheBestLIMS (Ringkasan 17 Ulasan G2 — STARLIMS))**: *"Five of the 17 G2 reviews we read report slow performance: with large data volumes (two reviews), in results entry, in SDMS data uploads, and in some regions of the world."* — Keluhan kinerja lambat muncul terutama pada entri hasil uji, unggah data SDMS, dan volume data besar.
- **`K43` (SENAITE/Bika, menengah, GitHub Issue senaite.storage #2 (SENAITE Open-Source))**: *"Adding samples (Senaite Storage), recovering the sample is taking too much time. Slows the entire LIMS website down"* — Masalah nyata pengguna SENAITE di mana widget referensi penyimpanan memicu penggunaan CPU tinggi dan melambatkan seluruh situs web.
- **`K63` (LIMS Lokal/Umum, menengah, BMC Medical Informatics (Oakley et al., 2025 — Responden Klinisi))**: *"With the internet issues that we encountered at some point the system can be very slow or difficult to access due to internet connection."* — 54% ilmuwan dan responden klinisi melaporkan koneksi internet lambat menjadi hambatan utama akses LIMS serta perlunya dukungan bahasa lokal (Tetum/Bahasa Indonesia).

### 3.3 biaya/lisensi (7 temuan; 10,3%)

Hambatan biaya sangat terkonsentrasi pada laboratorium skala `kecil` (6 dari 7 entri) dan `menengah`, mencakup harga berbasis kuotasi tinggi, penguncian fitur wajib seperti *Audit Trail* di paket *Enterprise*, biaya tersembunyi (*add-on* konektor/templat laporan), hingga risiko terputusnya layanan saat dana langganan berhenti.

- **`K37` (Benchling, kecil, LabSoftwareGuide (Best LIMS Software 2026 — Benchling))**: *"Pricing is structured for funded biotech — not well-suited to early-stage startups or academic labs with limited budgets"* — Model harga komersial Benchling dirancang untuk biotek berpendanaan besar sehingga memberatkan lab kecil atau rintisan.
- **`K46` (SENAITE/Bika, kecil, Bika Lab Systems (Analisis Diskusi Reddit Open-Source LIMS, 2025))**: *"They say it's free, but actually it's not… Most of the field is managed by paper notebooks and boss-spoken orders xd"* — Walaupun kode gratis, lab kecil tetap menghadapi biaya jasa konfigurasi/dukungan profesional dan inersia pencatatan kertas.
- **`K53` (CloudLIMS, kecil, TheBestLIMS (Analisis Harga & Ulasan — CloudLIMS))**: *"Several services are billed on top of the per-user subscription: instrument formats beyond CSV and XLS, new report templates, software integrations, extra storage, training beyond 7 hours and data export"* — Biaya tambahan USD 1.200/tahun per instrumen non-CSV/XLS, USD 1.500 per templat laporan baru, dan pelatihan >7 jam menaikkan TCO lab kecil.
- **`K62` (LIMS Lokal/Umum, menengah, BMC Medical Informatics (Oakley et al., 2025 — Responden Ilmuwan Lab))**: *"Money. If no more fund then the contract is cut off and back to manual life."* — Kutipan langsung ilmuwan lab di Timor-Leste mengenai risiko terputusnya langganan LIMS komersial bila pendanaan pemeliharaan berakhir (84% staf juga melaporkan harus mencari jalan memutar).

### 3.4 integrasi instrumen (7 temuan; 10,3%)

Kegagalan integrasi otomatis antara instrumen analitik (seperti *gas chromatography*, *analyzer*, atau *sequencer*) dan LIMS memaksa penyalinan manual, keterbatasan format berkas, serta ketergantungan pada pemrogram atau biaya tambahan.

- **`K16` (LIMS Lokal/Umum, enterprise, Internal (Transkrip Rapat LIMS 20 Agu 2026, Bagian 11))**: *"Nah, tapi yang ini dia masih berupa hanya file CSV doang. Jadi kalau misalkan saya plot ini, nah ngebaca kan karena dia enggak ngebaca kolomnya kayak parameter nilai itu tidak dikenali jadi dia enggak ada muncul sama sekali."* — Anggota Tim 3 melaporkan kegagalan pembacaan CSV awal karena nama kolom dan kode parameter instrumen belum terpetakan ke master uji (teranonimkan).
- **`K19` (LIMS Lokal/Umum, enterprise, Internal (Catatan Alur Gas/GC LIMS, 26 Agu 2026))**: *"parameternya itu kayak pH dll, sedangkan komposisi itu kayak oxygen, nitrogen dll itu sub parameter nya… kalau dari non routine register itu mana ada yang kayak gitu, otomatis parameternya nggak nyambung."* — Klien mengeluhkan 11 senyawa GC awalnya terdaftar sejajar pH tanpa induk grup sehingga analis harus mencentang belasan parameter manual (teranonimkan).
- **`K36` (SampleManager, enterprise, TheBestLIMS (Ringkasan 24 Ulasan G2 — Thermo Fisher SampleManager))**: *"Three of the 24 G2 reviews we read describe integration work as hard: analyser communication that only programmers can set up, importing data from varied file formats, and interface modules that lag behind newer APIs."* — Integrasi instrumen non-standar memerlukan pemrogram khusus karena modul antarmuka tertinggal dari API modern.
- **`K68` (LIMS Lokal/Umum, menengah, 1LIMS (2026 State of Lab Digitalization Report — 110 Lab QA/QC))**: *"1 in 2 labs still rely on Excel to fill the gaps their other tools leave open… Only 1 in 10 labs surveyed have their instruments and software fully integrated."* — Survei 110 lab QA/QC (85% tim 16+ staf) membuktikan 90% lab belum terintegrasi penuh dengan instrumen sehingga separuh pengguna LIMS masih memakai Excel harian.

### 3.5 kepatuhan/audit trail (7 temuan; 10,3%)

Kesenjangan tata kelola mutu meliputi ketiadaan batas spesifikasi min/maks otomatis, berkas mentah instrumen (*raw CSV*) yang belum tersimpan sebagai bukti audit, isolasi akses antar-analis, dan ketiadaan paket validasi formal pada perangkat lunak *open-source*.

- **`K04` (PODS / Sistem Lama, enterprise, Internal (Survei Kepuasan Pelanggan Lab 2025, Responden R34))**: *"untuk nilai rentang minimum atau maksimum batasan hasil lab yang sesuai spesifikasi dilampirkan semuanya di PODS (contoh: nilai foam tendency di sample amine tidak ada batasannya di PODS)"* — Responden R34 menyoroti absennya batas spesifikasi min/maks pada PODS sehingga status kesesuaian hasil tidak otomatis terlihat (teranonimkan).
- **`K15` (LIMS Lokal/Umum, enterprise, Internal (Transkrip Rapat LIMS 20 Agu 2026, Bagian 11))**: *"Gimana caranya aku bisa tahu file-nya rata-rata sebelum dua tadi yang sebelum dirata-rata untuk di gas? … file raw-nya yang sebelum dirata-rata itu kan dua tadi itu yang mana file-nya sebagai apa ya sebagai evidence aja kok itu rata-ratanya rata-rata dari ini loh."* — Anggota Tim 1 menegaskan berkas CSV mentah tiap injeksi GC wajib disimpan sebagai bukti audit sebelum dihitung rata-rata (teranonimkan).
- **`K17` (LIMS Lokal/Umum, enterprise, Internal (Transkrip Rapat LIMS 20 Agu 2026, Bagian 9))**: *"…setelah disposisi netuin siapa yang ngerjain kerjaan kan… itu dari supervisor nah yang isi ini yang kalau roles-nya tadi itu ee misalnya kita set kalau yang bersangkutan itu ada ada kompetensi personel enggak? Belum ada, belum ada. Belum ada. Harusnya nanti dia ngelink kompetensi personel."* — Anggota Tim 1 menyoroti belum terhubungnya penugasan sampel dengan matriks kompetensi dan sertifikasi personel sesuai ISO 17025 (teranonimkan).
- **`K45` (SENAITE/Bika, tidak disebut, Bika Lab Systems (Analisis Diskusi Reddit Open-Source LIMS, 2025))**: *"In heavily regulated disciplines like pharma, a poster pointed out that the lack of formal system validation and vendor qualification in OS LIMS is a blocker."* — Ketiadaan paket validasi formal dan kualifikasi vendor menjadi penghalang utama adopsi LIMS open-source di industri teregulasi ketat.

Selain lima kategori utama tersebut, dua kategori berikutnya—**`laporan/CoA kaku` (6 temuan; 8,8%)** dan **`kustomisasi sulit` (6 temuan; 8,8%)**—menunjukkan pola yang konsisten: pengguna internal mengeluhkan LHU masih dibagikan sebagai pindaian kamera atau mudah terlupa dikirim (`K07`, `K08`), sedangkan pengguna vendor global (`LabWare`, `LabVantage`, `SampleManager`, `LabKey`, `QBench`) menyoroti ketergantungan tinggi pada bahasa skrip khusus vendor atau tim implementasi (`K25`, `K27`, `K29`, `K34`, `K48`).

---

## 4. Jawaban Kritis atas Tiga Pertanyaan Utama Riset Pengguna

### 4.1 Apakah Laboratorium di Indonesia maupun Global Benar-Benar Membutuhkan LIMS?

**Ya—kebutuhan terhadap LIMS bersifat mendesak dan nyata**, namun masalah utama saat ini bergeser dari sekadar "memiliki sistem digital" menjadi **menghilangkan proses terputus (*fragmented workflows*) dan ketergantungan pada Excel atau kertas**:

1. **Bukti empiris internal lokasi penelitian (Indonesia)**: Meskipun Survei Kepuasan Pelanggan Lab 2025 (59 responden) mencatat skor rata-rata tinggi sebesar **4,51/5,00**, analisis umpan balik menunjukkan **45% komentar bersifat korektif**, didominasi aspek pelaporan (**18%**) dan komunikasi (**14%**). Responden mengeluhkan keterlambatan LHU (`K01`), waktu tunggu analisis gas pengisian kapal hingga ~3 jam (`K10`), dokumen hasil uji berbentuk pindaian kamera (`K07`), tidak adanya batas spesifikasi min/maks pada sistem lama (`K04`, `K05`), hingga ketidakmampuan menarik tren rentang tanggal (`K03`, `K09`). Transkrip rapat 20 Agustus 2026 mengonfirmasi bahwa sistem lama `PODS` hanya mengubah formulir kertas menjadi tiket permintaan tanpa rantai pelacakan ke preparasi, pengujian, validasi, dan pelaporan (`K13`), serta membolehkan teks bebas tanpa master katalog (`K14`).
2. **Bukti literatur laboratorium Indonesia**: Studi terbaru pada laboratorium kimia di Indonesia (`[@denovya2026]`, `K66`) menegaskan bahwa pengelolaan inventaris dan pencatatan manual tetap menimbulkan selisih stok, inkonsistensi data, dan keterlambatan laporan. Temuan serupa pada studi implementasi LIMS nasional di laboratorium kesehatan lingkungan, balai pengujian, dan kalibrasi (`[@saputra2020]`; `[@azzumar2021]`; `[@wibisono2023]`) membuktikan kebutuhan LIMS terintegrasi untuk memenuhi ketertelusuran ISO/IEC 17025 pada ribuan laboratorium terakreditasi KAN.
3. **Bukti survei global & Asia Tenggara**: Laporan *1LIMS 2026 State of Lab Digitalization* terhadap 110 laboratorium QA/QC (`K68`) menunjukkan **83% laboratorium telah mengoperasikan LIMS**, namun hanya **20%** yang terdigitalisasi penuh, **50%** masih bergantung pada Excel harian, dan hanya **1 dari 10** yang terhubung langsung ke instrumen. Di Asia Tenggara, survei 81 laboratorium mikrobiologi di Thailand (`[@klaytong2025]`, `K64`) mendapati bahwa walau **88%** memakai LIMS komersial, mayoritas tetap mengetik ulang hasil alat otomatis secara manual (73% untuk data inkubasi). Sementara itu, survei global Astrix (`K67`) mencatat **75%** organisasi telah memakai LIMS tetapi **47%** berencana mengganti atau menambah LIMS baru karena ketidakpuasan dan rendahnya integrasi.

### 4.2 Apa Keluhan yang Paling Sering Muncul di Sistem LIMS yang Ada?

Dari pengolahan **68 keluhan terverifikasi**, keluhan paling dominan berpusat pada lima titik friksi operasional dan ekonomis:

1. **Antarmuka Rumit & Alur Tidak Ramah Pengguna (`UI/UX rumit`, 10 entri / 14,7%)**: Muncul lintas skala, mulai dari keluhan antarmuka *legacy* usang dan tidak konsisten antarmodul pada `LabWare` (`K24`), `STARLIMS` (`K30`), dan `eLabNext` (`K56`), hingga tumpang-tindih tata letak web dan belum responsifnya tampilan tablet pada pengembangan awal LIMS internal (`K18`, `K20`).
2. **Kinerja Lambat & *Turnaround Time* Panjang (`kinerja/lambat`, 8 entri / 11,8%)**: Terjadi pada pemrosesan volume data besar dan unggah SDMS di `STARLIMS` (`K31`), ketergantungan pada ketersediaan server tunggal di `SampleManager` (`K35`), *widget* penyimpanan yang membebani CPU di `SENAITE` (`K43`), batas konfigurasi Tomcat/Apache di `Clarity LIMS` (`K60`), maupun koneksi internet lambat di negara berkembang (`[@oakley2025]`, `K63`).
3. **Celah Kepatuhan, Bukti Audit, & Batas Spesifikasi (`kepatuhan/audit trail`, 7 entri / 10,3%)**: Meliputi tiadanya penanda otomatis *off-spec* (`K04`, `K05`), keharusan menyimpan berkas CSV mentah multi-injeksi sebelum dirata-rata (`K15`), penugasan sampel tanpa tautan kompetensi personel (`K17`), isolasi akses antar-analis (`K21`), penguncian *Audit Trail* di paket mahal (`K50`), hingga absennya dokumen validasi pada solusi *open-source* (`K45`).
4. **Lemahnya Integrasi Instrumen & Dominasi Input Manual (`integrasi instrumen`, 7 entri / 10,3%; `input manual/transkripsi`, 4 entri / 5,9%)**: Hanya 10% laboratorium pada survei `1LIMS` yang menghubungkan instrumennya secara penuh (`K68`), dan 36% responden Astrix menilai sistemnya belum terintegrasi (`K67`). Di internal, 11 senyawa gas GC sempat menuntut pencentangan manual sebelum hierarki induk `GAS-COMP` dan pembaca *CSV* GC dibangun (`K16`, `K19`).
5. **Biaya Lisensi Tinggi, *Add-on* Tersembunyi, & Risiko Keberlanjutan (`biaya/lisensi`, 7 entri / 10,3%)**: Sangat menekan laboratorium skala `kecil` dan `menengah` akibat harga kuotasi tertutup (`K37`, `K54`), biaya tambahan untuk format instrumen dan templat CoA baru (`K53`), serta risiko operasional kembali ke kertas jika kontrak langganan tidak diperpanjang (`K62`).

### 4.3 LIMS Mana yang Paling Banyak Digunakan serta Pujian dan Kritik terhadapnya?

Dalam survei pasar lintas industri Astrix (*n* perusahaan dengan 51% berskala >500 karyawan, `K67`), pangsa penggunaan LIMS tertinggi ditempati oleh **Thermo Fisher SampleManager (27%)**, **STARLIMS (17%)**, **LabWare (15%)**, **LabVantage (7%)**, **PerkinElmer (5%)**, dan **Benchling (5%)**. Sementara itu, pada segmen menengah, biotek/R&D, dan *open-source*, **QBench**, **CloudLIMS**, **LabKey**, **Labguru**, **eLabNext**, **Matrix Gemini**, **Illumina Clarity LIMS**, serta **SENAITE/Bika LIMS** menjadi pemain rujukan utama. Pujian dan kritik terverifikasi dari korpus dirangkum pada tabel berikut:

| LIMS / Platform | Posisi Penggunaan & Target Utama | Pujian Utama (Kekuatan Terverifikasi) | Kritik Utama (Keluhan Terverifikasi & ID CSV) |
|---|---|---|---|
| **Thermo Fisher SampleManager** | Pangsa #1 survei Astrix (27%); kimia, migas, farmasi *enterprise* | Sangat kaya fitur untuk proses terstandar berskala besar dan terintegrasi ekosistem Thermo Fisher (`K34`–`K36`) | Implementasi rata-rata ~7 bulan; kustomisasi berlebihan menyulitkan navigasi (`K34`), ketergantungan total pada ketersediaan server (`K35`), dan integrasi alat non-standar butuh pemrogram khusus (`K36`) |
| **STARLIMS (Abbott)** | Pangsa #2 survei Astrix (17%); QC manufaktur, klinis, forensik, minyak/kimia | Cakupan fungsional menyeluruh (LIMS + SDMS + ELN) dan kesiapan kepatuhan GxP/ISO 17025 | Antarmuka padat dan kurang ramah pengguna (`K30`), lambat pada volume data besar/SDMS (`K31`), implementasi berat bagi lab sederhana (`K32`), dan *lock-in* pemeliharaan tunggal (`K33`) |
| **LabWare LIMS** | Pangsa #3 survei Astrix (15%); pemimpin *enterprise* farmasi & manufaktur global | Sangat fleksibel dan tangguh menangani alur kerja kompleks serta ribuan pengguna secara stabil | Antarmuka usang dan tidak konsisten antarmodul (`K23`, `K24`), ketergantungan pada bahasa *LIMS Basic* dan konsultan mahal (`K25`), serta implementasi berbulan-bulan hingga >1 tahun (`K26`) |
| **LabVantage** | Pangsa #4 survei Astrix (7%); lab *enterprise* berbasis web penuh | Arsitektur 100% peramban dan pustaka kepatuhan regulasi yang matang | Tidak siap pakai langsung (*out-of-the-box*) tanpa kustomisasi intensif (`K27`), kurva belajar curam (`K28`), dan butuh staf TI khusus untuk proyek serta integrasi (`K29`) |
| **Benchling** | Pangsa 5% (Astrix) dan sangat populer di R&D bioteknologi/biologi molekuler | Kolaborasi ELN + *Registry* molekul + *Workflows* modern serta paket akademik dasar gratis | Harga komersial tinggi untuk lab kecil/berpendanaan terbatas (`K37`), migrasi data keluar sulit (`K38`), dan ketiadaan fitur QC rutin seperti penerbitan CoA (`K39`) |
| **QBench & CloudLIMS** | Segmen SaaS UKM/menengah dan lab uji/biobank beranggaran transparan | Harga terpublikasi jelas, *onboarding* lebih cepat daripada vendor *enterprise*, serta portal pelanggan | QBench membatasi kustomisasi kolom/CoA (`K48`), berorientasi tes bukan *batch* (`K49`), dan mengunci *Audit Trail* di paket *Enterprise* (`K50`); CloudLIMS membebankan biaya *add-on* format instrumen/laporan (`K53`) dan terbatas untuk jaringan lab besar (`K52`) |
| **LabKey, Labguru, eLabNext, Matrix Gemini, Clarity LIMS** | Ceruk riset biomedis, ELN+inventori R&D, konfigurasi tanpa kode, dan sekuensing NGS | LabKey kuat di *data-science*; Labguru/eLabNext kuat di ELN riset; Matrix Gemini fleksibel tanpa kode; Clarity unggul untuk sekuensing Illumina | Ketergantungan integrasi kustom (`K42`), kinerja dataset besar (`K41`), navigasi & ketiadaan modul GMP penuh (`K56`, `K57`), biaya & pelatihan intensif (`K58`, `K59`), serta penghentian modul pelaporan & penguncian ekosistem Illumina (`K60`, `K61`) |
| **SENAITE / Bika LIMS** | Solusi *open-source* terkemuka untuk lab dengan tim TI internal | Biaya lisensi awal nol (`$0`), kode sumber terbuka, dan komunitas aktif untuk laboratorium kecil-menengah | Tumpukan Python 2.7 yang telah mencapai EOL (`K47`), bug kalkulasi pembagian bilangan bulat (`K44`), degradasi kinerja pada modul penyimpanan (`K43`), keterbatasan skalabilitas lonjakan sampel (`K47`), serta ketiadaan validasi formal untuk audit ketat (`K45`, `K46`) |
| **Sistem Warisan (`PODS`) vs LIMS Internal Baru** | Konteks lokasi penelitian (lab uji proses & lingkungan industri energi Indonesia) | `PODS` dahulu membantu digitalisasi awal tiket permintaan; LIMS baru menyatukan 5 modul + parser GC otomatis + Oracle XE | `PODS` gagal pada rantai status putus (`K13`), teks bebas (`K14`), ketiadaan batas spek (`K04`), dan LHU pindaian (`K07`); pada tahap pengembangan awal LIMS baru muncul isu tumpang-tindih UI (`K18`), pemetaan parameter GC (`K16`, `K19`), isolasi peran (`K21`), dan transisi H2 ke Oracle (`K22`) |

Implikasi desain bagi LIMS yang dikembangkan pada studi ini sangat jelas: **keunggulan kompetitif tidak berasal dari peniruan kerumitan vendor *enterprise*, melainkan dari penghapusan biaya lisensi per kursi/per modul alat, penyediaan alur 5 modul terpadu (termasuk QMS ISO/IEC 17025 dan inventori FEFO/RFID), pembacaan otomatis hasil instrumen (GC multi-injeksi dan Excel/CSV generik) beserta arsip bukti mentah, serta fleksibilitas basis data (`H2` ringan hingga `Oracle`/`PostgreSQL` *enterprise*)**.
