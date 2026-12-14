# Ringkasan relevansi referensi — Laporan KP SES

24 referensi, semuanya **terverifikasi** lewat resolusi DOI (`verifikasi_pustaka.py`, 24 OK / 0 gagal).
Metadata ditarik dari doi.org (CSL-JSON), tidak diketik tangan.

Rentang tahun: 2017–2026. Penerbit mencakup IEEE, ACM, Springer, Elsevier, Wiley, MDPI,
dan jurnal nasional terindeks (Techno.Com, Jurnal CoreIT, IJCS, JTIK, EXPLORE, SITASI, BUSINTA).

> **Nomor IEEE `[n]` belum ditetapkan di sini.** Panduan kampus mewajibkan penomoran menurut urutan
> kemunculan pertama di naskah, jadi nomor diberikan otomatis saat build (`build_laporan.py`)
> berdasarkan kunci sitasi. Kolom "Kunci" di bawah adalah kunci yang dipakai di naskah.

## A. Masalah — performa & usability aplikasi enterprise (BAB I, BAB III, BAB IV analisis masalah)

| Kunci | Referensi | Dipakai untuk mendukung klaim |
|---|---|---|
| `turetken2017` | O. Turetken dkk., *J. Computer Information Systems*, 59(3), 2017 | Karakteristik antarmuka sistem informasi enterprise memengaruhi kinerja dan kepuasan pengguna — dasar teori keluhan "desain membingungkan" pada SES. |
| `sunyaev2023` | A. Sunyaev dkk., *Business & Information Systems Engineering*, 65(6), 2023 | Arah dan tantangan sistem informasi enterprise modern; konteks mengapa SES perlu dirombak, bukan ditambal. |
| `fachrimunandar2025` | F. Munandar & H. B. Santoso, *Indonesian J. Computer Science*, 14(1), 2025 | Metode evaluasi usability/UX pada sistem informasi pemerintah Indonesia — pembanding domestik untuk perbaikan antarmuka SES. |
| `rahayudi2022` | B. Rahayudi dkk., *BUSINTA*, 5(2), 2022 | Optimasi basis data terbukti menurunkan response time sistem informasi — menghubungkan akar masalah DB ke gejala "aplikasi lambat". |

## B. Akar masalah & solusi — desain, normalisasi, dan evolusi skema (BAB III, BAB IV perancangan)

| Kunci | Referensi | Dipakai untuk mendukung klaim |
|---|---|---|
| `efendy2018` | Z. Efendy, *Jurnal CoreIT*, 4(1), 2018 | Dasar normalisasi dalam perancangan basis data — landasan penyederhanaan 76 tabel menjadi 26 tabel. |
| `chillon2024` | A. H. Chillón dkk., *IEEE Trans. Knowledge and Data Engineering*, 36(7), 2024 | Pendekatan sistematis evolusi skema basis data relasional — landasan metode perombakan skema SES. |
| `eckwert2025` | T. Eckwert dkk., *Software and Systems Modeling*, 2025 | Evolusi skema relasional secara model-driven — mendukung pendekatan ERD-dulu sebelum DDL. |
| `mozaffari2024` | M. Mozaffari dkk., *ACM Computing Surveys*, 56(11), 2024 | Tinjauan sistematis perancangan & tuning skema otomatis, termasuk pemilihan index — kerangka menilai desain index lama vs baru. |

## C. Indexing & tuning Oracle (BAB III, BAB IV analisis dan hasil)

| Kunci | Referensi | Dipakai untuk mendukung klaim |
|---|---|---|
| `almeida2019` | F. Almeida dkk., *Cybernetics and Information Technologies*, 19(2), 2019 | Teknik analisis dan optimasi performa khusus basis data relasional Oracle — rujukan utama strategi tuning SES. |
| `samidi2023` | Samidi & Hariyanto, *Techno.Com*, 22(2), 2023 | Studi kasus performance tuning **Oracle 11g** (versi yang sama dengan produksi SES) lewat parameter, struktur, dan SQL tuning. |
| `maesaroh2022` | S. Maesaroh dkk., *IJCITSM*, 2(2), 2022 | Index sebagai sarana optimasi query — dasar pembahasan celah index pada query panas. |

## D. Aturan bisnis di basis data: package / stored procedure / view (BAB III, BAB IV implementasi)

| Kunci | Referensi | Dipakai untuk mendukung klaim |
|---|---|---|
| `septiadi2020` | A. D. Septiadi & L. J. Bae, *IJIIS*, 3(2), 2020 | Perbandingan performa penyimpanan query antara stored procedure dan function — dasar pemindahan logika ke package. |
| `aulia2023` | C. P. Aulia dkk., *SITASI*, 3(1), 2023 | Perbandingan performa query dasar vs **view** vs **stored procedure** — persis arsitektur SES baru (baca lewat view, tulis lewat package). |
| `izah2025` | O. Izah dkk., *American J. Software Engineering and Applications*, 13(1), 2025 | Manfaat stored procedure dalam membangun solusi terpusat dan konsisten lintas kanal (intranet, internet, mobile). |

## E. Design pattern & keterbacaan kode (BAB III, BAB IV implementasi)

| Kunci | Referensi | Dipakai untuk mendukung klaim |
|---|---|---|
| `aniche2017` | M. Aniche dkk., *Empirical Software Engineering*, 23(4), 2017 | Code smell khas arsitektur **MVC** — dasar menilai controller/service lama yang gemuk dan alasan menipiskannya. |
| `ikhaleel2023` | S. I. Khaleel & G. K. Al-Khatouni, *MINAR Int. J. Applied Sciences and Technology*, 5(3), 2023 | Pengukuran maintainability index **sebelum dan sesudah** refactoring — kerangka pelaporan hasil sebelum/sesudah. |
| `halepmollasi2022` | R. Halepmollasi & A. Tosun, *J. Software: Evolution and Process*, 36(1), 2022 | Hubungan refactoring dengan indikator utang teknis — konteks penghapusan cache Java dan engine approval lama. |

## F. Metodologi pengembangan (BAB III.3)

| Kunci | Referensi | Dipakai untuk mendukung klaim |
|---|---|---|
| `bjarnason2023` | E. Bjarnason dkk., *Empirical Software Engineering*, 28(5), 2023 | Model prototyping berbasis bukti empiris — melandasi metodologi yang benar-benar dipakai (prototipe HTML → rilis bertahap). |
| `prabowo2022` | H. Prabowo, F. L. Gaol & A. N. Hidayanto, *IJETAE*, 12(4), 2022 | Perbandingan SDLC dan model Prototype — alasan memilih prototyping inkremental untuk SES. |
| `prasetyo2024` | R. B. Prasetyo dkk., *JTIK*, 8(4), 2024 | Penerapan RAD pada sistem informasi berbasis web di Indonesia — pembanding praktik pengembangan cepat. |

## G. Domain — keamanan fasilitas, kontrol akses, dan pencatatan barang masuk (BAB I, BAB IV modul IMB)

| Kunci | Referensi | Dipakai untuk mendukung klaim |
|---|---|---|
| `tuptuk2018` | N. Tuptuk & S. Hailes, *J. Manufacturing Systems*, 47, 2018 | Keamanan sistem manufaktur cerdas — konteks mengapa kontrol akses di fasilitas vital seperti kilang LNG bersifat kritis. |
| `velas2024` | A. Veľas dkk., *Applied Sciences*, 14(10), 2024 | Pengujian sistem kontrol akses untuk kebutuhan manajemen keamanan — pembanding modul Badge. |
| `alsawi2026` | W. Alsawi & D. M. Ibrahim, *IJACSA*, 17(4), 2026 | Taksonomi arsitektur dan keamanan kontrol akses berbasis **QR code** — relevan dengan verifikasi QR badge dan izin IMB. |
| `sarjan2017` | Sarjan, S. Erniwati & Sriasih, *EXPLORE*, 7(2), 2017 | Sistem informasi pengolahan barang masuk/keluar berbasis web — pembanding langsung modul Izin Barang Masuk. |

---

## Koreksi metadata penerbit (auditable)

| DOI | Masalah | Tindakan |
|---|---|---|
| `10.46338/ijetae0422_19` | Penerbit memasukkan string afiliasi (`"...Department School of Information System ... Bina Nusantara University & Jakarta, Indonesia 11480"`) sebagai nama penulis pertama. | Entri pseudo-penulis itu dibuang karena jelas bukan nama orang. Penulis asli (Prabowo, Gaol, Hidayanto) tetap dari metadata. Koreksi tercatat di `KOREKSI` dalam `verifikasi_pustaka.py`; data asli tetap dapat dilihat di doi.org. |

Catatan kecil lain yang **tidak** dikoreksi (dibiarkan apa adanya karena memang begitu di sumber):
beberapa penulis Indonesia bernama tunggal (`Samidi`, `Sarjan`, `Sriasih`, `Nurhayati`) tercatat tanpa
nama depan; pada gaya IEEE ditulis sebagai nama tunggal tanpa inisial.
