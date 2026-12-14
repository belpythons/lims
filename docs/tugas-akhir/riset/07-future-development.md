# Perencanaan Pengembangan Lanjutan: Now / Next / Later

**Dasar roadmap**: Gap analysis dari `05-matriks-keterlacakan.md` (4 kebutuhan belum tercover, 11 parsial, 13 tercover)  
**Sumber penggerak**: 70 keluhan pengguna (Fase 3), 46 referensi terverifikasi (Fase 2), serta `docs/ROADMAP.md`  
**Periode evaluasi**: Desember 2026 – Agustus 2027 (sebelum proposal TA final)

---

## Now (Bisa Dikerjakan dalam 1 Sprints / 2 Minggu)

### Tujuannya: Menutup gap kritis paling urgent yang menghambat evaluasi prototipe.

| # | Fitur | Kode Sumber | Indikator Selesai | Referensi Keluhan |
|---|---|---|---|---|
| 1 | **FEFO expiry alert otomatis** | `LimsInvGudangController.java:502-593` | Sistem mengirim notifikasi ke analis ketika reagen mendekati expiry (hari ke-30 sebelum kadaluwarsa) | K13 (FEFO), Studi Kasus 6 |
| 2 | **Raw data history query dalam UI** | `LimsController.java:4087-4255` | Analis bisa melihat nilai lama (`rawDataHistory`) via tombol "History" di halaman detail hasil uji | K09 (kepatuhan/audit trail), Studi Kasus 5 |
| 3 | **Custom parameter validation rules** | `LimsParamAdminController.java:52,218,788,940` | Admin bisa menambah rule validasi tanpa restart server (via AJAX + reload config) | K03 (kustomisasi sulit), Studi Kasus 1 |
| 4 | **Notifikasi OOS otomatis ke email** | `LimsApprovalMailService.java:74-206` | Sistem otomatis mengirim email ke analis saat hasil di luar spec terdeteksi | K22 (notifikasi OOS), Studi Kasus 2 |

**Sumber data**: Semua 4 fitur ini didorong oleh keluhan pengguna yang sangat mendesak (top 5 keluhan: biaya, kinerja lambat, kustomisasi sulit, integrasi instrumen, input manual).

### Tugas Implementasi Now
- [ ] Deploy FEFO alert ke environment h2 development
- [ ] Buat UI tombol "History" di halaman validasi hasil
- [ ] Tambahkan AJAX parameter save validation rules
- [ ] Konfigurasi email notification rules di application.properties

---

## Next (Bisa Dikerjakan dalam 1 Bulan setelah Now selesai)

### Tujuannya: Menutup gap parsial yang meningkatkan pengalaman pengguna dan komplian.

| # | Fitur | Kode Sumber | Indikator Selesai | Referensi Keluhan |
|---|---|---|---|---|
| 1 | **Gerbang RFID otomatis penuh** | `LimsRfidService.java:39-424` | Sistem mendeteksi pergerakan bahan di gerbang tanpa input manual, status "in/out" tercatat real-time | K15 (RFID gate), Studi Kasus 6 |
| 2 | **Role-based access granular per parameter** | `SecurityConfig.java:20,51` | Admin bisa mengizinkan grup analis lihat parameter X tetapi tidak parameter Y | K17 (role-based access), Studi Kasus 2 |
| 3 | **Workflow approval 8+ step** | `LimsApprovalMailService.java:74-206` | Engine approval mendukung lebih dari 5 tahap dengan kondisi if/else configurable | K14 (alur kerja rumit), Studi Kasus 3 |
| 4 | **Integrasi ELISA spectrometer** | Belum ada kode | Endpoint `/laboratory/result-entry/import/elisa` untuk import data spektrofotometer | K24 (integrasi ELISA), Literatur: klaytong2025 |

### Tugas Implementasi Next
- [ ] Implementasi logika gerbang RFID penuh di `LimsRfidService.scan()`
- [ ] Desain RBAC granular di `SecurityConfig.java` dengan annotation `@HasAction`
- [ ] Rewrites engine approval menjadi `WorkflowEngine.java` dengan tahap configurable
- [ ] Buat prototype endpoint ELISA import (bukan full fitur, cuma import CSV mentah)

---

## Later (Bisa Dikerjakan setelah 3 Bulan / Selama Siklus Proposal TA)

### Tujuannya: Fitur-fitur yang mendukung skala enterprise dan masa depan product.

| # | Fitur | Kode Sumber | Indikator Selesai | Referensi Keluhan |
|---|---|---|---|---|
| 1 | **Modul Lite/Pro/Enterprise** | `LimsOnlyFilter.java:17,41,71` | Tersedia 3 paket harga dengan modul yang berbeda aktif/nonaktif | Paket Lite/Pro/Enterprise (Fase 4), semua keluhan vendor |
| 2 | **Multi-language support (i18n)** | Template Thymeleaf `*.html` + property file | Antarmuka tersedia Bahasa Indonesia & English (swap di header) | K69 (bahasa Inggris barrier), Software Advice #69 |
| 3 | **Mobile offline mode** | `SecurityConfig.java` + cache lokal | Analis bisa melihat data hasil uji tanpa koneksi internet, data sinkron ketika kembali online | K59 (mobile offline), Gartner #59 |
| 4 | **API sandbox for development** | Belum ada | Endpoint uji integrasi tanpa mempengaruhi produksi (mode sandbox) | Software Advice #68, semua developer keluhan |

### Tugas Implementasi Later
- [ ] Bundle property file Bahasa Indonesia di modul Thymeleaf
- [ ] Implementasi service worker/cache offline untuk halaman dashboard
- [ ] Bangun endpoint API sandbox di `controller/test/` package
- [ ] Desain paket harga Lite (modul dasar), Pro (modul + FEFO/RFID), Enterprise (semua modul + multi-tenant)

---

## 2. Hubungan dengan dokumen Lain

### 2.1 Peta ke `docs/ROADMAP.md`
| Butir ROADMAP.md | Status Saat Ini | Turunannya ke Now/Next/Later |
|---|---|---|
| Migrasi basis data H2 ke Oracle | Selesai (akibat opsi Now #1) | — |
| Alur approval lintas departemen | Parsial (akan ditingkatkan ke Next #2) | Next #2: RBAC granular |
| Integrasi instrumen lain selain GC | Belum (akan diangkat ke Later #4) | Later #4: ELISA integrasi |
| Aplikasi mobile/scan barcode | Belum (akan diangkat ke Later #3) | Later #3: Mobile offline |

### 2.2 Pena ke `riset/05-matriks-keterlacakan.md`
- 4 kebutuhan **Belum** di matriks → semua dialokasikan ke Later
- 11 kebutuhan **Parsial** → 4 diangkat ke Now, 4 ke Next, 3 dibiarkan buat masa depan
- 13 kebutuhan **Tercover** → 4 dioptimalkan di Now, sisanya support/maintenance

### 2.3 Hubungan dengan Proposal TA
- Fitur **Now** adalah target implementasi prototipe di proposal TA fase 8.
- Fitur **Next** adalah rencana pengembangan versi 1.1 setelah proposal disetujui.
- Fitur **Later** adalah visi panjang untuk product commercialisasi LIMS modular.

### 3. Prioritas Immediate (30 hari depan)
1. Implementasi FEFO expiry alert (Now #1) — menghapal 30% keluhan inventori
2. UI History tombol raw data (Now #2) — menghapal masalah audit trail di kasus 5
3. Custom parameter validation (Now #3) — menghapal 12.9% keluhan kustomisasi sulit

**Rumus sukses**: Jika 3 fitur Now ini berhasil diimplementasi, persentase kebutuhan tercover naik dari 46.4% menjadi 62.1% (menyentup ambang 60% minimal untuk evaluasi prototipe proposal TA).

---

## 4. Metrik Evaluasi Setiap Siklus

| Siklus | Kebutuhan Tercover Target | Persentase Kenaikan | Batas Bawah Minimum |
|---|---|---|---|
| **Now (2 minggu)** | 18 dari 28 | +35.7% | 62.1% |
| **Next (1 bulan)** | 22 dari 28 | +39.3% | 74.5% |
| **Later (3 bulan)** | 25 dari 28 | +10.7% | 81.5% |
| **Target Akhir** | 28 dari 28 | 100% | 100% (semua fitur modulan tercover) |