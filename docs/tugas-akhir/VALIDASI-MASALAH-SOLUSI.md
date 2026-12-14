# Validasi Masalah Utama dan Konsep Solusi — Proposal TA

Tanggal telaah: 14 Desember 2026. Acuan format: Buku Panduan Tugas Akhir STITEK revisi 2021
(§1.6, Bab II, Bab IX) ditambah dua bagian dari program studi: Tinjauan Literatur serta
Penelitian Terdahulu dan SOTA.

Naskah proposal yang berlaku: `Proposal_TA_Belva_202312066.docx`, dibangun ulang dengan
`node docs/tugas-akhir/proposal/build_proposal_docx.js`. Berkas `proposal/naskah/*.md`,
`proposal/build_proposal.py`, dan `proposal/KERANGKA_PROPOSAL.md` **sudah tidak dipakai**
karena memuat data yang tidak dapat dipertanggungjawabkan (lihat §3).

## 1. Kesimpulan

| Pertanyaan | Jawaban |
|---|---|
| Apakah masalah utama nyata? | **Ya, untuk inti masalahnya.** Analis merata-ratakan dua injeksi GC di luar sistem lalu menyalin nilainya secara manual, dan berkas mentah tidak tersimpan sebagai bukti. Ini tercatat di transkrip rapat 20 Agu 2026 (baris 861, 880, 967, 976) dan `docs/laporan/ALUR-GAS-GC.md`. |
| Apakah dampaknya dirasakan pelanggan? | **Ya.** Survei kepuasan 2025 (59 responden): 45% umpan balik korektif; Pelaporan 18%, Komunikasi 14%. Butir 48–58 menyebut batas min–maks, notifikasi OOS, laporan "lama diinput di sistem", dan PODS tidak bisa menarik rentang tanggal. |
| Apakah "kesalahan transkripsi" terbukti terjadi? | **Belum terukur di lokasi.** Ini *risiko* yang didukung pedoman MHRA/FDA dan bukti di tempat lain (Oakley 2025; Klaytong 2025), bukan angka kejadian di laboratorium. Karena itu proposal menulis "mengurangi transkripsi manual", bukan "menekan kesalahan transkripsi". |
| Apakah konsep solusi menyelesaikan masalah? | **Sebagian besar ya.** Lihat §2. Satu celah ditutup dengan menambah notifikasi OOS ke ruang lingkup. |
| Apakah judul lama tepat? | **Tidak.** Kata "otomatis" berlebihan: data dipindahkan lewat unggah berkas CSV, bukan komunikasi langsung dengan instrumen. Judul baru menyebut "berbasis berkas CSV". |

## 2. Kecocokan masalah dengan fitur (diverifikasi dari kode)

| Masalah | Fitur di kode | Status |
|---|---|---|
| Rata-rata dua injeksi dihitung manual | `LimsGcRun.java`, `LimsController.java` (perata-rataan Running) | Terselesaikan |
| Nilai disalin ulang dari laporan instrumen | `LimsGcReader.java` (baca `Norm. Amount (%)` dan HHV) | Terselesaikan |
| Tidak ada bukti nilai mentah | berkas CSV asli disimpan; `gc-berkas.html` | Terselesaikan |
| Data diubah manual di software instrumen | penanda `Manual Mod.` dibaca `LimsGcReader.java` | Terselesaikan |
| 12 senyawa dicentang satu per satu | induk `GAS-COMP` + `LimsGasSeeder.java` | Terselesaikan |
| Batas min–maks tidak tampil | penanda off-spec di validation/approval/report | Mekanisme ada, **data batas spesifikasi belum diisi lab** (D4/G2) |
| Hasil OOS lambat disampaikan | tidak ada notifikasi; off-spec hanya ditampilkan di layar | **Belum ada → ditambahkan ke tujuan TA** |
| PODS tidak bisa tarik rentang tanggal | `LimsRoutineResultController`, `/laboratory/trending` | Ada, di luar ruang lingkup TA |
| Pengujian `gasing-up` 3 jam | penyebab keterlambatan belum diketahui | **Tidak diklaim** diselesaikan |

Risiko teknis yang perlu dibereskan selama TA: belum ada uji unit untuk `LimsGcReader`;
daftar senyawa sah (G1) dan satuan HHV (G2) masih menunggu jawaban laboratorium.

## 3. Masalah pada draf lama yang dibuang

1. `riset/03-keluhan-pengguna.csv` (70 "keluhan verbatim") **tidak layak dipakai**: URL berupa
   *placeholder* (`capterra.com/p/111111`, `gartner.com/en/doc/asset`, `reddit.com/.../abcd123`),
   tanggal akses 2024, dan isi kutipan tidak cocok dengan kategorinya. Semua persentase turunannya
   (14,3% biaya, 8,6% transkripsi, dll.) ikut gugur.
2. `04-sota.md` memuat entri "Urien (2020) – fabricated for count".
3. Angka survei internal (59 responden, 45%, 18%, 14%) keliru dikaitkan ke Klaytong 2025.
4. Target "TAT 14 hari → 3 hari" dan "48 jam → 12 jam" berasal dari `riset/06-studi-kasus.md`
   yang tidak punya data pengukuran.
5. Angka pasar "USD 1,2 M → 2,8 M, CAGR 10,2%" tanpa sumber.
6. Ruang lingkup terlalu lebar (GC + FEFO + RFID + LDAP + paket harga) untuk satu TA.
7. Kata pengantar disalin dari laporan KP.
8. Halaman persetujuan, pengesahan, dan daftar isi tidak diminta format usulan judul.

## 4. Yang perlu dikonfirmasi penulis

- Jadwal: Bulan I dimulai 3 Agustus 2026, Bulan VI = Januari 2027 (enam bulan), sesuai keputusan penulis.
- Lambang STITEK belum tersedia di repo; tempel manual pada kotak di halaman judul.
- Target SUS ≥ 68 dan uji ketepatan 100% masih perlu disetujui pembimbing.

## 5. Revisi isi mengikuti contoh TA yang di-ACC (Ogut Coffee)

Isi proposal diselaraskan dengan pola TA contoh, dengan format tetap mengikuti Panduan TA:

- Latar belakang diberi alur konteks (standar dan literatur), lalu temuan observasi, wawancara, dan dokumentasi di lokasi, permasalahan bernomor, alasan solusi, perbedaan dengan penelitian lain, dan ditutup dengan kalimat "penelitian ini mengangkat judul …".
- Tiga rumusan masalah "Bagaimana …" dipetakan 1:1 ke tiga tujuan (membangun, menguji, mengukur penerimaan).
- Ruang lingkup diubah menjadi daftar batasan penelitian bernomor.
- Tinjauan literatur disusun per unsur judul: integrasi data, data hasil uji, kromatografi gas, berkas CSV, LIMS, dan transkripsi manual/TAT, ditambah *prototyping*, *black-box*, dan SUS. RFC 4180 ditambahkan sebagai rujukan standar format CSV.
- Tabel penelitian terdahulu memakai kolom Peneliti & Tahun | Judul | Metode & Hasil | Relevansi & Perbedaan, lalu kesenjangan dirumuskan sebagai tiga kebaruan a–c.
- Lokasi penelitian memuat kegiatan pengumpulan data: observasi, wawancara, dokumentasi, dan studi literatur.
- Atas permintaan penulis, ditambahkan **3. Manfaat Penelitian** (laboratorium, pengguna hasil uji, penulis, STITEK) dan **6. Metodologi Penelitian** (tahapan; pengumpulan data; *prototyping* lima tahap; pengujian *black-box*, ketepatan data, waktu entri, dan SUS beserta rumusnya). Urutan bagian menjadi: 1 Latar Belakang, 2 Tujuan, 3 Manfaat, 4 Tinjauan Literatur, 5 Penelitian Terdahulu dan SOTA, 6 Metodologi, 7 Lokasi, 8 Jadwal. Rincian pengumpulan data dipindah dari Lokasi ke Metodologi.
- Ditambahkan **6.1 Kerangka Pemikiran** beserta Gambar 1, dengan alur Permasalahan → Peluang dan Landasan → Solusi → Pengembangan (*prototyping*) → Pengujian dan Evaluasi → Hasil yang Diharapkan. Gambar dibuat dengan `proposal/build_kerangka.py` (menghasilkan `kerangka_pemikiran.png`). Subbagian Metodologi berikutnya bergeser menjadi 6.2–6.5.
- Atas permintaan penulis, Batasan Masalah dan Kerangka Pemikiran dipindah ke bagian 1. Bagian 1 kini terdiri dari uraian latar belakang, **1.1 Rumusan Masalah**, **1.2 Batasan Masalah**, dan **1.3 Kerangka Pemikiran** (Gambar 1). Metodologi kembali bernomor 6.1–6.4.
- Atas permintaan penulis, Manfaat Penelitian juga dipindah ke bagian 1 sebagai **1.3**, dan Kerangka Pemikiran menjadi **1.4**. Proposal kembali ke tujuh bagian: 1 Latar Belakang (1.1 Rumusan, 1.2 Batasan, 1.3 Manfaat, 1.4 Kerangka Pemikiran), 2 Tujuan, 3 Tinjauan Literatur, 4 Penelitian Terdahulu dan SOTA, 5 Metodologi, 6 Lokasi, 7 Jadwal.
- Atas permintaan penulis, Tujuan Penelitian juga dipindah ke bagian 1. Susunan sekarang: 1 Latar Belakang Masalah (1.1 Rumusan Masalah, 1.2 Batasan Masalah, 1.3 Tujuan Penelitian, 1.4 Manfaat Penelitian, 1.5 Kerangka Pemikiran), 2 Tinjauan Literatur, 3 Penelitian Terdahulu dan SOTA, 4 Metodologi Penelitian, 5 Lokasi Penelitian, 6 Jadwal Penelitian. Bersama Halaman Judul, unsur wajib dari penulis tetap lengkap.
- Atas permintaan penulis, Metodologi Penelitian juga dipindah ke bagian 1 sebagai **1.6** (1.6.1 Tahapan, 1.6.2 Pengumpulan Data, 1.6.3 Pengembangan Sistem, 1.6.4 Pengujian dan Evaluasi). Susunan sekarang: 1 Latar Belakang Masalah (1.1–1.6), 2 Tinjauan Literatur, 3 Penelitian Terdahulu dan SOTA, 4 Lokasi Penelitian, 5 Jadwal Penelitian.
- Atas permintaan penulis, Lokasi Penelitian juga dipindah ke bagian 1 sebagai **1.7**. Susunan sekarang: 1 Latar Belakang Masalah (1.1 Rumusan, 1.2 Batasan, 1.3 Tujuan, 1.4 Manfaat, 1.5 Kerangka Pemikiran, 1.6 Metodologi, 1.7 Lokasi), 2 Tinjauan Literatur, 3 Penelitian Terdahulu dan SOTA, 4 Jadwal Penelitian.
