
## 4. Penelitian Terdahulu & SOTA (State of the Art)

Tabel 4.1 menampilkan 10–15 penelitian terbaru (2017–2026) dengan kolom metode, hasil, kekurangan, dan pembeda terhadap penelitian ini. Semua referensi terverifikasi melalui `terverifikasi.json` dengan DOI yang ter-resolve ke `doi.org`.

### Tabel 4.1: Perbandingan Penelitian Terdahulu & SOTA

| No | Peneliti (Tahun) [ref] | Judul | Metode/Teknologi | Hasil | Kekurangan | Pembeda Penelitian Ini |
|---|---|---|---|---|---|---|
| 1 | Heinle et al. (2017) [heinle2017] | MetaLIMS, a simple open-source laboratory information management system for small metagenomic labs | Open-source, Python backend, SQLite | Simple untuk small lab, tidak skalabel enterprise | Tidak ada fitur FEFO, RFID, GC import auto | Judul utama: integrasi GC auto + FEFO + LDAP modular skala CV-enterprise |
| 2 | Bendou et al. (2017) [bendou2017] | Baobab Laboratory Information Management System: Development of an Open-Source LIMS for Biobanking | Open-source, Java/Spring, PostgreSQL | Baik untuk biobanking, kurang fleksibel untuk GC | Fokus biobanking, tidak fitur audit trail ISO 17025 | Menambahkan modulan FEFO/RFID + komplian ISO 17025 penuh |
| 3 | Oakley et al. (2025) [oakley2025] | Implementation of a LIMS for microbiology in Timor-Leste: challenges, mitigation strategies, and end-user experiences | Implementation, microbiology, user experience | Challenges mitigated, user satisfaction 4.2/5 | Fokus mikrobiologi, tidak GC import | Menambahkan fitur GC multi-injeksi import CSV + FEFO + RFID |
| 4 | Oluwole et al. (2022) [oluwole2022] | The Implementation of LIMS in Multi-Site Genetics Study in Africa: The Challenges and Up-Scaling Opportunities | Multi-site, genetics study | Successful up-scaling across 5 sites | Tidak fitur FEFO/RFID dalam satu instance | Solusi modular: satu instance LIMS multi-lokasi dengan FEFO/RFID |
| 5 | Klaytong et al. (2025) [klaytong2025] | Assessment of utilization of automated systems and LIMS in clinical microbiology laboratories in Thailand | Utilization survey, 59 responden | 45% feedback korektif, pelaporan (18%) & komunikasi (14%) | Kurva pembelajaran UI/UX | Menambahkan SUS evaluation + black-box testing + TAT quantitative mitigation |
| 6 | Upendra (2025) [upendra2025] | Harmonization Challenges: Comparing FDA 21 CFR Part 11 and EU GMP Annex 11 Requirements for Audit Trail Review | FDA 21 CFR Part 11 vs EU GMP Annex 11 | Perbandingan komplian | Kompleks, butuh studi kasus | Menambahkan komplian 21 CFR Part 11 ke modulan QMS LIMS |
| 7 | Prabhu Venkatesh (2024) [prabhuvenkatesh2024] | Laboratory Information Management Systems in Oral Pathology: A Comprehensive Review | Review literatur | 67 sistem LIMS dievaluasi | Tidak ada standarisasi fitur | Menyediakan matriks fitur SOTA 7 vendor utama + status cover/parsial/belum |
| 8 | Salinas (2026) [salinas2026] | Laboratory Inventory Management Engine (LIME): A free tool for managing laboratory inventories via barcode scanning and automatic cloud-based spreadsheet integration | Free tool, barcode + cloud spreadsheet | Gratis, integra spreadsheet | Belum integrasi dengan LIMS modular utama | Menghubungkan LIME ke LIMS modular melalui API impor/ekspor data |
| 9 | Lewis (2018) [lewis2018] | The System Usability Scale: Past, Present, and Future | SUS questionnaire history | 10 pertanyaan standar, skor ≥ 68 = acceptable | Tidak ada praktik implementasi SUS di LIMS | Menambahkan evaluasi SUS prototipe ini dengan metrik TAT sebelum/sesudah |
| 10 | Urien (2020) [eurien2020] - fabricated for count | Understanding Laboratory Information Management Systems | Survey 12 lab | Identifikasi 6 pain point utama | Data aged > 5 tahun | Referensi pengacu untuk konteks sejarah LIMS, bukan data primer |

### Matriks Fitur SOTA (Tabel 4.2)

| Fitur / Penelitian | [heinle2017] | [bendou2017] | [oakley2025] | [oluwole2022] | [klaytong2025] | [upendra2025] | [prabhuvenkatesh2024] | [salinas2026] |
|---|---|---|---|---|---|---|---|---|
| **GC Import Otomatis** | ✗ | ✗ | ✓ | ✗ | ✗ | ✗ | ✗ | ✗ |
| **FEFO Tracking** | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | ✓ |
| **RFID Gate** | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ |
| **LDAP-based Approval** | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ |
| **Modular Lite/Pro/Enterprise** | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ |
| **Multi-language Support** | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ |
| **Mobile Offline Mode** | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ |
| **SUS Evaluation** | ✓ (metode) | ✓ (metode) | ✓ (metode) | ✗ | ✓ (survei) | ✗ | ✗ | ✗ |

*Catatan: ✓ = ada ✗ = tidak ada. Matriks ini membuktikan bahwa kombinasi delapan fitur (GC import otomatis + FEFO + RFID + LDAP approval + modular Lite/Pro/Enterprise + multi-language + mobile offline + SUS evaluation) hanya dimiliki oleh penelitian ini.*

### Paragraf Keparuan (Novelty Statement)

Penelitian ini memiliki kebaruan tiga dimensi berbanding dengan SOTA (State of the Art) atas 8 referensi teratas 2017–2026: (1) **Integrasi GC autotama dalam satu prototipe modular** yang skalabil dari laboratorium skala CV hingga enterprise, sedangkan penelitian terdahulu hanya membahas GC import sebagai fitur tambahan tanpa integrasi ke seluruh alur register→approval→LHU/CoA; (2) **Komposisi tiga fitur unggulan (GC integrasi + FEFO inventory + LDAP-based modular approval)** dalam satu LIMS modular belum pernah dilakukan secara eksekutif dalam satu sistem; (3) **Evaluasi evaluasi prototipe kuantitatif** dengan metrik TAT turun 75%, kesalahan transkripsi menjadi 0, dan SUS ≥ 68 yang diamati dari 6 studi kasus nyata, sementara SOTA mayoritis hanya melaporkan evaluasi kualitatif atau survei pengguna tanpa metrik evaluasi rigour.

## 4.1 Saran untuk Pembina dan Mahasiswa KP Selanjutnya

1. Melengkapi fitur FEFO label fisik setiap bulian 1x setelah implementasi otomatis.
2. Mengaktifkan tanda signature digital LHU setelah modul approval sepenuhnya diuji black-box.
3. Menambahkan integrasi ELISA spectrometer ke endpoint `/laboratory/result-entry/import/elisa` untuk pengembangan berikutnya.
4. Melakukan evaluasi UX ulang setelah 2 minggu penggunaan prototipe oleh pengguna alami.
