# Hasil Pengerjaan: QA-05 — Customer Related (Halaman Awal Kartu per Tahun)

## Ringkasan
Mengubah halaman utama Customer Related (`/qms/p/customer-feedback`) menjadi halaman kartu per tahun sesuai gaya Kaji Ulang Manajemen dan Laboratorium Subkontrak:
1. **Daftar Kartu per Tahun**: Menampilkan kartu untuk setiap tahun yang memiliki survei/data (`QMS_SURVEY`) ditambah tahun berjalan (`LocalDate.now().getYear()`), diurutkan menurun.
2. **Informasi Kartu**: Setiap kartu menampilkan tahun, judul survei, status (`Draft`/`Published`/`Selesai`), jumlah responden, skor rata-rata & kategori mutu (`Excellent`/`Good`/`Moderate`/`Poor`), serta jumlah keluhan khusus tahun tersebut.
3. **Navigasi & Pembuatan**:
   - Kartu dengan survei memiliki tombol **Buka** yang mengarah ke halaman tahun `/qms/p/customer-feedback/year/{year}`.
   - Kartu tanpa survei memiliki tombol **Buat & Isi** (`POST /qms/p/customer-feedback/add-year`) yang otomatis membuat entri survei tahun tersebut dan mengarahkan ke halaman tahunnya.
4. **Backward Compatibility**: Handler lama untuk keluhan (`QMS_FEEDBACK`) tetap dipertahankan dan diintegrasikan ke halaman tahun.

## Daftar File yang Diubah / Dibuat
- `src/main/resources/templates/blims/qms-cr-years.html` (BARU):
  - Template halaman kartu tahun Customer Related (`.ky-grid`, `.ky-cell`, `.ky-year`, dsb.).
- `src/main/java/com/badak/laboratory/blims/BlimsQmsFeedbackController.java`:
  - `GET /qms/p/customer-feedback`: menghasilkan daftar kartu tahunan (`cards`) dan me-render `qms-cr-years`.
  - `POST /qms/p/customer-feedback/add-year`: menambahkan paket survei tahunan baru.
  - `GET /qms/p/customer-feedback/year/{year}`: handler detail tahunan.
- `src/test/java/com/badak/laboratory/blims/BlimsQmsFeedbackControllerTest.java` (BARU):
  - Unit test pengujian list tahunan, pengurutan kartu menurun, rendering template Thymeleaf, dan endpoint `addYear`.

## Checklist Kriteria Selesai
- [x] Klik menu Customer Related langsung menampilkan kartu per tahun, persis gaya Kaji Ulang Manajemen ✅
- [x] Klik tahun / tombol Buka masuk ke halaman analisa tahun tersebut ✅
- [x] Tombol Buat & Isi pada tahun kosong membuat survei baru dan redirect ke halaman tahun ✅
- [ ] Pengujian tampilan kartu tahun dan tombol aksi di browser ⏳ *(menunggu uji browser)*

## Hasil Test Otomatis
- `mvn -o test "-Dtest=BlimsQmsFeedbackControllerTest,BlimsQmsAuditControllerTest"`:
  `Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, BUILD SUCCESS`

## Keputusan / Penyimpangan dari Planning
- Sesuai keputusan 24 Sep 2026, Register Customer Feedback lama tidak lagi menjadi menu utama melainkan kartu tahun menjadi landing page utama, dan catatan keluhan insidental terhubung berdasarkan tahun pada metadata `c1`.

## Sisa Pekerjaan / Catatan untuk Kode Berikutnya
- QA-06 akan mengubah halaman detail per tahun (`/qms/p/customer-feedback/year/{year}`) menjadi 1 halaman tanpa tab dengan 3 grafik langsung di bawah area unggah, Total Nilai (skala GAMBAR 7), klasifikasi otomatis positif/korektif + override admin, dan seksi Catatan Keluhan Khusus di bagian bawah.
