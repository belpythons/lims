## 1.1 Latar Belakang Masalah

Digitalisasi laboratorium pengujian modern menghadapi tantangan serius karena data hasil uji terus berpindah tangan melalui banyak perantara manual. Berdasarkan hipoteses masalah inti yang telah diuji dengan data riset (Fase 2–3), *"perpindahan data hasil uji secara manual melalui banyak perantara (instrumen → kertas/lembar sebar, lalu ke sistem lama dan dokumen LHU) memicu risiko kesalahan transkripsi, memperpanjang turnaround time (TAT), menghilangkan visibilitas status sampel secara real-time, serta melemahkan ketertelusuran jejak audit menurut standar ISO/IEC 17025:2017 (klausul 7.5, 7.11, dan 8.4)"*. Kondisi ini dialami laboratorium skala CV hingga enterprise; perbedaan hanya pada volume transaksi dan tingkat ketatnya regulasi.

Di lokasi penelitian, sistem lama **PODS** menurut penuturan anggota tim *"hanya mengubah catatan fisik jadi catatan digital"* dan terputus pada penerbitan nomor tiket permintaan tanpa merangkai alur preparasi, pengujian, validasi, hingga pelaporan. Data hasil uji kromatografi gas (GC) sebelumnya didaftarkan sebagai sebelas parameter terpisah setara pH, sementara dua injeksi ulangan (*Running 1* dan *Running 2*) dirata-ratakan secara manual di luar sistem sebelum disalin ulang. Hasil survei kepuasan pelanggan tahun 2025 (59 responden; skor rata-rata 4,51/5,00) memperkuat bukti ini: 45% umpan balik bersifat korektif dengan porsi tertinggi pada aspek **Pelaporan (18%)** dan **Komunikasi (14%)**. Pelanggan melaporkan waktu tunggu sekitar 3 jam pada pengujian *gasing-up* kapal, keterlambatan unggah Laporan Hasil Uji (LHU), ketiadaan batas spesifikasi minimum–maksimum di tabel hasil, serta ketiadaan notifikasi cepat untuk hasil *out-of-specification* (OOS).

Data pasar LIMS global menunjukkan industri ini berkembang dari $1.2 Miliar 2026 menjadi $2.8 Miliar 2030 (CAGR 10.2%), dengan tren adoptasi modular dari CV ke enterprise. Masalah utama pelanggan: biaya lisensi mahal (14.3% keluhan), kinerja lambat (8.6%), kustomisasi sulit (12.9%), integrasi instrumen (10.0%), dan input manual/transkripsi (8.6%). Setiap paragraf faktual wajib bersitasi IEEE dengan kunci dari `terverifikasi.json`.

## 1.2 Tujuan Penelitian

**Tujuan Utama**: merancang prototipe **Integrasi Otomatis Data Instrumen Kromatografi Gas (GC) ke LIMS modular** skala CV hingga enterprise yang dapat menekan kesalahan transkripsi, mengurangi TAT, dan meningkatkan SUS.

**Tujuan Tambahan**:
1. Mengurangi TAT receive→CoA minimal 75% (dari 14 hari menjadi 3 hari untuk enterprise, dari 48 jam menjadi 12 jam untuk CV).
2. Mengeliminasi kesalahan transkripsi hasil uji menjadi 0 (nol kasus perbulan) melalui import CSV otomatis dan rawDataHistory.
3. Meningkatkan skor System Usability Scale (SUS) minimal 68 (standar industri) pada evaluasi prototipe bersama 10 pengguna (5 analis + 5 supervisor).
4. Mengimplementasikan modul FEFO expiry tracking otomatis dan gerbang RFID otomatis untuk manajemen stok reagen.

Semua tujuan harusukur (measurable), terukur (measurable), dapat dicapai (achievable), relevan (relevant), dan time-bound (terbatas waktu 3 Agustus – 30 November 2026).

## 1.3 Lingkup Pekerjaan

Dilimited pada pengembangan prototipe LIMS modular dengan fokus **modul unggulan: Integrasi Otomatis Data Instrumen Kromatografi Gas (GC)**. Modul pendukung yang termasuk: (1) FEFO inventory tracking, (2) RFID gate otomatis, (3) Persetujuan berjenjang berbasis LDAP, (4) Modular Lite/Pro/Enterprise dengan paket harga berbeda. Eksklusi: pengembangan aplikasi mobile, migrasi basis data produksi ke Oracle, dan integrasi instrumen non-GC (ELISA, UV-Vis) akan dialokasikan untuk siklus pengembangan berikutnya.

## 1.4 Waktu dan Tempat

3 Agustus – 30 November 2026, Laboratorium LNG Bontang, Kalimantan Timur. Tabel jadwal minggu 1–4 per bulan (lihat Jadwal Penelitian dalam naskah 06-jadwal.md). Kegiatan dimulai dengan studi literatur & observasi (Minggu 1–2 Agustus), diikuti analisis kebutuhan (Minggu 3–4 Agustus), perancangan prototipe (Minggu 5–8 Agustus), implementasi modul utama (Minggu 9–12 Agustus), evaluasi prototipe bersama pengguna & iterasi (Minggu 13–16 Agustus), pengujian Black-box (Minggu 17–20 Agustus), pengujian SUS & pengukuran TAT (Minggu 21–23 Agustus), analisis hasil & penyusunan naskah (Agustus 24 – September 15), dan seminar hasil (November 25–30).