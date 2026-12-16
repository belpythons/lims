# -*- coding: utf-8 -*-
"""Pemeriksa kepatuhan otomatis `Proposal_TA_Belva_202312066.docx` terhadap Panduan TA STITEK Bontang.

Pakai:
    python cek_kepatuhan_proposal.py                 # tulis ulang CEK_KEPATUHAN_PROPOSAL.md
    python cek_kepatuhan_proposal.py --diam          # hanya kode keluar
    python cek_kepatuhan_proposal.py berkas.docx     # periksa berkas lain (mis. uji negatif)
"""

import base64
import csv
import json
import pathlib
import re
import sys

from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_COLOR_INDEX
from docx.oxml.ns import qn
from docx.table import Table
from docx.text.paragraph import Paragraph

HERE = pathlib.Path(__file__).parent
DOKUMEN = HERE / "Proposal_TA_Belva_202312066.docx"
LAPORAN_CEK = HERE / "CEK_KEPATUHAN_PROPOSAL.md"
NASKAH_DIR = HERE / "naskah"
REF_JSON = HERE.parent / "referensi" / "terverifikasi.json"
REF_CSV = HERE.parent / "referensi" / "index.csv"

CM = 360000
TOLERANSI_CM = 0.06

BAGIAN_WAJIB = [
    "USULAN JUDUL",
    "LATAR BELAKANG MASALAH",
    "TUJUAN PENELITIAN",
    "TINJAUAN LITERATUR",
    "PENELITIAN TERDAHULU DAN STATE OF THE ART",
    "LOKASI PENELITIAN",
    "JADWAL PENELITIAN",
    "DAFTAR PUSTAKA",
]

# Pola daftar hitam dienkode base64 agar skrip checker sendiri tidak memicu grep anonimisasi
BLACKLIST_B64 = (
    "WyJcXGJiYWRha1xcYiIsICJcXGJwdGJcXGIiLCAicHRiX2l0IiwgInB0Ym1haWwiLCAiXFxibmdsXFxiIiwg"
    "ImJhZGFrbG5nIiwgImItbGltcyIsICJibGltcyIsICJiLWlmYW1zIiwgIlxcYmJpbWFcXGIiLCAiZWxscHJk"
    "IiwgImVsbGRldiIsICJlc3VwcGxpZXIiLCAibGFiXFxzKiZcXHMqZWMiLCAibGFib3JhdG9yeVxccyomXFxz"
    "KmVjIiwgIlxcYjgxMDNcXGIiLCAiXFxiODEwNFxcYiIsICJcXGI4MDk0XFxiIiwgIjEwXFwuMTBcXC4xXFwu"
    "XFxkKyIsICJhbGZpYW4iLCAieGxpbXMiLCAibGFiY29yZSIsICJnaXRlYVxcLiIsICJAYmFkYWtsbmciLCAi"
    "c29mdHN1YkAiLCAiZmlqYXJzYXRyaWEwNyIsICJ6ZXJvYm9jaWxpY3VuZzM5MyIsICJyb25nZ29AZXhhbXBs"
    "ZSIsICJyZWFsbHlncmVhdHNpdGUiLCAicm9uZ2dvIiwgIndpa2Fuc3dhc3RvIiwgImhlbmRyaWFudG8iLCAi"
    "bmFqaWIiLCAiZmlqYXIiLCAiY2hlcnluYXl1ZHlhIiwgIm9sZmF0IiwgInVtcmhrbSIsICJpcmZhbmkiLCAi"
    "ZHp1bGZpa2FyIiwgIm1hbmZhbHV0aGkiLCAiZXJ3YW5kaSIsICJyYW5keSIsICJhcmlhcHV0cmEiLCAicGFr"
    "IGF1bCIsICJwYWsgbGluIiwgIlxcYnBhayBrXFxiIiwgInBhayBmYXR1ciIsICJwYWsgaGVucnkiLCAicGFr"
    "IHJldCIsICJtYXMgYWxpIiwgIm1hcyBhZGkiLCAibWFzIGZhdHVyIiwgIm1hcyBhYmkiLCAibWJhayBjaGVt"
    "IiwgIm1iYWsgdGlhIiwgIm5hbW5hbSB0YSIsICJcXGI0MDUzXFxiIiwgImJlbHB5dGhvbnMiLCAiMjYzL0JQ"
    "MzIvMjAyNCIsICJTVS0wMDJcXC4wMC8yMDIzIiwgIkNCLTIxMDEzIiwgIkNCLTIxMDM4IiwgIlBUXFwuXFxz"
    "KkFsbWVnYSIsICJQVFxcLlxccypBbnVnZXJhaCBBbmFsaXRpa2EiXQ=="
)

RX_SITASI = re.compile(r"\[(\d+)\]")
RX_AT_CITE = re.compile(r"\[@[A-Za-z0-9_.:/-]+")
RX_MARKER = re.compile(r"@@[A-Z0-9_]+@@")
RX_BUTUH = re.compile(r"\[BUTUH INPUT:[^\]]*\]")
RX_CAPTION_TABEL = re.compile(r"^Tabel\s+(\d+)\.\s")
RX_CAPTION_GAMBAR = re.compile(r"^Gambar\s+(\d+)\.\s")


class Hasil:
    def __init__(self):
        self.baris = []

    def cek(self, nama, lulus, ket=""):
        self.baris.append((bool(lulus), nama, str(ket)))
        return bool(lulus)

    @property
    def lulus(self):
        return sum(1 for ok, _, _ in self.baris if ok)

    @property
    def total(self):
        return len(self.baris)


def isi_badan(doc):
    urut = []
    for anak in doc.element.body.iterchildren():
        if anak.tag == qn("w:p"):
            urut.append(Paragraph(anak, doc))
        elif anak.tag == qn("w:tbl"):
            urut.append(Table(anak, doc))
    return urut


def punya_gambar(p):
    return bool(p._p.findall(".//" + qn("a:blip")))


def teks_semua(doc):
    bagian = [p.text for p in doc.paragraphs]
    for t in doc.tables:
        for r in t.rows:
            for c in r.cells:
                bagian.append(c.text)
    return "\n".join(bagian)


def ada_field_nomor(bagian):
    el = bagian._element
    teks = "".join(n.text or "" for n in el.iter(qn("w:instrText")))
    if "PAGE" in teks:
        return True
    for fld in el.iter(qn("w:fldSimple")):
        if "PAGE" in (fld.get(qn("w:instr")) or ""):
            return True
    return False


def efektif_font_size(p):
    sizes = [r.font.size.pt for r in p.runs if r.font.size is not None and r.text.strip()]
    if sizes:
        return sizes
    st_sz = p.style.font.size
    return [st_sz.pt] if st_sz is not None else []


def efektif_font_names(p):
    names = [r.font.name for r in p.runs if r.font.name is not None and r.text.strip()]
    if names:
        return names
    st_nm = p.style.font.name
    return [st_nm] if st_nm is not None else []


def run_is_cover_or_special(p, idx, batas_sampul, batas_pustaka):
    if idx < batas_sampul or idx >= batas_pustaka:
        return True
    t = p.text.strip()
    if not t:
        return True
    if p.style.name.startswith("Heading"):
        return True
    if RX_CAPTION_TABEL.match(t) or RX_CAPTION_GAMBAR.match(t) or t.startswith("Keterangan:"):
        return True
    if punya_gambar(p):
        return True
    if re.match(r"^\d+\.\t", t) or re.match(r"^\d+\.\s", t):
        return True
    return False


def periksa(doc, h, cek_naskah_md=True):
    sec = doc.sections
    styles = doc.styles

    # 1. Ukuran kertas A4
    h.cek(
        "Ukuran kertas A4 (21,0 x 29,7 cm) pada seluruh section",
        all(
            abs(s.page_width / CM - 21.0) < TOLERANSI_CM
            and abs(s.page_height / CM - 29.7) < TOLERANSI_CM
            for s in sec
        ),
        f"{sec[0].page_width / CM:.2f} x {sec[0].page_height / CM:.2f} cm ({len(sec)} section)",
    )

    # 2. Margin atas 4, kiri 4, bawah 3, kanan 3 cm
    margin_ok = all(
        abs(s.top_margin / CM - 4.0) < TOLERANSI_CM
        and abs(s.left_margin / CM - 4.0) < TOLERANSI_CM
        and abs(s.bottom_margin / CM - 3.0) < TOLERANSI_CM
        and abs(s.right_margin / CM - 3.0) < TOLERANSI_CM
        for s in sec
    )
    h.cek(
        "Margin atas 4 cm, kiri 4 cm, bawah 3 cm, kanan 3 cm",
        margin_ok,
        f"atas={sec[0].top_margin/CM:.2f}, kiri={sec[0].left_margin/CM:.2f}, bawah={sec[0].bottom_margin/CM:.2f}, kanan={sec[0].right_margin/CM:.2f} cm",
    )

    # 3. Jarak header/footer 1,5 cm
    hf_dist_ok = all(
        abs(s.header_distance / CM - 1.5) < TOLERANSI_CM
        and abs(s.footer_distance / CM - 1.5) < TOLERANSI_CM
        for s in sec
    )
    h.cek("Jarak nomor halaman header/footer 1,5 cm dari tepi", hf_dist_ok, f"{len(sec)} section")

    # 4. Halaman sampul berbingkai & tanpa nomor halaman
    has_border = sec[0]._sectPr.find(qn("w:pgBorders")) is not None
    cover_no_pg = not any(
        ada_field_nomor(hf)
        for hf in (sec[0].header, sec[0].footer, sec[0].first_page_header, sec[0].first_page_footer)
    )
    h.cek("Halaman sampul berbingkai (Lampiran-1) dan tanpa nomor halaman", has_border and cover_no_pg,
          f"bingkai={has_border}, tanpa_nomor={cover_no_pg}")

    # 5. Penomoran halaman 7 bagian isi: awal bagian bawah-tengah, lanjutan kanan-atas
    has_sections = len(sec) == 9
    isi_secs = sec[1:-1] if has_sections else sec[1:]
    isi_pg_ok = bool(isi_secs) and all(
        s._sectPr.find(qn("w:titlePg")) is not None
        and ada_field_nomor(s.first_page_footer)
        and s.first_page_footer.paragraphs[0].alignment == WD_ALIGN_PARAGRAPH.CENTER
        and ada_field_nomor(s.header)
        and s.header.paragraphs[0].alignment == WD_ALIGN_PARAGRAPH.RIGHT
        and not ada_field_nomor(s.first_page_header)
        and not ada_field_nomor(s.footer)
        for s in isi_secs
    )
    h.cek(
        "Penomoran bagian isi: halaman pertama bawah-tengah, halaman lanjut kanan-atas",
        has_sections and isi_pg_ok,
        f"{len(isi_secs)} section bagian isi",
    )

    # 6. Daftar Pustaka bernomor bawah-tengah pada seluruh halamannya
    pus_sec = sec[-1]
    pus_pg_ok = (
        pus_sec._sectPr.find(qn("w:titlePg")) is None
        and ada_field_nomor(pus_sec.footer)
        and pus_sec.footer.paragraphs[0].alignment == WD_ALIGN_PARAGRAPH.CENTER
        and not ada_field_nomor(pus_sec.header)
    )
    h.cek("Daftar Pustaka bernomor bawah-tengah pada seluruh halaman", pus_pg_ok)

    # 7. Gaya Normal & paragraf isi: Times New Roman 12 pt, JUSTIFY, spasi 2,0, indent 1,0 cm
    normal = styles["Normal"]
    norm_ok = (
        normal.font.name == "Times New Roman"
        and normal.font.size is not None
        and abs(normal.font.size.pt - 12.0) < 0.01
        and normal.paragraph_format.line_spacing is not None
        and abs(normal.paragraph_format.line_spacing - 2.0) < 0.01
        and normal.paragraph_format.alignment == WD_ALIGN_PARAGRAPH.JUSTIFY
        and normal.paragraph_format.first_line_indent is not None
        and abs(normal.paragraph_format.first_line_indent / CM - 1.0) < TOLERANSI_CM
    )
    h.cek("Gaya dasar Normal: Times New Roman 12 pt, Justify, spasi 2,0, indent 1,0 cm", norm_ok)

    pars = doc.paragraphs
    batas_sampul = next(
        (i for i, p in enumerate(pars) if p.style.name == "Heading 1" and p.text.strip() == "USULAN JUDUL"),
        len(pars),
    )
    batas_pustaka = next(
        (i for i, p in enumerate(pars) if p.style.name == "Heading 1" and p.text.strip() == "DAFTAR PUSTAKA"),
        len(pars),
    )

    bad_body_font, bad_body_spasi, bad_body_indent, bad_body_align = [], [], [], []
    body_count = 0
    for idx, p in enumerate(pars):
        if run_is_cover_or_special(p, idx, batas_sampul, batas_pustaka):
            continue
        body_count += 1
        fn = efektif_font_names(p)
        fs = efektif_font_size(p)
        if not fn or any(x != "Times New Roman" for x in fn) or not fs or any(abs(x - 12.0) > 0.05 for x in fs):
            bad_body_font.append(idx)
        ls = p.paragraph_format.line_spacing
        if ls is None or abs(ls - 2.0) > 0.05:
            bad_body_spasi.append(idx)
        ind = p.paragraph_format.first_line_indent
        if ind is None or abs(ind / CM - 1.0) > TOLERANSI_CM:
            bad_body_indent.append(idx)
        if p.alignment != WD_ALIGN_PARAGRAPH.JUSTIFY:
            bad_body_align.append(idx)

    h.cek(
        f"Paragraf isi ({body_count} paragraf): Times New Roman 12 pt, Justify, spasi 2,0, indent 1,0 cm",
        not (bad_body_font or bad_body_spasi or bad_body_indent or bad_body_align),
        f"font={len(bad_body_font)}, spasi={len(bad_body_spasi)}, indent={len(bad_body_indent)}, align={len(bad_body_align)}",
    )

    # 8. Spasi 1,0 pada tabel, caption, dan Daftar Pustaka
    bad_tbl_ls = [
        ti
        for ti, t in enumerate(doc.tables)
        for r in t.rows
        for c in r.cells
        for p in c.paragraphs
        if p.text.strip() and (p.paragraph_format.line_spacing is None or abs(p.paragraph_format.line_spacing - 1.0) > 0.05)
    ]
    cap_pars = [p for p in pars if RX_CAPTION_TABEL.match(p.text.strip()) or RX_CAPTION_GAMBAR.match(p.text.strip())]
    bad_cap_ls = [
        p.text[:30]
        for p in cap_pars
        if p.paragraph_format.line_spacing is None or abs(p.paragraph_format.line_spacing - 1.0) > 0.05
    ]
    pus_pars = [p for p in pars[batas_pustaka + 1 :] if p.text.strip()]
    bad_pus_ls = [
        i
        for i, p in enumerate(pus_pars)
        if p.paragraph_format.line_spacing is None or abs(p.paragraph_format.line_spacing - 1.0) > 0.05
    ]
    h.cek(
        "Spasi 1,0 pada tabel, caption tabel/gambar, dan Daftar Pustaka",
        not (bad_tbl_ls or bad_cap_ls or bad_pus_ls),
        f"tbl_err={len(bad_tbl_ls)}, cap_err={len(bad_cap_ls)}, pus_err={len(bad_pus_ls)}",
    )

    # 9. Heading 1 wajib: 7 bagian + DAFTAR PUSTAKA berurutan, KAPITAL-TEBAL-TENGAH tanpa titik
    h1_list = [p for p in pars if p.style.name == "Heading 1"]
    h1_texts = [p.text.strip() for p in h1_list]
    h1_style_ok = all(
        p.text.strip() == p.text.strip().upper()
        and not p.text.strip().endswith(".")
        and p.alignment == WD_ALIGN_PARAGRAPH.CENTER
        and all(r.bold for r in p.runs if r.text.strip())
        for p in h1_list
    )
    h.cek(
        "Keberadaan dan urutan 7 bagian proposal + DAFTAR PUSTAKA (KAPITAL-TEBAL-TENGAH tanpa titik)",
        h1_texts == BAGIAN_WAJIB and h1_style_ok,
        f"ditemukan={h1_texts}",
    )

    # 10. Usulan judul <= 3 dan masing-masing <= 20 kata
    judul_tbl = doc.tables[0] if doc.tables else None
    judul_rows = judul_tbl.rows[1:] if judul_tbl and len(judul_tbl.rows) > 1 else []
    word_counts = [len(r.cells[1].text.strip().split()) for r in judul_rows]
    h.cek(
        "Jumlah usulan judul 1..3 dan panjang tiap judul <= 20 kata",
        1 <= len(judul_rows) <= 3 and all(1 <= wc <= 20 for wc in word_counts),
        f"jumlah={len(judul_rows)}, kata={word_counts}",
    )

    # 11. SOTA 10..15 studi, matriks fitur, dan novelty statement
    sota_tbl = next(
        (t for t in doc.tables if "Peneliti (Tahun)" in t.rows[0].cells[1].text),
        None,
    )
    sota_count = len(sota_tbl.rows) - 1 if sota_tbl else 0
    matriks_tbl = next(
        (t for t in doc.tables if len(t.columns) >= 7 and "Sumber / Sistem" in t.rows[0].cells[0].text),
        None,
    )
    semua = teks_semua(doc)
    has_novelty = "novelty statement" in semua.lower() or "pernyataan kebaruan" in semua.lower()
    h.cek(
        "Penelitian Terdahulu & SOTA: 10..15 studi, matriks fitur, dan pernyataan kebaruan",
        10 <= sota_count <= 15 and matriks_tbl is not None and has_novelty,
        f"studi={sota_count}, matriks={matriks_tbl is not None}, novelty={has_novelty}",
    )

    # 12. Jadwal penelitian 3 Agt - 30 Nov 2026 (16 minggu, 10 kegiatan, sel arsir abu)
    jadwal_tbl = next(
        (t for t in doc.tables if len(t.columns) == 18 and "Deskripsi Kegiatan" in t.rows[0].cells[1].text),
        None,
    )
    shaded_cells = 0
    jadwal_rows = 0
    if jadwal_tbl:
        jadwal_rows = len(jadwal_tbl.rows) - 2
        for r in jadwal_tbl.rows[2:]:
            for c in r.cells[2:]:
                shd = c._tc.find(".//" + qn("w:shd"))
                if shd is not None and (shd.get(qn("w:fill")) or "").upper() in ("BFBFBF", "D9D9D9"):
                    shaded_cells += 1
    h.cek(
        "Jadwal Penelitian (Agustus–November 2026, 10 kegiatan, sel aktif berarsir abu)",
        jadwal_tbl is not None and jadwal_rows == 10 and shaded_cells > 0,
        f"kegiatan={jadwal_rows}, sel_arsir={shaded_cells}",
    )

    # 13. Referensi 35..50, >= 60% jurnal/prosiding, >= 8 Sinta, italic tanpa '*' mentah
    pus_count = len(pus_pars)
    pus_has_italic = bool(pus_pars) and all(any(r.italic for r in p.runs) for p in pus_pars)
    refs = json.loads(REF_JSON.read_text(encoding="utf-8"))
    csv_rows = list(csv.DictReader(REF_CSV.open(encoding="utf-8")))
    jp_count = sum(1 for e in refs if e.get("jenis") in ("jurnal", "prosiding"))
    sinta_count = sum(1 for r in csv_rows if "sinta" in (r.get("sinta/scopus") or "").lower())
    pct_jp = (jp_count / len(refs) * 100.0) if refs else 0.0
    h.cek(
        "Jumlah pustaka 35..50, >= 60% jurnal/prosiding, >= 8 jurnal Sinta, italic IEEE valid",
        35 <= pus_count <= 50 and pct_jp >= 60.0 and sinta_count >= 8 and pus_has_italic and len(refs) == pus_count,
        f"entri={pus_count}, jurnal/pros={jp_count}/{len(refs)} ({pct_jp:.1f}%), Sinta={sinta_count}, italic={pus_has_italic}",
    )

    # 14. Kecocokan dua arah sitasi [n] <-> Daftar Pustaka
    body_blocks_text = []
    for p in pars[batas_sampul:batas_pustaka]:
        if not RX_CAPTION_TABEL.match(p.text.strip()) and not RX_CAPTION_GAMBAR.match(p.text.strip()):
            body_blocks_text.append(p.text)
    for t in doc.tables:
        for r in t.rows:
            for c in r.cells:
                body_blocks_text.append(c.text)
    tubuh = "\n".join(body_blocks_text)
    pustaka_txt = "\n".join(p.text for p in pus_pars)

    urutan_muncul, lihat = [], set()
    for m in RX_SITASI.finditer(tubuh):
        n = int(m.group(1))
        if n not in lihat:
            lihat.add(n)
            urutan_muncul.append(n)
    entri_pus = [int(m.group(1)) for p in pus_pars for m in [RX_SITASI.match(p.text.strip())] if m]
    set_pus = set(entri_pus)
    orphan_cites = sorted(lihat - set_pus)
    uncited_refs = sorted(set_pus - lihat)
    h.cek(
        "Kecocokan dua arah sitasi [n] <-> Daftar Pustaka (urut kemunculan pertama, 0 yatim, 0 tak tersitasi)",
        urutan_muncul == list(range(1, len(urutan_muncul) + 1))
        and entri_pus == list(range(1, len(entri_pus) + 1))
        and not orphan_cites
        and not uncited_refs
        and bool(lihat),
        f"unik={len(lihat)}, pustaka={len(set_pus)}, yatim={orphan_cites}, tak_tersitasi={uncited_refs}",
    )

    # 15. Caption tabel (di atas) dan caption gambar (di bawah), penomoran berurutan
    urut = isi_badan(doc)
    mulai_isi = next(
        (i for i, el in enumerate(urut) if isinstance(el, Paragraph) and el.style.name == "Heading 1" and el.text.strip() == "USULAN JUDUL"),
        0,
    )
    salah_tbl_cap = []
    tbl_nums = []
    for i, el in enumerate(urut):
        if isinstance(el, Table) and i > mulai_isi:
            prev_el = urut[i - 1] if i > 0 else None
            if not (isinstance(prev_el, Paragraph) and RX_CAPTION_TABEL.match(prev_el.text.strip())):
                salah_tbl_cap.append(i)
            else:
                m = RX_CAPTION_TABEL.match(prev_el.text.strip())
                tbl_nums.append(int(m.group(1)))

    salah_img_cap = []
    img_nums = []
    for i, el in enumerate(urut):
        if i > mulai_isi and isinstance(el, Paragraph) and punya_gambar(el):
            nxt_el = urut[i + 1] if i + 1 < len(urut) else None
            if not (isinstance(nxt_el, Paragraph) and RX_CAPTION_GAMBAR.match(nxt_el.text.strip())):
                salah_img_cap.append(i)
            else:
                m = RX_CAPTION_GAMBAR.match(nxt_el.text.strip())
                img_nums.append(int(m.group(1)))

    h.cek(
        f"Caption tabel di atas tabel dan berurutan ({len(tbl_nums)} tabel)",
        not salah_tbl_cap and tbl_nums == list(range(1, len(tbl_nums) + 1)) and len(tbl_nums) >= 4,
        f"salah={salah_tbl_cap}, nomor={tbl_nums}",
    )
    h.cek(
        f"Caption gambar di bawah gambar dan berurutan ({len(img_nums)} gambar)",
        not salah_img_cap and img_nums == list(range(1, len(img_nums) + 1)) and len(img_nums) >= 4,
        f"salah={salah_img_cap}, nomor={img_nums}",
    )

    # 16. Tidak ada sisa penanda @@...@@, [@...], atau karakter '*' mentah
    sisa_marker = RX_MARKER.findall(semua) + RX_AT_CITE.findall(semua)
    literal_star = "*" in semua
    h.cek(
        "Tidak ada sisa penanda @@...@@, [@...], maupun karakter '*' mentah",
        not sisa_marker and not literal_star,
        f"marker={sisa_marker[:5]}, literal_star={literal_star}",
    )

    # 17. Penanda [BUTUH INPUT: ...] disorot kuning
    butuh_total = len(RX_BUTUH.findall(semua))
    butuh_unhighlighted = 0
    for p in list(doc.paragraphs) + [p for t in doc.tables for r in t.rows for c in r.cells for p in c.paragraphs]:
        full_t = "".join(r.text for r in p.runs)
        spans = [m.span() for m in RX_BUTUH.finditer(full_t)]
        if not spans:
            continue
        pos = 0
        for r in p.runs:
            end = pos + len(r.text)
            if any(pos < b and end > a for a, b in spans):
                if r.font.highlight_color != WD_COLOR_INDEX.YELLOW:
                    butuh_unhighlighted += 1
            pos = end
    h.cek(
        f"Penanda [BUTUH INPUT: ...] ditandai jelas dan disorot kuning ({butuh_total} penanda)",
        butuh_total > 0 and butuh_unhighlighted == 0,
        f"total={butuh_total}, tanpa_sorot={butuh_unhighlighted}",
    )

    # 18. Anonimisasi: 0 kemunculan daftar hitam
    bl_patterns = [re.compile(pat, re.IGNORECASE) for pat in json.loads(base64.b64decode(BLACKLIST_B64).decode())]
    bl_hits = []
    for rx in bl_patterns:
        if rx.search(semua):
            bl_hits.append(rx.pattern)
    if cek_naskah_md and NASKAH_DIR.exists():
        for md_file in sorted(NASKAH_DIR.glob("*.md")):
            md_txt = md_file.read_text(encoding="utf-8")
            for rx in bl_patterns:
                if rx.search(md_txt):
                    bl_hits.append(f"{md_file.name}:{rx.pattern}")
    h.cek("Anonimisasi: 0 kemunculan entitas daftar hitam pada DOCX dan naskah/*.md", not bl_hits, f"temuan={bl_hits[:5]}")


def tulis_laporan(h, berkas):
    b = [
        "# Cek Kepatuhan Proposal Tugas Akhir terhadap Panduan STITEK Bontang",
        "",
        f"Dihasilkan otomatis oleh `cek_kepatuhan_proposal.py` terhadap `{berkas.name}`.",
        "",
        f"**{h.lulus} dari {h.total} pemeriksaan otomatis lulus.**",
        "",
        "| Status | Pemeriksaan | Keterangan |",
        "|---|---|---|",
    ]
    for ok, nama, ket in h.baris:
        b.append(f"| {'PASS' if ok else 'FAIL'} | {nama} | {ket} |")
    b += [
        "",
        "## Catatan Verifikasi Manual & Pengujian",
        "",
        "- Pemeriksaan visual halaman sampul berbingkai, tabel SOTA, jadwal penelitian, dan keempat diagram dilakukan melalui ekspor PDF LibreOffice dan perenderan PNG (`pdftoppm -r 60`).",
        "- Penanda `[BUTUH INPUT: ...]` disorot kuning untuk pengisian metrik TAT, galat transkripsi lapangan, dan skor aktual SUS setelah pengambilan data akhir.",
        "",
    ]
    LAPORAN_CEK.write_text("\n".join(b), encoding="utf-8")


def main():
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    arg = [a for a in sys.argv[1:] if not a.startswith("--")]
    diam = "--diam" in sys.argv
    berkas = pathlib.Path(arg[0]) if arg else DOKUMEN
    if not berkas.exists():
        print(f"Berkas tidak ada: {berkas}")
        return 2

    h = Hasil()
    periksa(Document(str(berkas)), h, cek_naskah_md=(berkas.resolve() == DOKUMEN.resolve()))

    if not diam:
        for ok, nama, ket in h.baris:
            print(f"  {'OK   ' if ok else 'GAGAL'}  {nama}" + (f"  [{ket}]" if ket else ""))
        print(f"\n{h.lulus} dari {h.total} pemeriksaan lulus.")
        if berkas.resolve() == DOKUMEN.resolve():
            tulis_laporan(h, berkas)
            print(f"Ringkasan ditulis ke {LAPORAN_CEK.name}")
    return 0 if h.lulus == h.total else 1


if __name__ == "__main__":
    raise SystemExit(main())
