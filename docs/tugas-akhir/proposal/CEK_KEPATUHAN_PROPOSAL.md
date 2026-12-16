# Cek Kepatuhan Proposal Tugas Akhir terhadap Panduan STITEK Bontang

Dihasilkan otomatis oleh `cek_kepatuhan_proposal.py` terhadap `Proposal_TA_Belva_202312066.docx`.

**20 dari 20 pemeriksaan otomatis lulus.**

| Status | Pemeriksaan | Keterangan |
|---|---|---|
| PASS | Ukuran kertas A4 (21,0 x 29,7 cm) pada seluruh section | 21.00 x 29.70 cm (9 section) |
| PASS | Margin atas 4 cm, kiri 4 cm, bawah 3 cm, kanan 3 cm | atas=4.00, kiri=4.00, bawah=3.00, kanan=3.00 cm |
| PASS | Jarak nomor halaman header/footer 1,5 cm dari tepi | 9 section |
| PASS | Halaman sampul berbingkai (Lampiran-1) dan tanpa nomor halaman | bingkai=True, tanpa_nomor=True |
| PASS | Penomoran bagian isi: halaman pertama bawah-tengah, halaman lanjut kanan-atas | 7 section bagian isi |
| PASS | Daftar Pustaka bernomor bawah-tengah pada seluruh halaman |  |
| PASS | Gaya dasar Normal: Times New Roman 12 pt, Justify, spasi 2,0, indent 1,0 cm |  |
| PASS | Paragraf isi (36 paragraf): Times New Roman 12 pt, Justify, spasi 2,0, indent 1,0 cm | font=0, spasi=0, indent=0, align=0 |
| PASS | Spasi 1,0 pada tabel, caption tabel/gambar, dan Daftar Pustaka | tbl_err=0, cap_err=0, pus_err=0 |
| PASS | Keberadaan dan urutan 7 bagian proposal + DAFTAR PUSTAKA (KAPITAL-TEBAL-TENGAH tanpa titik) | ditemukan=['USULAN JUDUL', 'LATAR BELAKANG MASALAH', 'TUJUAN PENELITIAN', 'TINJAUAN LITERATUR', 'PENELITIAN TERDAHULU DAN STATE OF THE ART', 'LOKASI PENELITIAN', 'JADWAL PENELITIAN', 'DAFTAR PUSTAKA'] |
| PASS | Jumlah usulan judul 1..3 dan panjang tiap judul <= 20 kata | jumlah=3, kata=[19, 19, 17] |
| PASS | Penelitian Terdahulu & SOTA: 10..15 studi, matriks fitur, dan pernyataan kebaruan | studi=14, matriks=True, novelty=True |
| PASS | Jadwal Penelitian (Agustus–November 2026, 10 kegiatan, sel aktif berarsir abu) | kegiatan=10, sel_arsir=32 |
| PASS | Jumlah pustaka 35..50, >= 60% jurnal/prosiding, >= 8 jurnal Sinta, italic IEEE valid | entri=46, jurnal/pros=42/46 (91.3%), Sinta=13, italic=True |
| PASS | Kecocokan dua arah sitasi [n] <-> Daftar Pustaka (urut kemunculan pertama, 0 yatim, 0 tak tersitasi) | unik=46, pustaka=46, yatim=[], tak_tersitasi=[] |
| PASS | Caption tabel di atas tabel dan berurutan (4 tabel) | salah=[], nomor=[1, 2, 3, 4] |
| PASS | Caption gambar di bawah gambar dan berurutan (4 gambar) | salah=[], nomor=[1, 2, 3, 4] |
| PASS | Tidak ada sisa penanda @@...@@, [@...], maupun karakter '*' mentah | marker=[], literal_star=False |
| PASS | Penanda [BUTUH INPUT: ...] ditandai jelas dan disorot kuning (2 penanda) | total=2, tanpa_sorot=0 |
| PASS | Anonimisasi: 0 kemunculan entitas daftar hitam pada DOCX dan naskah/*.md | temuan=[] |

## Catatan Verifikasi Manual & Pengujian

- Pemeriksaan visual halaman sampul berbingkai, tabel SOTA, jadwal penelitian, dan keempat diagram dilakukan melalui ekspor PDF LibreOffice dan perenderan PNG (`pdftoppm -r 60`).
- Penanda `[BUTUH INPUT: ...]` disorot kuning untuk pengisian metrik TAT, galat transkripsi lapangan, dan skor aktual SUS setelah pengambilan data akhir.
