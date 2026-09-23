# QA-02 — Internal Audit: 6 dokumen checklist, hapus Agenda & Riwayat Berkas Checklist

**Sheet:** NO 23, NO 24, NO 26 (baris kedua) · **URL:** `/qms/audit/{id}` · **Bergantung:** –

## Permintaan
- NO 23: "Tambahin disini **Agenda Internal Audit**. Jadi ada total **6 Dokumen Upload**." (gambar: kartu
  Checklist Internal Audit berisi 5 slot).
- NO 24: "Agenda yg disini hapus aja." (gambar: kartu "Agenda Internal Audit" dengan Isi Agenda Baku /
  Tambah Agenda dan tabel topik).
- NO 26 (ke-2): "Riwayat berkas checklist ini hapus aja."

Artinya: agenda tidak lagi diketik per butir, cukup **diunggah sebagai dokumen** di checklist.

## Kondisi sekarang (`BlimsQmsAuditController.java`, `qms-audit-detail.html`)
- `SLOTS` controller :67-73: undangan (FL/ADK.05), checklist (ADK.02), temuan (ADK.01), tindakan (ADK.03),
  notulen (FIL.01). Kelengkapan `round(have*100/SLOTS.length)` di :149-155; kartu daftar memakai nilai sama (:200-202).
- Kartu Checklist: template :118-152, modal unggah `ckBg` :441-463, route `POST /qms/audit/{id}/checklist-file` :611.
- Kartu Agenda: template :154-199 (form seed-standard :160-165, tombol :166-167, tabel :170-194), modal `agBg`
  :465-484, JS :554-567; controller build :305-316; route agenda :660 & :683; "Isi Agenda Baku"
  `BlimsQmsStandardController.java:223` (topik `AUDIT_AGENDA` :91).
- Riwayat Berkas Checklist: template :307-330, controller :289-303 (`cfiles`).

## Langkah
1. Tambah slot ke `SLOTS`: `{"agenda", "Agenda Internal Audit", ""}` — letakkan setelah "Surat Undangan"
   (urutan proses). Kelengkapan otomatis jadi /6.
2. Hapus kartu Agenda dari template (:154-199), modal `agBg`, dan JS agenda. Hapus build agenda di `detail()`.
3. Hapus route agenda (:660, :683) dan route `/qms/audit/{id}/seed-standard` di `BlimsQmsStandardController`
   beserta `AUDIT_AGENDA` **hanya jika** tidak dipakai modul lain (grep dulu). Data `QMS_AUDITAGENDA` lama
   dibiarkan di DB (tidak dibaca lagi) — jangan hapus data tanpa persetujuan.
4. Hapus kartu Riwayat Berkas Checklist (:307-330) dan `cfiles` di controller. **Versi lama tetap tersimpan**
   (baris c6=N) — hanya tampilannya yang hilang. Riwayat Laporan Audit (:332-355) dan Audit Log **tetap**.
5. Periksa seeder masif (`BlimsQmsMasifQaSeeder`) yang menulis `QMS_AUDITAGENDA`: hentikan penulisannya agar
   data dummy konsisten; bila ada `QMS_AUDITFILE` slot, tambahkan slot `agenda`.

## Kriteria selesai
- Checklist menampilkan 6 slot, persentase dihitung dari 6, di detail maupun kartu daftar.
- Tidak ada kartu Agenda dan Riwayat Berkas Checklist; Preview/Download/Ganti slot tetap jalan.

## Uji
- Test: `SLOTS.length == 6`; render detail tidak memuat teks "Isi Agenda Baku" / "Riwayat Berkas Checklist".
- Browser: unggah ke slot Agenda → ring kelengkapan naik 1/6.
