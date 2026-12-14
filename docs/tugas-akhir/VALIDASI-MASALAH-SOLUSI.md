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
7. Kata pengantar dan jadwal disalin dari laporan KP (3 Agu–30 Nov 2026), yang kini sudah lewat.
8. Halaman persetujuan, pengesahan, dan daftar isi tidak diminta format usulan judul.

## 4. Yang perlu dikonfirmasi penulis

- Jadwal diasumsikan Bulan I = Januari 2027 (enam bulan).
- Lambang STITEK belum tersedia di repo; tempel manual pada kotak di halaman judul.
- Target SUS ≥ 68 dan uji ketepatan 100% masih perlu disetujui pembimbing.
