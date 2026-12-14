
## 5. Lokasi Penelitian

**Laboratorium sebuah perusahaan pengolahan gas alam cair (LNG) di Bontang, Kalimantan Timur**.

### Profil Laboratorium

- **Jenis uji**: Analisis gas komposit (GAS-COMP) dengan 7 titik stream gas (metana, etana, propana, butana, pentana, hexana, heptana).
- **Unit kerja**: 1 unit Gas Chromatograph (GC) model Shimadzu GC-2014.
- **Skala**: Menengah (20–50 sampel/hari, 150–300 sampel/bulan).
- **Unit kerja**: 3 analis shift, 1 supervisor.

### Alasan Pemilihan Lokasi

1. **Akses langsung untuk observasi**: Laboratorium masih menggunakan sistem lama PODS + Excel yang menderita masalah hipoteses inti (data manual berpindah tangan, TAT lama, status sampel tidak terlihat, jejak audit lemah). Observasi langsung akan memvalidasi apakah prototipe LIMS modular dapat memecahkan masalah ini di lapangan.

2. **Kondisi nyata masih menggunakan sistem lama**: Sejak migrasi basis data ke Oracle XE (`ddl-auto=validate`, akhir Agustus 2026), profil `h2` tetap tersedia untuk pengembangan lokal, namun data uji GC masih diinput manual ke luar sistem sebelum dimasukkan ke LIMS. Ini adalah konteks ideali untuk menguji apakah prototipe integrasi GC otomatis dapat meredakan masalah ini.

3. **Lokasi strategis untuk kasus studi kasus**: Laboratorium menengah (20–50 sampel/hari), yang merupakan jembatan antara laboratorium skala kecil (CV) dan enterprise. Hasil dari evaluasi di sini dapat di-generalisasi ke kedua ekstrem skala.

4. **Konektivitas dengan pembimbing**: Lokasi ini memungkinkan pembimbing Rianindya Chandra Hardika, S.T., M.Eng. (NUPTK 6861772673130322) melakukan kunjungan berkala untuk pemantauan progres dan validasi hasil evaluasi SUS & black-box testing.

### Pelaksanaan Penelitian di Lokasi

Semua aktivitas pengumpulan data, observasi, wawancara pengguna, dan uji coba prototipe akan dilakukan di laboratorium ini. Setiap hasil uji GC akan diimpor ke LIMS melalui fitur import CSV otomatis yang dikembangkan, dan data akan digunakan untuk mengukur penurunan TAT dan kesalahan transkripsi. Semua data penelitian akan dianonimkan identitas perusahaan dan nama orang sesuai aturan anonimisasi (lihat `03-keluhan-pengguna-rekap.md` dan penjelasan di `01-latar-belakang.md`). Lokasi tidak akan disebutkan sebagai "PT Badak NGL" atau menggunakan kode "8103" dalam apa pun keluaran akademik ini. Identitas perusahaan diganti dengan teks umum "sebuah perusahaan pengolahan gas alam cair (LNG)" dan nama pegawai/kontributor diganti menjadi "Analis A", "Supervisor B", atau sejenisnya sesuai aturan no halusinasi.
