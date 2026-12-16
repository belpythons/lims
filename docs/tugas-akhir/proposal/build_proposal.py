# -*- coding: utf-8 -*-
"""Pembangun `Proposal_TA_Belva_202312066.docx` dari `naskah/*.md` dan `referensi/terverifikasi.json`.

Menghasilkan dokumen Word sesuai format Proposal Tugas Akhir STITEK Bontang:
- Kertas A4 (21,0 x 29,7 cm), margin atas 4 cm, kiri 4 cm, bawah 3 cm, kanan 3 cm
- Halaman Sampul Lampiran-1 berbingkai tanpa nomor halaman
- Bagian awal tiap section bernomor di bawah-tengah (1,5 cm); halaman lanjutan di kanan-atas (1,5 cm)
- Daftar Pustaka bernomor di bawah-tengah (1,5 cm) pada seluruh halamannya, spasi 1,0, gaya IEEE
- Paragraf isi Times New Roman 12 pt, rata kiri-kanan (JUSTIFY), spasi 2,0, indentasi 1,0 cm
- Tabel, caption tabel (atas), caption gambar (bawah), dan Daftar Pustaka berspasi 1,0
"""

import json
import pathlib
import re
import sys

from PIL import Image
from docx import Document
from docx.enum.section import WD_SECTION_START
from docx.enum.table import WD_ALIGN_VERTICAL, WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_COLOR_INDEX
from docx.oxml import OxmlElement, parse_xml
from docx.oxml.ns import nsdecls, qn
from docx.shared import Cm, Pt, RGBColor

HERE = pathlib.Path(__file__).parent
NASKAH_DIR = HERE / "naskah"
GAMBAR_DIR = HERE / "gambar"
REFERENSI_FILE = HERE.parent / "referensi" / "terverifikasi.json"
KELUARAN = HERE / "Proposal_TA_Belva_202312066.docx"

BERKAS_NASKAH = [
    "00-judul",
    "01-latar-belakang",
    "02-tujuan",
    "03-tinjauan-literatur",
    "04-sota",
    "05-lokasi",
    "06-jadwal",
]

NAMA_MAHASISWA = "Belva Pranama Sriwibowo"
NIM_MAHASISWA = "202312066"
TAHUN = "2026"

# Pola sitasi tunggal [@kunci] maupun majemuk [@k1; @k2]
RX_CITE_GROUP = re.compile(r"\[(@[A-Za-z0-9_.:/-]+(?:\s*;\s*@[A-Za-z0-9_.:/-]+)*)\]")
RX_CITE_KEY = re.compile(r"@([A-Za-z0-9_.:/-]+)")
RX_GAMBAR = re.compile(r"^!\[\]\(gambar/([^)#]+)(?:#([0-9.]+))?\)$")
RX_CAPTION_TABEL = re.compile(r"^Tabel\s+\d+\.\s")
RX_CAPTION_GAMBAR = re.compile(r"^Gambar\s+\d+\.\s")
RX_NUM_LIST = re.compile(r"^(\d+)\.\s+(.+)$")
RX_BUTUH = re.compile(r"\[BUTUH INPUT:[^\]]*\]")

# Pola token inline: [BUTUH INPUT: ...], ***...***, **...**, *...*, `...`
RX_INLINE = re.compile(
    r"(\[BUTUH INPUT:[^\]]*\]|\*\*\*[^*]+\*\*\*|\*\*[^*]+\*\*|\*[^*\n]+\*|`[^`\n]+`)"
)


def set_run_font(run, name="Times New Roman", size_pt=12, bold=None, italic=None, color=None):
    run.font.name = name
    run.font.size = Pt(size_pt)
    if bold is not None:
        run.bold = bold
    if italic is not None:
        run.italic = italic
    if color is not None:
        run.font.color.rgb = color
    rPr = run._r.get_or_add_rPr()
    rFonts = rPr.find(qn("w:rFonts"))
    if rFonts is None:
        rFonts = OxmlElement("w:rFonts")
        rPr.insert(0, rFonts)
    for attr in ("ascii", "hAnsi", "cs", "eastAsia"):
        rFonts.set(qn(f"w:{attr}"), name)


def add_inline_runs(p, text, size_pt=12, base_bold=False, base_italic=False, code_italic=False):
    pos = 0
    for m in RX_INLINE.finditer(text):
        if m.start() > pos:
            r = p.add_run(text[pos:m.start()])
            set_run_font(r, size_pt=size_pt, bold=base_bold or None, italic=base_italic or None, color=RGBColor(0, 0, 0))
        tok = m.group(0)
        if tok.startswith("[BUTUH INPUT:"):
            r = p.add_run(tok)
            set_run_font(r, size_pt=size_pt, bold=base_bold or None, italic=base_italic or None, color=RGBColor(0, 0, 0))
            r.font.highlight_color = WD_COLOR_INDEX.YELLOW
        elif tok.startswith("***") and tok.endswith("***"):
            r = p.add_run(tok[3:-3])
            set_run_font(r, size_pt=size_pt, bold=True, italic=True, color=RGBColor(0, 0, 0))
        elif tok.startswith("**") and tok.endswith("**"):
            inner = tok[2:-2]
            # Handle nested *italic* inside **bold** if any
            if "*" in inner:
                add_inline_runs(p, inner, size_pt=size_pt, base_bold=True, base_italic=base_italic, code_italic=code_italic)
            else:
                r = p.add_run(inner)
                set_run_font(r, size_pt=size_pt, bold=True, italic=base_italic or None, color=RGBColor(0, 0, 0))
        elif tok.startswith("*") and tok.endswith("*"):
            r = p.add_run(tok[1:-1])
            set_run_font(r, size_pt=size_pt, bold=base_bold or None, italic=True, color=RGBColor(0, 0, 0))
        elif tok.startswith("`") and tok.endswith("`"):
            inner = tok[1:-1]
            r = p.add_run(inner)
            set_run_font(r, size_pt=size_pt, bold=base_bold or None, italic=(base_italic or code_italic) or None, color=RGBColor(0, 0, 0))
            if inner.startswith("[BUTUH INPUT:"):
                r.font.highlight_color = WD_COLOR_INDEX.YELLOW
        pos = m.end()
    if pos < len(text):
        r = p.add_run(text[pos:])
        set_run_font(r, size_pt=size_pt, bold=base_bold or None, italic=base_italic or None, color=RGBColor(0, 0, 0))


def add_page_field(paragraph):
    r = paragraph.add_run()
    set_run_font(r, size_pt=12, color=RGBColor(0, 0, 0))
    for tag, atrib, teks in (
        ("w:fldChar", {qn("w:fldCharType"): "begin"}, None),
        ("w:instrText", {qn("xml:space"): "preserve"}, " PAGE "),
        ("w:fldChar", {qn("w:fldCharType"): "separate"}, None),
        ("w:t", {}, "1"),
        ("w:fldChar", {qn("w:fldCharType"): "end"}, None),
    ):
        el = OxmlElement(tag)
        for k, v in atrib.items():
            el.set(k, v)
        if teks is not None:
            el.text = teks
        r._r.append(el)


def clear_hf(hf):
    hf.is_linked_to_previous = False
    for p in list(hf.paragraphs):
        for r in list(p.runs):
            r._r.getparent().remove(r._r)
        p.text = ""
    while len(hf.paragraphs) > 1:
        p = hf.paragraphs[-1]
        p._p.getparent().remove(p._p)


def configure_section_geometry(sec, is_cover=False, is_pustaka=False, start_at_one=False):
    sec.page_width = Cm(21.0)
    sec.page_height = Cm(29.7)
    sec.top_margin = Cm(4.0)
    sec.left_margin = Cm(4.0)
    sec.bottom_margin = Cm(3.0)
    sec.right_margin = Cm(3.0)
    sec.header_distance = Cm(1.5)
    sec.footer_distance = Cm(1.5)

    sectPr = sec._sectPr
    for old_bdr in sectPr.findall(qn("w:pgBorders")):
        sectPr.remove(old_bdr)
    for old_num in sectPr.findall(qn("w:pgNumType")):
        sectPr.remove(old_num)

    if is_cover:
        sec.different_first_page_header_footer = True
        for hf in (sec.header, sec.footer, sec.first_page_header, sec.first_page_footer):
            clear_hf(hf)
        pgBorders = parse_xml(
            f'<w:pgBorders {nsdecls("w")} w:offsetFrom="text">'
            '<w:top w:val="single" w:sz="12" w:space="24" w:color="000000"/>'
            '<w:left w:val="single" w:sz="12" w:space="24" w:color="000000"/>'
            '<w:bottom w:val="single" w:sz="12" w:space="24" w:color="000000"/>'
            '<w:right w:val="single" w:sz="12" w:space="24" w:color="000000"/>'
            "</w:pgBorders>"
        )
        sectPr.append(pgBorders)
        return

    pgNum = OxmlElement("w:pgNumType")
    pgNum.set(qn("w:fmt"), "decimal")
    if start_at_one:
        pgNum.set(qn("w:start"), "1")
    sectPr.append(pgNum)

    if is_pustaka:
        sec.different_first_page_header_footer = False
        clear_hf(sec.header)
        clear_hf(sec.footer)
        clear_hf(sec.first_page_header)
        clear_hf(sec.first_page_footer)
        pf = sec.footer.paragraphs[0]
        pf.alignment = WD_ALIGN_PARAGRAPH.CENTER
        pf.paragraph_format.first_line_indent = Cm(0)
        add_page_field(pf)
    else:
        sec.different_first_page_header_footer = True
        clear_hf(sec.header)
        clear_hf(sec.footer)
        clear_hf(sec.first_page_header)
        clear_hf(sec.first_page_footer)

        p_first = sec.first_page_footer.paragraphs[0]
        p_first.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p_first.paragraph_format.first_line_indent = Cm(0)
        add_page_field(p_first)

        p_hdr = sec.header.paragraphs[0]
        p_hdr.alignment = WD_ALIGN_PARAGRAPH.RIGHT
        p_hdr.paragraph_format.first_line_indent = Cm(0)
        add_page_field(p_hdr)


def build_cover(doc):
    def cpar(teks="", size_pt=14, bold=True, space_after=0, space_before=0):
        p = doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        f = p.paragraph_format
        f.first_line_indent = Cm(0)
        f.line_spacing = 1.15
        f.space_before = Pt(space_before)
        f.space_after = Pt(space_after)
        if teks:
            add_inline_runs(p, teks, size_pt=size_pt, base_bold=bold)
        return p

    cpar("Proposal Penelitian", size_pt=14, bold=True, space_before=6, space_after=10)
    cpar("USULAN JUDUL TUGAS AKHIR", size_pt=14, bold=True, space_after=26)
    cpar(
        "Integrasi Otomatis Data Kromatografi Gas pada *Laboratory Information Management System* "
        "Modular Skala CV hingga *Enterprise* untuk Menekan Kesalahan Transkripsi",
        size_pt=13,
        bold=True,
        space_after=30,
    )

    p_logo = cpar("", space_after=30)
    logo_path = GAMBAR_DIR / "logo-stitek.png"
    if logo_path.exists():
        p_logo.add_run().add_picture(str(logo_path), width=Cm(4.5))
    else:
        add_inline_runs(p_logo, "[BUTUH INPUT: LOGO STITEK]", size_pt=12, base_bold=True)

    cpar("Disusun Oleh:", size_pt=12, bold=True, space_after=6)
    cpar(NAMA_MAHASISWA, size_pt=12, bold=True, space_after=2)
    cpar(NIM_MAHASISWA, size_pt=12, bold=True, space_after=46)

    cpar("PROGRAM STUDI TEKNIK INFORMATIKA", size_pt=14, bold=True, space_after=2)
    cpar("SEKOLAH TINGGI TEKNOLOGI BONTANG", size_pt=14, bold=True, space_after=2)
    cpar(TAHUN, size_pt=14, bold=True, space_after=0)


def parse_citations_and_load_refs():
    refs_list = json.loads(REFERENSI_FILE.read_text(encoding="utf-8"))
    refs_by_key = {e["key"]: e for e in refs_list}

    teks_raw = {name: (NASKAH_DIR / f"{name}.md").read_text(encoding="utf-8") for name in BERKAS_NASKAH}

    nomor = {}
    urutan = []
    for name in BERKAS_NASKAH:
        for m in RX_CITE_GROUP.finditer(teks_raw[name]):
            for km in RX_CITE_KEY.finditer(m.group(1)):
                k = km.group(1)
                if k not in refs_by_key:
                    raise KeyError(f"Kunci sitasi '{k}' pada {name}.md tidak ditemukan di terverifikasi.json")
                if k not in nomor:
                    nomor[k] = len(nomor) + 1
                    urutan.append(k)

    teks_numbered = {}
    for name, content in teks_raw.items():
        def repl(m):
            keys = RX_CITE_KEY.findall(m.group(1))
            return ", ".join(f"[{nomor[k]}]" for k in keys)

        teks_numbered[name] = RX_CITE_GROUP.sub(repl, content)

    return teks_numbered, urutan, refs_by_key, nomor


def set_cell_shading(cell, fill_hex):
    tcPr = cell._tc.get_or_add_tcPr()
    for old in tcPr.findall(qn("w:shd")):
        tcPr.remove(old)
    shd = OxmlElement("w:shd")
    shd.set(qn("w:val"), "clear")
    shd.set(qn("w:color"), "auto")
    shd.set(qn("w:fill"), fill_hex)
    tcPr.append(shd)


def set_cell_margins(cell, top=55, bottom=55, left=75, right=75):
    tcPr = cell._tc.get_or_add_tcPr()
    for old in tcPr.findall(qn("w:tcMar")):
        tcPr.remove(old)
    tcMar = OxmlElement("w:tcMar")
    for side, val in (("top", top), ("bottom", bottom), ("left", left), ("right", right)):
        node = OxmlElement(f"w:{side}")
        node.set(qn("w:w"), str(val))
        node.set(qn("w:type"), "dxa")
        tcMar.append(node)
    tcPr.append(tcMar)


def style_table_borders(tbl):
    tblPr = tbl._tbl.tblPr
    for old in tblPr.findall(qn("w:tblBorders")):
        tblPr.remove(old)
    bdr = OxmlElement("w:tblBorders")
    for side in ("top", "left", "bottom", "right", "insideH", "insideV"):
        el = OxmlElement(f"w:{side}")
        el.set(qn("w:val"), "single")
        el.set(qn("w:sz"), "4")
        el.set(qn("w:space"), "0")
        el.set(qn("w:color"), "000000")
        bdr.append(el)
    tblPr.append(bdr)


def parse_md_table(lines):
    rows = []
    for ln in lines:
        s = ln.strip()
        if not s.startswith("|"):
            continue
        cells = [c.strip() for c in s.strip("|").split("|")]
        if all(re.fullmatch(r":?-{2,}:?", c.replace(" ", "")) for c in cells):
            continue
        rows.append(cells)
    return rows


def choose_table_spec(rows):
    ncols = len(rows[0])
    header_joined = " ".join(rows[0]).lower()
    if ncols == 4 and "usulan judul" in header_joined:
        return [2.15, 5.05, 1.75, 5.05], 10.5, {0, 2}, False
    if ncols == 7 and "peneliti" in header_joined:
        return [0.65, 1.95, 2.40, 2.05, 2.15, 2.30, 2.50], 9.0, {0}, False
    if ncols == 8 and "sumber / sistem" in header_joined:
        return [2.85, 1.50, 1.65, 1.50, 1.75, 1.65, 1.50, 1.60], 8.5, {1, 2, 3, 4, 5, 6, 7}, False
    if ncols == 18 and "deskripsi kegiatan" in header_joined:
        return [0.75, 5.25] + [0.5] * 16, 9.5, set(range(18)) - {1}, True
    w = 14.0 / ncols
    return [w] * ncols, 10.5, {0}, False


def add_markdown_table(doc, lines):
    rows = parse_md_table(lines)
    if not rows:
        return
    ncols = len(rows[0])
    widths_cm, font_pt, center_cols, is_jadwal = choose_table_spec(rows)

    tbl = doc.add_table(rows=len(rows), cols=ncols)
    tbl.alignment = WD_TABLE_ALIGNMENT.CENTER
    tbl.autofit = False
    style_table_borders(tbl)

    # Set fixed layout so LibreOffice respects exact column widths
    tblLayout = OxmlElement("w:tblLayout")
    tblLayout.set(qn("w:type"), "fixed")
    tbl._tbl.tblPr.append(tblLayout)

    for j, w_cm in enumerate(widths_cm):
        tbl.columns[j].width = Cm(w_cm)

    header_row_count = 2 if is_jadwal else 1

    for i, rdata in enumerate(rows):
        row = tbl.rows[i]
        trPr = row._tr.get_or_add_trPr()
        trPr.append(OxmlElement("w:cantSplit"))
        if i < header_row_count:
            trPr.append(OxmlElement("w:tblHeader"))

        for j in range(ncols):
            val = rdata[j] if j < len(rdata) else ""
            cell = row.cells[j]
            cell.width = Cm(widths_cm[j])
            cell.vertical_alignment = WD_ALIGN_VERTICAL.CENTER
            if is_jadwal:
                set_cell_margins(cell, top=40, bottom=40, left=30 if j >= 2 else 60, right=30 if j >= 2 else 60)
            else:
                set_cell_margins(cell, top=50, bottom=50, left=65, right=65)

            p = cell.paragraphs[0]
            p.style = doc.styles["Normal"]
            p.paragraph_format.first_line_indent = Cm(0)
            p.paragraph_format.line_spacing = 1.0
            p.paragraph_format.space_before = Pt(0)
            p.paragraph_format.space_after = Pt(0)

            is_hdr = i < header_row_count
            if is_hdr:
                set_cell_shading(cell, "D9E2F3")
                p.alignment = WD_ALIGN_PARAGRAPH.CENTER
                add_inline_runs(p, val, size_pt=font_pt, base_bold=True)
            elif is_jadwal and j >= 2 and val.strip() == "#":
                set_cell_shading(cell, "BFBFBF")
                p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            else:
                p.alignment = WD_ALIGN_PARAGRAPH.CENTER if j in center_cols else WD_ALIGN_PARAGRAPH.LEFT
                add_inline_runs(p, val, size_pt=font_pt, base_bold=False)

    if is_jadwal and len(rows) >= 2:
        # Merge "No" (col 0) & "Deskripsi Kegiatan" (col 1) vertically across rows 0..1
        tbl.cell(0, 0).merge(tbl.cell(1, 0))
        tbl.cell(0, 1).merge(tbl.cell(1, 1))
        # Merge month headers horizontally across 4 weeks each
        for start_col in (2, 6, 10, 14):
            c = tbl.cell(0, start_col).merge(tbl.cell(0, start_col + 3))
            c.paragraphs[0].alignment = WD_ALIGN_PARAGRAPH.CENTER
            # Remove extra empty paragraphs created by horizontal merge
            while len(c.paragraphs) > 1:
                p_extra = c.paragraphs[-1]
                p_extra._p.getparent().remove(p_extra._p)
        for col_idx in (0, 1):
            c = tbl.cell(0, col_idx)
            while len(c.paragraphs) > 1:
                p_extra = c.paragraphs[-1]
                p_extra._p.getparent().remove(p_extra._p)

    # Spasi sesudah tabel (1 baris kosong / jarak rapi sebelum paragraf atau keterangan)
    p_sp = doc.add_paragraph()
    p_sp.paragraph_format.first_line_indent = Cm(0)
    p_sp.paragraph_format.line_spacing = 1.0
    p_sp.paragraph_format.space_before = Pt(0)
    p_sp.paragraph_format.space_after = Pt(6)


def add_image_block(doc, spec_name, width_opt):
    img_path = GAMBAR_DIR / spec_name
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.first_line_indent = Cm(0)
    p.paragraph_format.line_spacing = 1.0
    p.paragraph_format.space_before = Pt(12)
    p.paragraph_format.space_after = Pt(4)
    p.paragraph_format.keep_with_next = True

    if not img_path.exists():
        add_inline_runs(p, f"[BUTUH INPUT: gambar {spec_name} tidak ditemukan]", size_pt=12)
        return

    w_px, h_px = Image.open(img_path).size
    target_w = float(width_opt) if width_opt else 14.0
    max_h = 18.5
    if target_w * (h_px / w_px) > max_h:
        target_w = max_h * (w_px / h_px)
    p.add_run().add_picture(str(img_path), width=Cm(target_w))


def render_markdown_section(doc, md_text):
    lines = md_text.splitlines()
    i = 0
    n = len(lines)
    while i < n:
        ln = lines[i].rstrip()
        s = ln.strip()

        if not s:
            i += 1
            continue

        if s in ("@@SAMPUL@@", "@@HALAMAN_BARU@@"):
            i += 1
            continue

        # Table block
        if s.startswith("|"):
            tlines = []
            while i < n and lines[i].strip().startswith("|"):
                tlines.append(lines[i])
                i += 1
            add_markdown_table(doc, tlines)
            continue

        # Heading 1 (# ...)
        if s.startswith("# "):
            title = s[2:].strip().rstrip(".")
            p = doc.add_paragraph(style="Heading 1")
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            p.paragraph_format.first_line_indent = Cm(0)
            p.paragraph_format.line_spacing = 2.0
            p.paragraph_format.space_before = Pt(0)
            p.paragraph_format.space_after = Pt(12)
            p.paragraph_format.keep_with_next = True
            add_inline_runs(p, title, size_pt=12, base_bold=True)
            i += 1
            continue

        # Heading 2 (## ...)
        if s.startswith("## "):
            title = s[3:].strip().rstrip(".")
            p = doc.add_paragraph(style="Heading 2")
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            p.paragraph_format.first_line_indent = Cm(0)
            p.paragraph_format.line_spacing = 2.0
            p.paragraph_format.space_before = Pt(10)
            p.paragraph_format.space_after = Pt(6)
            p.paragraph_format.keep_with_next = True
            add_inline_runs(p, title, size_pt=12, base_bold=True)
            i += 1
            continue

        # Heading 3 (### ...)
        if s.startswith("### "):
            title = s[4:].strip().rstrip(".")
            p = doc.add_paragraph(style="Heading 3")
            p.alignment = WD_ALIGN_PARAGRAPH.LEFT
            p.paragraph_format.first_line_indent = Cm(0)
            p.paragraph_format.line_spacing = 2.0
            p.paragraph_format.space_before = Pt(6)
            p.paragraph_format.space_after = Pt(0)
            p.paragraph_format.keep_with_next = True
            add_inline_runs(p, title, size_pt=12, base_bold=True)
            i += 1
            continue

        # Image (![](gambar/...))
        m_img = RX_GAMBAR.match(s)
        if m_img:
            add_image_block(doc, m_img.group(1), m_img.group(2))
            i += 1
            continue

        # Table caption
        if RX_CAPTION_TABEL.match(s):
            p = doc.add_paragraph()
            p.style = doc.styles["Normal"]
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            p.paragraph_format.first_line_indent = Cm(0)
            p.paragraph_format.line_spacing = 1.0
            p.paragraph_format.space_before = Pt(10)
            p.paragraph_format.space_after = Pt(4)
            p.paragraph_format.keep_with_next = True
            add_inline_runs(p, s, size_pt=12, base_bold=False)
            i += 1
            continue

        # Figure caption
        if RX_CAPTION_GAMBAR.match(s):
            p = doc.add_paragraph()
            p.style = doc.styles["Normal"]
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER
            p.paragraph_format.first_line_indent = Cm(0)
            p.paragraph_format.line_spacing = 1.0
            p.paragraph_format.space_before = Pt(2)
            p.paragraph_format.space_after = Pt(12)
            add_inline_runs(p, s, size_pt=12, base_bold=False)
            i += 1
            continue

        # Keterangan tabel (pada Jadwal Penelitian)
        if s.startswith("Keterangan:"):
            p = doc.add_paragraph()
            p.style = doc.styles["Normal"]
            p.alignment = WD_ALIGN_PARAGRAPH.LEFT
            p.paragraph_format.first_line_indent = Cm(0)
            p.paragraph_format.line_spacing = 1.0
            p.paragraph_format.space_before = Pt(2)
            p.paragraph_format.space_after = Pt(6)
            add_inline_runs(p, s, size_pt=11, base_bold=False)
            i += 1
            continue

        # Numbered list item
        m_num = RX_NUM_LIST.match(s)
        if m_num:
            p = doc.add_paragraph()
            p.style = doc.styles["Normal"]
            p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
            p.paragraph_format.left_indent = Cm(1.5)
            p.paragraph_format.first_line_indent = Cm(-0.5)
            p.paragraph_format.line_spacing = 2.0
            p.paragraph_format.space_before = Pt(0)
            p.paragraph_format.space_after = Pt(0)
            add_inline_runs(p, f"{m_num.group(1)}.\t{m_num.group(2)}", size_pt=12, base_bold=False)
            i += 1
            continue

        # Normal body paragraph (collect wrapped lines until blank/structural line)
        buf = [s]
        i += 1
        while i < n:
            nxt = lines[i].strip()
            if (
                not nxt
                or nxt.startswith("#")
                or nxt.startswith("|")
                or nxt.startswith("![")
                or RX_CAPTION_TABEL.match(nxt)
                or RX_CAPTION_GAMBAR.match(nxt)
                or RX_NUM_LIST.match(nxt)
                or nxt in ("@@SAMPUL@@", "@@HALAMAN_BARU@@")
            ):
                break
            buf.append(nxt)
            i += 1
        para_text = " ".join(buf)
        p = doc.add_paragraph()
        p.style = doc.styles["Normal"]
        p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
        p.paragraph_format.first_line_indent = Cm(1.0)
        p.paragraph_format.line_spacing = 2.0
        p.paragraph_format.space_before = Pt(0)
        p.paragraph_format.space_after = Pt(0)
        add_inline_runs(p, para_text, size_pt=12, base_bold=False)


def build_daftar_pustaka(doc, urutan, refs_by_key, nomor):
    p_hdr = doc.add_paragraph(style="Heading 1")
    p_hdr.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_hdr.paragraph_format.first_line_indent = Cm(0)
    p_hdr.paragraph_format.line_spacing = 2.0
    p_hdr.paragraph_format.space_before = Pt(0)
    p_hdr.paragraph_format.space_after = Pt(12)
    p_hdr.paragraph_format.keep_with_next = True
    add_inline_runs(p_hdr, "DAFTAR PUSTAKA", size_pt=12, base_bold=True)

    for k in urutan:
        idx = nomor[k]
        ieee_str = refs_by_key[k]["ieee"]
        p = doc.add_paragraph()
        p.style = doc.styles["Normal"]
        p.alignment = WD_ALIGN_PARAGRAPH.LEFT
        p.paragraph_format.left_indent = Cm(1.0)
        p.paragraph_format.first_line_indent = Cm(-1.0)
        p.paragraph_format.line_spacing = 1.0
        p.paragraph_format.space_before = Pt(0)
        p.paragraph_format.space_after = Pt(6)
        add_inline_runs(p, f"[{idx}]\t{ieee_str}", size_pt=12, base_bold=False)


def init_styles(doc):
    normal = doc.styles["Normal"]
    normal.font.name = "Times New Roman"
    normal.font.size = Pt(12)
    normal.font.color.rgb = RGBColor(0, 0, 0)
    normal.paragraph_format.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    normal.paragraph_format.line_spacing = 2.0
    normal.paragraph_format.first_line_indent = Cm(1.0)
    normal.paragraph_format.space_before = Pt(0)
    normal.paragraph_format.space_after = Pt(0)
    rPr = normal.element.get_or_add_rPr()
    rFonts = rPr.find(qn("w:rFonts"))
    if rFonts is None:
        rFonts = OxmlElement("w:rFonts")
        rPr.insert(0, rFonts)
    for attr in ("ascii", "hAnsi", "cs", "eastAsia"):
        rFonts.set(qn(f"w:{attr}"), "Times New Roman")

    for hname in ("Heading 1", "Heading 2", "Heading 3"):
        h = doc.styles[hname]
        h.base_style = normal
        h.font.name = "Times New Roman"
        h.font.size = Pt(12)
        h.font.bold = True
        h.font.color.rgb = RGBColor(0, 0, 0)
        hrPr = h.element.get_or_add_rPr()
        hrFonts = hrPr.find(qn("w:rFonts"))
        if hrFonts is None:
            hrFonts = OxmlElement("w:rFonts")
            hrPr.insert(0, hrFonts)
        for attr in ("ascii", "hAnsi", "cs", "eastAsia"):
            hrFonts.set(qn(f"w:{attr}"), "Times New Roman")


def main():
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    teks_numbered, urutan, refs_by_key, nomor = parse_citations_and_load_refs()

    doc = Document()
    init_styles(doc)

    # Section 0: Cover (Halaman Sampul)
    configure_section_geometry(doc.sections[0], is_cover=True)
    build_cover(doc)

    # Section 1: USULAN JUDUL (bagian setelah @@HALAMAN_BARU@@ pada 00-judul.md)
    judul_parts = teks_numbered["00-judul"].split("@@HALAMAN_BARU@@", 1)
    usulan_md = judul_parts[1] if len(judul_parts) > 1 else teks_numbered["00-judul"]
    sec1 = doc.add_section(WD_SECTION_START.NEW_PAGE)
    configure_section_geometry(sec1, start_at_one=True)
    render_markdown_section(doc, usulan_md)

    # Sections 2..7: 01-latar-belakang .. 06-jadwal
    for name in BERKAS_NASKAH[1:]:
        sec = doc.add_section(WD_SECTION_START.NEW_PAGE)
        configure_section_geometry(sec)
        render_markdown_section(doc, teks_numbered[name])

    # Section 8: DAFTAR PUSTAKA
    sec_pus = doc.add_section(WD_SECTION_START.NEW_PAGE)
    configure_section_geometry(sec_pus, is_pustaka=True)
    build_daftar_pustaka(doc, urutan, refs_by_key, nomor)

    doc.save(str(KELUARAN))
    print(f"Tersimpan: {KELUARAN.name} ({len(doc.sections)} section, {len(urutan)} sitasi IEEE)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
