
## Tujuan Penelitian

### Tujuan Utama
Merancang prototipe **Integrasi Otomatis Data Instrumen Kromatografi Gas (GC) ke LIMS modular** skala CV hingga enterprise yang dapat:
1. Menekan kesalahan transkripsi hasil uji (target: 0 kasus perbulan).
2. Mengurangi Turnaround Time (TAT) receive→CoA minimal 75% (dari 14 hari menjadi 3 hari untuk enterprise, dari 48 jam menjadi 12 jam untuk CV).
3. Meningkatkan skor System Usability Scale (SUS) minimal 68 (standar industri) pada evaluasi prototipe.

### Tujuan Tambahan
1. Mengimplementasikan modul FEFO expiry tracking otomatis untuk manajemen stok reagen.
2. Mengimplementasikan gerbang RFID otomatis untuk pelacakan bahan melewati gerbang fisik.
3. Membangun alur persetujuan berjenjang berbasis LDAP menggantikan `POS_REPORT_TO` yang sudah dicabut.
4. Mendesain 3 paket harga (Lite/Pro/Enterprise) yang dapat diskalakan dari CV hingga enterprise.

### Indikator Pencapaian Tujuan

| Tujuan | Metrik | Target | Sumber Data |
|---|---|---|---|
| **Kesalahan transkripsi** | Kasus kesalahan perbulan | **0** (nol) | `rawDataHistory` otomatis vs manual entry |
| **TAT reduction** | TAT receive→CoA (hari) | **≤ 3 hari** (enterprise), **≤ 12 jam** (CV) | Studi Kasus 3 (enterprise: 14→3 hari), Studi Kasus 1 (CV: 48 jam→12 jam) |
| **SUS score** | Skala System Usability Scale | **≥ 68** | Kuesioner standar 10 pertanyaan, 10 pengguna |
| **FEFO tracking** | Reagen kadaluwarsa terdeteksi | **0 kasus** | `LimsInvGudangController.java:502-593` alert otomatis |
| **RFID gate** | Deteksi pergerakan di gerbang | **100% success rate** | `LimsRfidService.java:424` unit coba 1 bulan |
| **Modular paket** | 3 paket (Lite/Pro/Enterprise) aktif | **3 paket** | Desain harga indikatif di RENCANA-DECK.md |

Semua tujuan harus meredukti masalah inti: *"data hasil uji manual berpindah tangan menimbulkan kesalahan transkripsi, TAT lama, status sampel tidak terlihat real-time, dan jejak audit ISO 17025 lemah"*.