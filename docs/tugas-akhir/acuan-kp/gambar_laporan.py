"""Dua gambar khusus laporan KP: keterkaitan unit kerja dan perbandingan alur izin.

    python gambar_laporan.py   ->  gambar/unit-kerja-kp.png, gambar/alur-izin-kp.png
"""
import pathlib
import subprocess
import sys
import tempfile

HERE = pathlib.Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parents[1] / "tools" / "diagram"))
import drawio_kit  # noqa: E402
from drawio_kit import Page, gaya, simpan  # noqa: E402
from gen_diagram_ses import DRAWIO  # noqa: E402


def unit_kerja():
    p = Page("unit", "")
    atas = p.box(250, 20, 260, 50, "PT Badak NGL", gaya("abu", "fontStyle=1;"))
    kiri = p.box(40, 130, 320, 60, "Human Capital\nLearning and Development Section", gaya("biru"))
    kanan = p.box(400, 130, 320, 60, "Business Support Department\nInformation Technology Section", gaya("hijau"))
    adm = p.box(40, 240, 320, 90, "Administrasi Kerja Praktek:\nsurat penerimaan, jadwal penilaian,\ndan surat keterangan", gaya())
    tek = p.box(400, 240, 320, 90, "Penempatan dan pembimbingan:\npenugasan, rapat koordinasi,\ndan penilaian lapangan", gaya())
    mhs = p.box(230, 400, 300, 60, "Mahasiswa Kerja Praktek\nSTITEK Bontang", gaya("kuning", "fontStyle=1;"))
    for a, b in ((kiri, adm), (kanan, tek)):
        p.edge(a, b)
    p.link(atas, (380, 70), kiri, (200, 130), points=[(380, 100), (200, 100)])
    p.link(atas, (380, 70), kanan, (560, 130), points=[(380, 100), (560, 100)])
    p.link(adm, (200, 330), mhs, (230, 430), points=[(200, 430)])
    p.link(tek, (560, 330), mhs, (530, 430), points=[(560, 430)])
    return p


def alur_izin():
    p = Page("alur", "")
    kolom = (
        (20, "merah", "Sebelum: surat fisik", [
            "Vendor menyiapkan surat pengantar dan salinan dokumen",
            "Admin departemen mengetik ulang memo permohonan",
            "Berkas diantar antarmeja untuk lima tanda tangan",
            "Surat izin dicetak dan dibawa pengemudi",
            "Pos jaga mencocokkan surat, barang, dan kendaraan secara manual",
        ], "Sekitar satu hari kerja per pengajuan (keterangan pengguna)"),
        (380, "biru", "Sesudah: Security Suite", [
            "Vendor atau pegawai mengisi formulir pada web",
            "Sistem memeriksa periode dan masa berlaku dokumen, lalu mengirim surel",
            "Persetujuan berjenjang di sistem: 1 sampai 5 langkah sesuai jenis izin",
            "Surat izin berkode QR terbit otomatis",
            "Petugas gerbang memindai QR, memeriksa, dan mencatat keluar masuk",
        ], "Tanpa perpindahan berkas; lama keputusan bergantung pada penyetuju"),
    )
    for x, warna, judul, langkah, catatan in kolom:
        p.box(x, 20, 320, 44, judul, gaya(warna, "fontStyle=1;"))
        prev = None
        for i, t in enumerate(langkah):
            c = p.box(x, 94 + i * 100, 320, 70, "%d. %s" % (i + 1, t), gaya())
            if prev:
                p.edge(prev, c)
            prev = c
        p.box(x, 604, 320, 70, catatan, gaya(warna, "dashed=1;"))
    return p


def main():
    Page.banner = False
    drawio_kit.HURUF = 16
    pages = {"unit-kerja-kp": unit_kerja(), "alur-izin-kp": alur_izin()}
    with tempfile.TemporaryDirectory() as tmp:
        berkas = pathlib.Path(tmp) / "gambar.drawio"
        simpan(berkas, list(pages.values()))
        for i, nama in enumerate(pages, 1):
            subprocess.run([str(DRAWIO), "-x", "-f", "png", "-s", "2", "-b", "6", "-p", str(i), "-o", str(HERE / "gambar" / (nama + ".png")), str(berkas)],
                           check=True, capture_output=True, timeout=180)
            print(nama)


if __name__ == "__main__":
    main()
