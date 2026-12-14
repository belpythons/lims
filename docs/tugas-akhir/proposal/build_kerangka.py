"""Gambar Kerangka Pemikiran untuk proposal TA.

Jalankan: python3 docs/tugas-akhir/proposal/build_kerangka.py
Keluaran: docs/tugas-akhir/proposal/kerangka_pemikiran.png
"""
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

OUT = Path(__file__).with_name("kerangka_pemikiran.png")
FD = "/usr/share/fonts/truetype/liberation/"
F = ImageFont.truetype(FD + "LiberationSerif-Regular.ttf", 29)
FB = ImageFont.truetype(FD + "LiberationSerif-Bold.ttf", 31)
W, M, GAP, PAD, LH = 1600, 30, 70, 20, 37
ABU = (231, 230, 230)

BARIS = [
    [("PERMASALAHAN", [
        "1. Rata-rata dua injeksi GC dihitung dan disalin manual di luar sistem.",
        "2. Data mentah setiap injeksi tidak tersimpan sebagai bukti audit.",
        "3. Sekitar dua belas senyawa didaftarkan satu per satu sebagai parameter.",
        "4. Hasil OOS belum diberitahukan secara cepat; laporan dinilai lambat.",
    ])],
    [("PELUANG", [
        "• Perangkat lunak GC dapat mengekspor laporan ke berkas CSV.",
        "• LIMS dan purwarupa modul sudah tersedia di lokasi.",
     ]),
     ("LANDASAN", [
        "• SNI ISO/IEC 17025:2017 klausul 7.5, 7.8, 7.11.",
        "• Integritas data ALCOA (MHRA, FDA).",
        "• Penelitian terdahulu dan kesenjangannya.",
     ])],
    [("SOLUSI YANG DIUSULKAN", [
        "Modul integrasi data hasil uji GC berbasis berkas CSV pada LIMS: pembacaan CSV, "
        "pemetaan senyawa ke sub-parameter, penyimpanan per injeksi dan berkas mentah, rata-rata "
        "otomatis, penanda Manual Mod., pembandingan spesifikasi, dan notifikasi OOS.",
    ])],
    [("PENGEMBANGAN (PROTOTYPING)", [
        "Komunikasi → Perencanaan cepat → Pemodelan desain cepat → Konstruksi purwarupa → "
        "Penyerahan dan umpan balik (berulang hingga kebutuhan terpenuhi)",
    ])],
    [("PENGUJIAN DAN EVALUASI", [
        "Black-box testing  |  Ketepatan data  |  Waktu dan langkah entri  |  SUS",
    ])],
    [("HASIL YANG DIHARAPKAN", [
        "Transkripsi manual berkurang, ketepatan data 100%, waktu entri per sampel turun, "
        "data mentah tertelusur, dan skor SUS ≥ 68.",
    ])],
]


def bungkus(d, teks, lebar):
    hasil = []
    for paragraf in teks:
        kata, baris = paragraf.split(" "), ""
        indent = "    " if paragraf[:2] in ("1.", "2.", "3.", "4.", "• ") else ""
        for k in kata:
            coba = (baris + " " + k).strip() if baris else k
            if d.textlength(coba, font=F) <= lebar or not baris:
                baris = coba
            else:
                hasil.append(baris)
                baris = indent + k
        hasil.append(baris)
    return hasil


def tinggi(d, judul, teks, lebar):
    return PAD + 40 + len(bungkus(d, teks, lebar - 2 * PAD)) * LH + PAD


def kotak(d, x, y, w, h, judul, teks):
    d.rectangle([x, y, x + w, y + h], outline="black", width=3)
    d.rectangle([x + 2, y + 2, x + w - 2, y + PAD + 36], fill=ABU)
    d.line([x, y + PAD + 38, x + w, y + PAD + 38], fill="black", width=2)
    d.text((x + w / 2, y + PAD // 2 + 20), judul, font=FB, fill="black", anchor="mm")
    ty = y + PAD + 50
    for b in bungkus(d, teks, w - 2 * PAD):
        d.text((x + PAD, ty), b, font=F, fill="black")
        ty += LH


def panah(d, x, y1, y2):
    d.line([x, y1, x, y2 - 14], fill="black", width=4)
    d.polygon([(x - 12, y2 - 18), (x + 12, y2 - 18), (x, y2)], fill="black")


uji = ImageDraw.Draw(Image.new("RGB", (10, 10)))
susun, y = [], M
for baris in BARIS:
    n = len(baris)
    lebar = (W - 2 * M - (n - 1) * 40) // n
    h = max(tinggi(uji, j, t, lebar) for j, t in baris)
    susun.append((y, h, lebar, baris))
    y += h + GAP
H = y - GAP + M

img = Image.new("RGB", (W, H), "white")
d = ImageDraw.Draw(img)
for i, (y, h, lebar, baris) in enumerate(susun):
    for k, (judul, teks) in enumerate(baris):
        x = M + k * (lebar + 40)
        kotak(d, x, y, lebar, h, judul, teks)
        if i == 1:  # dari Permasalahan ke Peluang/Landasan
            panah(d, x + lebar // 2, y - GAP, y)
    if i == 2:
        y0 = susun[1][0] + susun[1][1]
        xs = [M + k * (susun[1][2] + 40) + susun[1][2] // 2 for k in range(2)]
        ym = y0 + GAP // 2
        for xx in xs:
            d.line([xx, y0, xx, ym], fill="black", width=4)
        d.line([xs[0], ym, xs[1], ym], fill="black", width=4)
        panah(d, W // 2, ym, y)
    elif i > 2:
        panah(d, W // 2, y - GAP, y)

img.save(OUT, dpi=(300, 300))
print("Tersimpan:", OUT, img.size)
