# Ringkasan Eksekutif — Riset LIMS Modular, Proposal Tugas Akhir, dan *Pitch Deck*

Dokumen ini merangkum temuan inti Fase 1–7 sebagai bahan penyusunan **Proposal Tugas Akhir STITEK Bontang (2026)** dan ***Pitch Deck* 14 *slide***. Seluruh data kode, pustaka, keluhan pengguna, dan profil lokasi penelitian (**Laboratorium sebuah perusahaan pengolahan gas alam cair (LNG) di Bontang, Kalimantan Timur**) telah terverifikasi dan teranonimkan.

---

## 1. Masalah Inti & Temuan Riset Empiris (68 Keluhan + 46 Pustaka)

Pengujian laboratorium di berbagai skala mengalami keterputusan alur kerja (*fragmented workflow*) akibat perpindahan data hasil uji secara manual dari instrumen ke kertas/*Excel*, sistem tiket lama, hingga Laporan Hasil Uji (LHU). Di lokasi penelitian, sistem lama `PODS` hanya menggantikan formulir menjadi tiket permintaan tanpa rantai status (`K13`), mengizinkan teks bebas tanpa katalog (`K14`), tidak menampilkan batas spesifikasi min–maks (`K04`, `K05`), gagal menarik tren gas/LNG lintas rentang tanggal (`K09`), dan mencatat waktu tunggu *gasing-up* kapal sekitar 3 jam (`K10`). Survei kepuasan pelanggan 2025 (59 responden; skor 4,51/5,00) merekam **45%** umpan balik korektif—didominasi **Pelaporan (18%)** dan **Komunikasi (14%)**.

Analisis terhadap **46 pustaka terverifikasi** (2017–2026; **91,3%** artikel jurnal/prosiding, **13 jurnal Sinta**) dan **68 keluhan pengguna LIMS** (22 internal + 46 publik) memperlihatkan pola serupa:
- **5 keluhan teratas (57,4%)**: *UI/UX rumit* (`14,7%`), *kinerja/lambat* (`11,8%`), *biaya/lisensi* (`10,3%`; **60% keluhan skala kecil**), *integrasi instrumen* (`10,3%`), dan *kepatuhan/audit trail* (`10,3%`).
- **Kesenjangan adopsi**: **90%** lab QA/QC global belum terintegrasi penuh dengan instrumen dan **50%** masih memakai *Excel* harian (`K68`), **73%** lab di studi Asia Tenggara tetap mengetik manual hasil alat otomatis (`[@klaytong2025]`, `K64`), serta **47%** pengguna global berencana mengganti LIMS-nya (`K67`).

---

## 2. Judul Utama Terpilih & Rumusan Masalah

Pemeringkatan 4 kriteria pada `05-matriks-keterlacakan.md` menempatkan kandidat **Integrasi Instrumen GC** di peringkat pertama (**19,5/20**; mengungguli Inventori `16,0/20` dan *Approval* LDAP `12,0/20`) sebagai **Judul Utama**:

> **Integrasi Otomatis Data Kromatografi Gas pada *Laboratory Information Management System* Modular Skala CV hingga *Enterprise* untuk Menekan Kesalahan Transkripsi** *(19 kata)*

Penelitian merumuskan solusi impor otomatis CSV GC multi-injeksi (`GAS-COMP`, perata-rataan dinamis, penanda `Manual Mod.`, arsip *raw CSV* sesuai ALCOA+ dan SNI ISO/IEC 17025:2017) dalam arsitektur LIMS modular lintas skala serta mengukur fungsionalitas, efisiensi langkah/waktu, dan kegunaannya.

---

## 3. Profil Aplikasi, Keterlacakan, dan Studi Kasus

Aplikasi dibangun memakai **Java 8**, **Spring Boot 2.7.18**, **Thymeleaf**, **Spring Security + LDAP/DAO**, dan **Oracle 11g XE** (*default* produksi `ddl-auto=validate`) serta profil **H2**, dikemas sebagai *executable WAR* dengan 41 aset statis *offline*. Metrik repositori terverifikasi mencatat **180 kelas Java utama (57.892 LOC)**, **67 berkas uji (10.330 LOC)**, **174 *template* HTML (44.707 LOC)**, **57 tabel Oracle**, dan **440 *commit* Git**.

Lima modul aktif yang berjalan di produksi meliputi:
1. **Sample & Lab Data**: Alur 7 tahap (*Register → Approval → Reception/Barcode → Preparation → Result Entry → Validation → LHU*), *parser* CSV GC multi-injeksi (`LimsGcReader`, `LimsGcRun`), impor generik CSV/TXT/XLS/XLSX (`LimsResultImporter`), penanda *off-spec* (`LimsSpecTitik`), `routine-result`, `trending`, *Shift Report*, dan isolasi analis (`tolakUbah`).
2. **QMS ISO/IEC 17025:2017**: Dokumen induk/terkendali, kaji ulang, audit internal/eksternal multi-bukti, CSAT, validasi metode & ketidakpastian, matriks kompetensi personel, uji profisiensi, dan *Monthly Report*.
3. **Manpower & Scheduling**: Dashboard *on-duty*, roster shift, master personel, dan agenda lab.
4. **Maintenance & Calibration**: Register aset, jadwal kalibrasi/PM, disposisi surel kerusakan, dan monitoring inspeksi 193 *bomb cylinder*.
5. **Laboratory Inventory**: Stok dinamis berbasis mutasi `INV_TRX`, kaidah FEFO, *batch/expiry*, barcode Code128, kiosk *self-service* RFID, dan *Lab Assistant AI* baca-saja (*fallback* mesin aturan *offline*).

Matriks keterlacakan (**26 butir kebutuhan**) mencatat **53,8% (14 butir)** berstatus *Tercover*, **23,1% (6 butir)** *Parsial*, dan **23,1% (6 butir)** *Belum*. Sebanyak **7 studi kasus** terverifikasi—mencakup GC multi-injeksi, persetujuan lintas departemen pasca-pencabutan HR, inventori FEFO/RFID, audit ISO 17025, migrasi dari `PODS`, hambatan biaya lab CV/kecil, dan celah kustomisasi/*EOL* di lab PT menengah—menguatkan kelayakan solusi lintas segmen.

---

## 4. Segmentasi Pasar, Evaluasi, dan Peta Jalan

Menjawab peluang pasar global (proyeksi 2030: **USD 5,19 miliar**, CAGR 12,5% *MarketsandMarkets*; Asia-Pasifik **13,7% CAGR**) serta **1.500 lab penguji dan 342 lab kalibrasi terakreditasi KAN**, produk dikemas menjadi tiga tingkat (`[Asumsi]` harga indikatif):

| Paket | Sasaran | Cakupan Inti & Basis Data | Indikasi Harga `[Asumsi]` |
|---|---|---|---|
| **LIMS Lite** | CV / Lab Kecil ($\le 10$ staf) | Sampel Inti + Impor Generik + Inventori FEFO; **H2 / PostgreSQL** | Rp 15–30 juta/tahun *flat* |
| **LIMS Pro** | PT Jasa Uji / KAN (11–50 staf) | **Lite** + **GC Multi-Injeksi** + **QMS ISO 17025** + Kalibrasi + *Manpower*; **PostgreSQL / Oracle XE** | Rp 45–95 juta/tahun |
| **LIMS Enterprise** | Migas/Proses/BUMN (> 50 staf) | **Pro** + **RFID Kiosk** + *Bomb Cylinder* + **AI Assistant** + LDAP; **Oracle / PostgreSQL HA** | Rp 180–450 juta/proyek thn-1 |

**Evaluasi & *Roadmap***: Pengembangan memakai metode ***Prototyping*** dengan rencana evaluasi jujur pasca-uji menggunakan ***Black-box testing***, ***System Usability Scale*** (target $\text{SUS} \ge 68$), serta perbandingan **TAT dan kesalahan transkripsi sebelum *vs* sesudah** (tanpa angka fiktif). Peta jalan lanjutan terbagi menjadi **Now** (evaluasi empiris, *bulk report* gas rutin, QuaggaJS luring, tautan kompetensi alokasi, aktivasi `env`/`library`), **Next** (`hasAction`/CSRF, delegasi peran berbatas waktu, master atasan non-HR, TTE BSrE/PSrE, adaptor PostgreSQL), dan **Later** (Spring Boot 3/Java 17+, SaaS *multi-tenant*, konektor non-GC & REST API/ELN, *mobile*, serta analitik prediktif *LIMS 4.0*).
