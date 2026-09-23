# Revisi QMS September 2026 — Quality Assurance, Method & Standard, dan Hasil Uji

Sumber: spreadsheet **REVISI B-LIMS** (kolom Rekomendasi Revisi + gambar referensi), dibaca 24 Sep 2026.

Folder ini berisi **satu file planning per pekerjaan**. Setiap file berdiri sendiri: permintaan asli,
kondisi kode sekarang (file:baris), langkah, keputusan terbuka, kriteria selesai, dan cara uji.
Setiap planning punya **prompt eksekusi sendiri** di folder [`prompts/`](prompts/) — buka sesi Claude Code
baru, tempel satu prompt, kerjakan satu planning sampai selesai, baru lanjut ke berikutnya.

## Daftar pekerjaan

| Kode | Baris sheet | Judul | Bergantung pada | Prompt |
|---|---|---|---|---|
| [QA-01](QA-01-internal-audit-metadata.md) | NO 21, 22 | Internal Audit — Auditor jadi isian panjang & header bisa diedit | – | [prompt](prompts/QA-01.md) |
| [QA-02](QA-02-internal-audit-checklist-agenda.md) | NO 23, 24, 26 (ke-2) | Internal Audit — 6 dokumen checklist, hapus Agenda & Riwayat Berkas | – | [prompt](prompts/QA-02.md) |
| [QA-03](QA-03-internal-audit-tabel-temuan.md) | NO 25, 26 (ke-1) | Internal Audit — tabel Temuan persis GAMBAR 2 | – | [prompt](prompts/QA-03.md) |
| [QA-04](QA-04-external-audit-samakan.md) | NO 27, 28 | External Audit — samakan dengan Internal Audit terbaru | QA-01, QA-02, QA-03 | [prompt](prompts/QA-04.md) |
| [QA-05](QA-05-customer-related-per-tahun.md) | NO 29 (1–2) | Customer Related — halaman awal kartu per tahun | – | [prompt](prompts/QA-05.md) |
| [QA-06](QA-06-customer-related-analisa-1-page.md) | NO 29 (3–5) | Customer Related — 1 halaman: unggah + 3 grafik + Total Nilai | QA-05 disarankan dulu | [prompt](prompts/QA-06.md) |
| [MS-01](MS-01-metode-uji-filter-status.md) | NO 30 | Metode Uji — filter kolom, No. Terbit, Status, input admin saja | – | [prompt](prompts/MS-01.md) |
| [MS-02](MS-02-standar-acuan-folder.md) | NO 31 | Standar Acuan — 5 folder (SNI/ASTM/GPA/SM/ISO) bergaya tabel TKI | MS-01 disarankan dulu (pola tabel) | [prompt](prompts/MS-02.md) |
| [MS-03](MS-03-validasi-verifikasi-tabel.md) | NO 32 | Verifikasi & Validasi Metode — tabel isian admin + unggah report | – | [prompt](prompts/MS-03.md) |
| [MS-04](MS-04-ketidakpastian-tabel.md) | NO 33 | Estimasi Ketidakpastian — tabel isian admin + unggah report | MS-03 (register parameter bersama) | [prompt](prompts/MS-04.md) |
| [MS-05](MS-05-hapus-standar-eksternal.md) | NO 34 | Hapus menu Daftar Standar Eksternal | MS-02 | [prompt](prompts/MS-05.md) |
| [FX-01](FX-01-subkontrak-kolom-gambar-a.md) | NO 38 | Perbaikan hasil uji: kolom tabel Subkontrak sesuai GAMBAR A | – | [prompt](prompts/FX-01.md) |
| [FX-02](FX-02-vendor-tracking-tarik-subkontrak.md) | NO 40 | Perbaikan hasil uji: Vendor Document Tracking menarik dokumen Subkontrak | FX-01 disarankan dulu | [prompt](prompts/FX-02.md) |
| [FX-03](FX-03-teks-terpotong.md) | NO 41 | Perbaikan hasil uji: nama/teks terpotong (elipsis) | – | [prompt](prompts/FX-03.md) |

## Keputusan (24 Sep 2026)
| Planning | Keputusan |
|---|---|
| QA-03 / QA-04 | Status temuan seragam: Open · Dalam Tindakan · Memenuhi · Tidak Memenuhi · Closed. "Asesmen Ulang" bukan status temuan; jadi pilihan **Jenis Asesmen** (Asesmen Awal / Surveillance / Asesmen Ulang / Reakreditasi) di header External Audit. Kartu Status Asesmen Ulang dihapus (*tafsiran* dari "SAMA PERSIS"). |
| QA-05 | Register umpan balik lama bukan menu utama lagi; keluhan insidental masuk seksi **Catatan Keluhan Khusus** di halaman tahun. |
| QA-06 | Klasifikasi Positif/Korektif **otomatis** dari skor (≥3.0 & tanpa butir ≤2 = Positif) + **override admin**; tindak lanjut lewat RTL (modul CAPA sudah dihapus, tidak dibangun ulang). Catatan Keluhan Khusus berupa seksi, bukan tab. |
| MS-05 | Data `QMS_EXTSTD` **dimigrasi otomatis** ke 5 folder Standar Acuan (status Active/Withdrawn) sebelum menu dihapus. |
| MS-03 / MS-04 | **Opsi A**: satu register parameter bersama (`QMS_PARAMREG`) dengan dua slot berkas (`vv`, `kp`) dan dua tampilan/KPI terpisah. Parameter diinput sekali. |
| FX-02 | Vendor Evaluation = **halaman cetak** + **slot unggah berkas bertanda tangan**, otomatis tampil di Vendor Document Tracking. |

## Urutan eksekusi yang disarankan
1. **FX-03 → FX-01 → FX-02** (perbaikan hasil uji, kecil, cepat terlihat)
2. **QA-01 → QA-02 → QA-03 → QA-04** (audit; QA-04 menyalin hasil tiga sebelumnya)
3. **QA-05 → QA-06** (Customer Related)
4. **MS-01 → MS-02 → MS-05**, lalu **MS-03 → MS-04**

Pekerjaan tanpa ketergantungan (kolom "Bergantung pada" = –) boleh dikerjakan dalam urutan apa pun.

Hasil pengujian Form & Record dan External Laboratory & Vendor ada di
[TESTING-FORM-RECORD-EXTLAB.md](TESTING-FORM-RECORD-EXTLAB.md).

## Aturan bersama (berlaku untuk semua file)

1. **Tanpa tabel baru.** Semua data QMS memakai `blims_master_item` (`BlimsService.masters()/children()/save()`),
   ikuti pola modul yang sudah ada. Tulis pemetaan field di javadoc controller.
2. **Java 8.** `pom.xml` memakai `-source 8`: tidak ada `var`, `List.of`, switch expression, text block.
3. **Folder unggahan:** `System.getProperty("user.home") + "/labcore/uploads/blims/qms/"`. Setiap modul file
   baru **wajib** ditambahkan ke whitelist `GET /qms/docs/file/{verId}` di
   `BlimsQmsDocController.java` (±baris 254–291), kalau tidak Preview/Download membalas 404.
4. **Hak akses.** `canWrite()` yang ada = ADMIN/MANAGER/REVIEWER. Bila sheet menyebut "hanya admin",
   pakai cek `ROLE_ADMIN` (pola `BlimsQmsKumController.isAdmin`) di controller **dan** sembunyikan form di template.
5. **NO 41 — tidak ada nama dokumen yang terpotong.** Jangan pakai `white-space:nowrap` + `text-overflow:ellipsis`
   untuk judul/nama. Pola aman: `.mu-table` di `qms-forms.html:25-26` (`table-layout:fixed; white-space:normal;
   overflow-wrap:break-word`).
6. **Data dummy** (bila perlu) lewat seeder masif: `BlimsQmsMasifKit.b(module)` memberi penanda `c9='UJI-MASIF'`,
   hanya jalan di H2 (`kit.bolehJalan`). PDF contoh diambil dari folder `dummy file/` lewat `kit.berkasBerikut()`.
7. **Satu cek otomatis per pekerjaan.** Contoh pola: `src/test/java/com/badak/laboratory/blims/BlimsQmsSubkControllerTest.java`
   (controller + `BlimsService` di-mock, template dirender dengan `SpringTemplateEngine` + `WebContext`).
   Jalankan: `mvn -o -q test -Dtest=<NamaTest>`.
8. **Verifikasi di browser** memakai profil H2 (`.claude/launch.json` → `blims-h2`, port 8099, context `/blims`).
   File H2 `data-lokal/blims_lokal` hanya bisa dipakai satu server; hentikan server lain dulu.
9. Abaikan folder `backup/` dan `target/` — salinan lama.
