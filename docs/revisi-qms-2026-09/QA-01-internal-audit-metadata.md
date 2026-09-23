# QA-01 — Internal Audit: Auditor isian panjang & header bisa diedit

**Sheet:** NO 21, NO 22 · **URL:** `/qms/p/internal-audit`, `/qms/audit/{id}` · **Bergantung:** –

## Permintaan
- NO 21: "Di bagian Buat Audit, bagian Auditor isian panjang deskripsi aja karna biasanya ada 4 Asesor."
- NO 22: "Ini penamaan nya dan lainnya dibagian ini tolong editable ya." (gambar: kartu header detail audit —
  judul "UJI - Verifikasi Checklist Internal Audit", Tahun, Tgl. Pelaksanaan, Area/Bagian, Auditor, Standar Acuan).

## Kondisi sekarang
- Controller `BlimsQmsAuditController.java` (702 baris). Modul `QMS_AUDIT`: code=No. Audit (`IA-yyyy-nn`),
  name=Judul, c1=Tahun, c2=Tgl. Pelaksanaan, c3=Area/Bagian, c4=Auditor, c5=Standar Acuan, description=Catatan,
  status (Planned/In Progress/Completed/Closed), orderNo=tahun*100+seq.
- Modal Buat Audit: `qms-audit.html:138-173`; Auditor = `<input name="auditor">` satu baris di **:158**.
- Header detail: `qms-audit-detail.html:84-90`, **read-only**. Satu-satunya form di header = status (:104-115).
- `POST /qms/audit/create` :343 · `POST /qms/audit/{id}/status` :374. **Tidak ada route edit metadata.**

## Langkah
1. `qms-audit.html:158`: ganti input Auditor menjadi `<textarea name="auditor" rows="3">` dengan placeholder
   "Satu nama per baris, mis. 4 asesor". c4 sudah `length=1000` di `BlimsMasterItem` → cukup.
2. Detail header: tampilkan Auditor dengan `white-space:pre-line` agar baris-baris asesor terlihat.
3. Tambah `POST /qms/audit/{id}/update` (canWrite): menerima title, code, year, date, area, auditor, standard,
   notes → set name/code/c1/c2/c3/c4/c5/description. Validasi: judul & tahun wajib, tahun 2000–2100. Perbarui
   `orderNo` bila tahun berubah. Tulis `QMS_AUDITLOG` "Update metadata".
4. `qms-audit-detail.html`: tombol **Edit** di kartu header (hanya `canWrite`) → modal berisi field yang sama
   dengan Buat Audit (Auditor textarea), terisi nilai sekarang. Pakai pola modal `qms-modalbg` yang sudah ada.
5. Judul panjang di header tidak boleh terpotong (aturan NO 41).

## Kriteria selesai
- Buat Audit: Auditor multi-baris tersimpan utuh.
- Detail: tombol Edit mengubah judul, No. Audit, tahun, tanggal, area, auditor, standar, catatan; perubahan
  tercatat di Audit Log.
- Non-canWrite tidak melihat tombol Edit dan POST ditolak.

## Uji
- Test render `qms-audit-detail` dengan auditor 4 baris; test controller update (mock `BlimsService`).
- Browser: buat audit dengan 4 asesor → buka detail → Edit → ganti judul → tersimpan.
