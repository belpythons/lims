import copy
import os
import re
from pathlib import Path
from pptx import Presentation
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN
from pptx.util import Inches, Pt

R_NS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
P_NS = "http://schemas.openxmlformats.org/presentationml/2006/main"
A_NS = "http://schemas.openxmlformats.org/drawingml/2006/main"

ROOT_DIR = Path(__file__).resolve().parents[3]
TEMPLATE_PATH = ROOT_DIR / "Beige Orange and Black Modern Enterprise Business Pitch Deck Presentation.pptx"
OUT_DIR = Path(__file__).resolve().parent
OUT_PPTX = OUT_DIR / "Pitch_Deck_LIMS_Belva.pptx"
NASKAH_PATH = OUT_DIR / "naskah-pitch-20-menit.md"

COLOR_BLACK = RGBColor(0x00, 0x00, 0x00)
COLOR_GRAY = RGBColor(0x55, 0x55, 0x55)
COLOR_BEIGE = RGBColor(0xF5, 0xF2, 0xE7)
COLOR_ORANGE = RGBColor(0xFA, 0xA8, 0x24)


def remap_rids(element, rid_map):
    for el in element.iter():
        for attr_name in list(el.attrib.keys()):
            if attr_name.startswith(f"{{{R_NS}}}"):
                old_rid = el.attrib[attr_name]
                if old_rid in rid_map:
                    el.attrib[attr_name] = rid_map[old_rid]


def duplicate_slide(prs, src_slide):
    dst_slide = prs.slides.add_slide(src_slide.slide_layout)
    spTree = dst_slide.shapes._spTree
    for el in list(spTree):
        tag = el.tag.split("}")[-1]
        if tag not in ("nvGrpSpPr", "grpSpPr"):
            spTree.remove(el)

    rid_map = {}
    for rel in src_slide.part.rels.values():
        if rel.reltype.endswith("/slideLayout") or rel.reltype.endswith("/notesSlide"):
            continue
        if rel.is_external:
            new_rid = dst_slide.part.rels.get_or_add_ext_rel(rel.reltype, rel.target_ref)
        else:
            new_rid = dst_slide.part.relate_to(rel.target_part, rel.reltype)
        rid_map[rel.rId] = new_rid

    src_cSld = src_slide._element.cSld
    dst_cSld = dst_slide._element.cSld
    src_bg = src_cSld.find(f"{{{P_NS}}}bg")
    dst_bg = dst_cSld.find(f"{{{P_NS}}}bg")
    if dst_bg is not None:
        dst_cSld.remove(dst_bg)
    if src_bg is not None:
        bg_copy = copy.deepcopy(src_bg)
        remap_rids(bg_copy, rid_map)
        dst_cSld.insert(0, bg_copy)

    for el in src_slide.shapes._spTree:
        tag = el.tag.split("}")[-1]
        if tag in ("nvGrpSpPr", "grpSpPr"):
            continue
        el_copy = copy.deepcopy(el)
        remap_rids(el_copy, rid_map)
        spTree.append(el_copy)

    return dst_slide


def reorder_slides(prs, order_indices):
    sldIdLst = prs.slides._sldIdLst
    items = list(sldIdLst)
    for item in items:
        sldIdLst.remove(item)
    for idx in order_indices:
        sldIdLst.append(items[idx])


def find_shape(slide, name):
    for sh in slide.shapes:
        if sh.name == name:
            return sh
    raise KeyError(f"Shape {name!r} not found in slide")


def remove_shape(shape):
    el = shape._element
    el.getparent().remove(el)


def _clear_custom_spacing(p, r, spc_val=None, ln_spc_pct=115000):
    rPr = r._r.find(f"{{{A_NS}}}rPr")
    if rPr is not None:
        if spc_val is None:
            rPr.attrib.pop("spc", None)
        else:
            rPr.attrib["spc"] = str(spc_val)
    pPr = p._p.find(f"{{{A_NS}}}pPr")
    if pPr is not None:
        old_ln = pPr.find(f"{{{A_NS}}}lnSpc")
        if old_ln is not None:
            pPr.remove(old_ln)
        if ln_spc_pct is not None:
            from lxml import etree
            ln_el = etree.Element(f"{{{A_NS}}}lnSpc")
            pct_el = etree.SubElement(ln_el, f"{{{A_NS}}}spcPct")
            pct_el.set("val", str(ln_spc_pct))
            pPr.insert(0, ln_el)


def merge_and_set_text(
    shape,
    text,
    font_size=None,
    bold=None,
    color=None,
    font_name=None,
    align=None,
    box=None,
    reset_spacing=False,
    spc_val=None,
    ln_spc_pct=115000,
):
    if box is not None:
        l, t, w, h = box
        shape.left = Inches(l)
        shape.top = Inches(t)
        shape.width = Inches(w)
        shape.height = Inches(h)

    tf = shape.text_frame
    tf.word_wrap = True
    # Keep first paragraph only, merge its runs into runs[0]
    while len(tf.paragraphs) > 1:
        p_del = tf.paragraphs[-1]._p
        p_del.getparent().remove(p_del)

    p0 = tf.paragraphs[0]
    if align is not None:
        p0.alignment = align

    if len(p0.runs) == 0:
        r0 = p0.add_run()
    else:
        r0 = p0.runs[0]
        for extra_run in list(p0.runs[1:]):
            extra_run._r.getparent().remove(extra_run._r)

    lines = text.split("\n")
    r0.text = lines[0]
    if font_name is not None:
        r0.font.name = font_name
    if font_size is not None:
        r0.font.size = Pt(font_size)
    if bold is not None:
        r0.font.bold = bold
    if color is not None:
        r0.font.color.rgb = color
    if reset_spacing:
        _clear_custom_spacing(p0, r0, spc_val=spc_val, ln_spc_pct=ln_spc_pct)

    # Add subsequent lines as paragraphs inheriting r0 styling
    base_name = r0.font.name
    base_size = r0.font.size
    base_bold = r0.font.bold
    base_color = None
    try:
        if r0.font.color and r0.font.color.type == 1:
            base_color = r0.font.color.rgb
    except Exception:
        pass

    for line in lines[1:]:
        p = tf.add_paragraph()
        if align is not None:
            p.alignment = align
        else:
            p.alignment = p0.alignment
        r = p.add_run()
        r.text = line
        if base_name:
            r.font.name = base_name
        if base_size:
            r.font.size = base_size
        if base_bold is not None:
            r.font.bold = base_bold
        if base_color is not None:
            r.font.color.rgb = base_color
        if reset_spacing:
            _clear_custom_spacing(p, r, spc_val=spc_val, ln_spc_pct=ln_spc_pct)


def set_structured_paragraphs(shape, paragraphs_spec, box=None, align=None):
    """paragraphs_spec: list of dicts {text, size, bold, color, name, space_after}."""
    if box is not None:
        l, t, w, h = box
        shape.left = Inches(l)
        shape.top = Inches(t)
        shape.width = Inches(w)
        shape.height = Inches(h)

    tf = shape.text_frame
    tf.word_wrap = True
    while len(tf.paragraphs) > 1:
        p_del = tf.paragraphs[-1]._p
        p_del.getparent().remove(p_del)

    p0 = tf.paragraphs[0]
    if len(p0.runs) == 0:
        r0 = p0.add_run()
    else:
        r0 = p0.runs[0]
        for extra_run in list(p0.runs[1:]):
            extra_run._r.getparent().remove(extra_run._r)

    base_name = r0.font.name or "Open Sauce"
    base_size = r0.font.size
    base_color = COLOR_BLACK
    try:
        if r0.font.color and r0.font.color.type == 1:
            base_color = r0.font.color.rgb
    except Exception:
        pass

    for idx, spec in enumerate(paragraphs_spec):
        p = p0 if idx == 0 else tf.add_paragraph()
        r = r0 if idx == 0 else p.add_run()
        if align is not None:
            p.alignment = align
        else:
            p.alignment = p0.alignment
        if "space_after" in spec:
            p.space_after = Pt(spec["space_after"])
        r.text = spec["text"]
        r.font.name = spec.get("name", base_name)
        if spec.get("size"):
            r.font.size = Pt(spec["size"])
        elif base_size:
            r.font.size = base_size
        if "bold" in spec:
            r.font.bold = spec["bold"]
        if "italic" in spec:
            r.font.italic = spec["italic"]
        r.font.color.rgb = spec.get("color", base_color)


def add_textbox(slide, left, top, width, height, text, font_name="Open Sauce", font_size=11.0, bold=False, color=COLOR_GRAY, align=PP_ALIGN.LEFT):
    tb = slide.shapes.add_textbox(Inches(left), Inches(top), Inches(width), Inches(height))
    tf = tb.text_frame
    tf.word_wrap = True
    tf.margin_left = Inches(0.02)
    tf.margin_right = Inches(0.02)
    tf.margin_top = Inches(0.02)
    tf.margin_bottom = Inches(0.02)
    lines = text.split("\n")
    for idx, line in enumerate(lines):
        p = tf.paragraphs[0] if idx == 0 else tf.add_paragraph()
        p.alignment = align
        r = p.add_run()
        r.text = line
        r.font.name = font_name
        r.font.size = Pt(font_size)
        r.font.bold = bold
        r.font.color.rgb = color
    return tb


def clone_shape(slide, src_shape):
    el_copy = copy.deepcopy(src_shape._element)
    slide.shapes._spTree.append(el_copy)
    return slide.shapes[-1]


def parse_speaker_notes():
    text = NASKAH_PATH.read_text(encoding="utf-8")
    pattern = re.compile(r"<!-- SLIDE (\d+) -->\s*\n## .*?\n\n(.*?)(?=\n---|\Z)", re.DOTALL)
    notes = {}
    for m in pattern.finditer(text):
        num = int(m.group(1))
        body = m.group(2).strip()
        # Clean markdown emphasis for clean PowerPoint notes
        body_clean = re.sub(r"\*\*(.*?)\*\*", r"\1", body)
        body_clean = re.sub(r"\*(.*?)\*", r"\1", body_clean)
        body_clean = body_clean.replace("`", "")
        notes[num] = body_clean
    if len(notes) != 14:
        raise RuntimeError(f"Expected 14 speaker note blocks in {NASKAH_PATH}, got {len(notes)}")
    return notes


def build_deck():
    prs = Presentation(str(TEMPLATE_PATH))
    if len(prs.slides) != 11:
        raise RuntimeError(f"Expected 11 slides in template, found {len(prs.slides)}")

    # Duplicate template slides before editing:
    # Template indices: 0=Cover, 1=ToC, 2=Vision, 3=Problem, 4=Solution, 5=Product,
    # 6=HowItWorks, 7=TargetCustomers, 8=CompetitiveAdvantage, 9=Roadmap, 10=TheEnd
    duplicate_slide(prs, prs.slides[3])  # idx 11 -> Slide 5 (Problem Lokal)
    duplicate_slide(prs, prs.slides[6])  # idx 12 -> Slide 9 (Studi Kasus)
    duplicate_slide(prs, prs.slides[4])  # idx 13 -> Slide 13 (Metodologi & Evaluasi)

    # Reorder to 14 slides
    reorder_slides(prs, [0, 1, 2, 3, 11, 4, 5, 6, 12, 7, 8, 9, 13, 10])
    assert len(prs.slides) == 14

    slides = list(prs.slides)

    # =========================================================================
    # SLIDE 1: COVER (Template 1)
    # =========================================================================
    s1 = slides[0]
    merge_and_set_text(
        find_shape(s1, "TextBox 8"),
        "LIMS MODULAR",
        font_size=14.0,
        bold=True,
        color=COLOR_BLACK,
        box=(16.98, 0.72, 2.25, 0.35),
    )
    merge_and_set_text(
        find_shape(s1, "TextBox 3"),
        "Integrasi Otomatis Data Kromatografi Gas\npada LIMS Modular Skala CV hingga Enterprise",
        font_size=46.0,
        box=(1.40, 2.35, 17.20, 2.80),
        reset_spacing=True,
        spc_val=0,
        ln_spc_pct=118000,
    )
    merge_and_set_text(
        find_shape(s1, "TextBox 9"),
        "PROPOSAL TUGAS AKHIR · TEKNIK INFORMATIKA · STITEK BONTANG\nUNTUK MENEKAN KESALAHAN TRANSKRIPSI HASIL UJI",
        font_size=18.0,
        bold=True,
        box=(2.00, 5.45, 16.00, 1.00),
        reset_spacing=True,
        spc_val=150,
        ln_spc_pct=130000,
    )
    merge_and_set_text(
        find_shape(s1, "TextBox 4"),
        "PENYUSUN",
        font_size=14.0,
        bold=True,
        color=COLOR_BLACK,
        box=(0.92, 9.45, 4.50, 0.32),
    )
    merge_and_set_text(
        find_shape(s1, "TextBox 5"),
        "Belva Pranama Sriwibowo · NIM 202312066",
        font_size=18.0,
        color=COLOR_BLACK,
        box=(0.92, 9.85, 6.20, 0.45),
    )
    merge_and_set_text(
        find_shape(s1, "TextBox 6"),
        "PEMBIMBING & TANGGAL",
        font_size=14.0,
        bold=True,
        color=COLOR_BLACK,
        box=(7.60, 9.45, 5.50, 0.32),
    )
    merge_and_set_text(
        find_shape(s1, "TextBox 7"),
        "Rianindya Chandra Hardika, S.T., M.Eng. · 2026",
        font_size=18.0,
        color=COLOR_BLACK,
        box=(7.60, 9.85, 7.20, 0.45),
    )
    add_textbox(
        s1,
        15.20, 9.45, 3.88, 0.32,
        "FORMAT PRESENTASI",
        font_name="Open Sauce Bold",
        font_size=14.0,
        bold=True,
        color=COLOR_BLACK,
        align=PP_ALIGN.RIGHT,
    )
    add_textbox(
        s1,
        15.20, 9.85, 3.88, 0.45,
        "14 Slide · 20 Menit + T/J",
        font_name="Open Sauce",
        font_size=18.0,
        bold=False,
        color=COLOR_BLACK,
        align=PP_ALIGN.RIGHT,
    )

    # =========================================================================
    # SLIDE 2: DAFTAR ISI (Template 2)
    # =========================================================================
    s2 = slides[1]
    merge_and_set_text(find_shape(s2, "TextBox 7"), "Daftar Isi", font_size=28.0, bold=True, color=COLOR_BEIGE, box=(0.92, 0.58, 4.50, 0.55))
    merge_and_set_text(find_shape(s2, "TextBox 6"), "LIMS MODULAR", font_size=14.0, bold=True, color=COLOR_BLACK, box=(16.98, 0.72, 2.25, 0.35))
    toc_items = [
        ("TextBox 4", "03", "TextBox 5", "Visi & Sasaran"),
        ("TextBox 8", "04–05", "TextBox 9", "Masalah Global & Lokal"),
        ("TextBox 10", "06–07", "TextBox 11", "Solusi & 5 Modul LIMS"),
        ("TextBox 12", "08–09", "TextBox 13", "Alur Kerja & Studi Kasus"),
        ("TextBox 14", "10", "TextBox 15", "Target Pasar & Paket"),
        ("TextBox 16", "11", "TextBox 17", "Keunggulan & SOTA"),
        ("TextBox 18", "12", "TextBox 19", "Roadmap Riset & Lanjutan"),
        ("TextBox 20", "13–14", "TextBox 21", "Metodologi, Evaluasi & T/J"),
    ]
    for num_name, num_txt, lbl_name, lbl_txt in toc_items:
        merge_and_set_text(find_shape(s2, num_name), num_txt, font_size=20.0, bold=True, color=COLOR_BLACK)
        sh_lbl = find_shape(s2, lbl_name)
        merge_and_set_text(sh_lbl, lbl_txt, font_size=21.0, color=COLOR_BLACK, box=(sh_lbl.left.inches, sh_lbl.top.inches, 4.10, 0.50))

    # =========================================================================
    # SLIDE 3: VISI (Template 3)
    # =========================================================================
    s3 = slides[2]
    merge_and_set_text(find_shape(s3, "TextBox 4"), "Visi Penelitian", font_size=28.0, bold=True, color=COLOR_ORANGE, box=(0.92, 0.58, 5.50, 0.55))
    merge_and_set_text(
        find_shape(s3, "TextBox 3"),
        "Laboratorium skala CV hingga enterprise bebas transkripsi manual dan siap audit ISO/IEC 17025.",
        font_size=27.0,
        bold=True,
        color=COLOR_BLACK,
        box=(0.92, 2.85, 6.20, 2.50),
    )
    merge_and_set_text(
        find_shape(s3, "TextBox 5"),
        "Menyatukan impor otomatis data kromatografi gas, alur sampel end-to-end, QMS 17025, dan inventori cerdas dalam satu platform modular tanpa biaya lisensi per kursi.",
        font_size=19.0,
        color=COLOR_BLACK,
        box=(0.92, 5.95, 6.20, 2.30),
    )
    merge_and_set_text(find_shape(s3, "TextBox 6"), "3", font_size=21.0, bold=True, color=COLOR_BEIGE)
    add_textbox(
        s3, 0.92, 9.95, 6.20, 0.55,
        "Sumber: proposal/naskah/02-tujuan.md · riset/08-ringkasan-eksekutif.md",
        font_size=11.0, color=COLOR_GRAY,
    )

    # =========================================================================
    # SLIDE 4: MASALAH GLOBAL (Template 4)
    # =========================================================================
    s4 = slides[3]
    merge_and_set_text(find_shape(s4, "TextBox 7"), "Masalah Global", font_size=28.0, bold=True, color=COLOR_ORANGE, box=(0.92, 0.58, 6.50, 0.55))
    merge_and_set_text(
        find_shape(s4, "TextBox 6"),
        "Keterputusan alur uji dan biaya LIMS menghambat laboratorium lintas skala.",
        font_size=25.0,
        bold=True,
        color=COLOR_BLACK,
        box=(0.92, 3.55, 8.30, 1.40),
    )
    merge_and_set_text(
        find_shape(s4, "TextBox 8"),
        "90% lab QA/QC belum terintegrasi instrumen; 50% tetap memakai Excel harian.",
        font_size=15.5, color=COLOR_BLACK, box=(0.92, 5.20, 3.95, 1.35),
    )
    merge_and_set_text(
        find_shape(s4, "TextBox 11"),
        "73% lab di Asia Tenggara masih mengetik manual hasil alat otomatis.",
        font_size=15.5, color=COLOR_BLACK, box=(5.14, 5.20, 3.95, 1.35),
    )
    merge_and_set_text(
        find_shape(s4, "TextBox 10"),
        "UI/UX rumit (14,7%) dan kinerja lambat (11,8%) mendominasi 68 keluhan.",
        font_size=15.5, color=COLOR_BLACK, box=(0.92, 6.72, 3.95, 1.35),
    )
    merge_and_set_text(
        find_shape(s4, "TextBox 12"),
        "Biaya lisensi menekan 60% keluhan lab kecil; 47% ingin ganti LIMS.",
        font_size=15.5, color=COLOR_BLACK, box=(5.14, 6.72, 3.95, 1.35),
    )
    merge_and_set_text(find_shape(s4, "TextBox 9"), "4", font_size=21.0, bold=True, color=COLOR_BEIGE)
    add_textbox(
        s4, 0.92, 8.44, 8.30, 0.58,
        "Sumber: 1LIMS 2026 (n=110); Klaytong dkk. (2025, n=81); Astrix Survey;\nKorpus 68 keluhan & 46 pustaka terverifikasi (riset/03-keluhan-pengguna-rekap.md).",
        font_size=10.5, color=COLOR_GRAY,
    )

    # =========================================================================
    # SLIDE 5: MASALAH LOKAL ANONIM (Duplikat Template 4)
    # =========================================================================
    s5 = slides[4]
    merge_and_set_text(find_shape(s5, "TextBox 7"), "Masalah Lokal (Anonim)", font_size=28.0, bold=True, color=COLOR_ORANGE, box=(0.92, 0.58, 7.50, 0.55))
    merge_and_set_text(
        find_shape(s5, "TextBox 6"),
        "Lab pengolahan LNG di Bontang menghadapi sistem PODS terputus dan input GC manual.",
        font_size=25.0,
        bold=True,
        color=COLOR_BLACK,
        box=(0.92, 3.55, 8.30, 1.40),
    )
    merge_and_set_text(
        find_shape(s5, "TextBox 8"),
        "Sistem lama PODS berhenti di nomor tiket tanpa rantai status maupun katalog.",
        font_size=15.5, color=COLOR_BLACK, box=(0.92, 5.20, 3.95, 1.35),
    )
    merge_and_set_text(
        find_shape(s5, "TextBox 11"),
        "11 senyawa GC terdaftar datar; multi-injeksi disalin manual tanpa raw CSV.",
        font_size=15.5, color=COLOR_BLACK, box=(5.14, 5.20, 3.95, 1.35),
    )
    merge_and_set_text(
        find_shape(s5, "TextBox 10"),
        "CSAT 2025 (4,51/5): 45% korektif (Pelaporan 18%, Komunikasi 14%).",
        font_size=15.5, color=COLOR_BLACK, box=(0.92, 6.72, 3.95, 1.35),
    )
    merge_and_set_text(
        find_shape(s5, "TextBox 12"),
        "Tunggu gas kapal ~3 jam; LHU pindaian tanpa batas min–maks & tren.",
        font_size=15.5, color=COLOR_BLACK, box=(5.14, 6.72, 3.95, 1.35),
    )
    merge_and_set_text(find_shape(s5, "TextBox 9"), "5", font_size=21.0, bold=True, color=COLOR_BEIGE)
    add_textbox(
        s5, 0.92, 8.44, 8.30, 0.58,
        "Sumber: Survei Kepuasan Pelanggan Lab 2025 (n=59); Transkrip Rapat 20 Agu 2026;\nCatatan Alur Gas/GC (K01–K20, seluruh entitas dianonimkan).",
        font_size=10.5, color=COLOR_GRAY,
    )

    # =========================================================================
    # SLIDE 6: SOLUTION & MODUL UNGGULAN (Template 5)
    # =========================================================================
    s6 = slides[5]
    merge_and_set_text(find_shape(s6, "TextBox 3"), "Solusi & Modul Unggulan", font_size=28.0, bold=True, color=COLOR_ORANGE, box=(0.92, 0.58, 7.50, 0.55))
    merge_and_set_text(
        find_shape(s6, "TextBox 2"),
        "LIMS Modular &\nGC Otomatis",
        font_size=60.0,
        box=(3.50, 1.45, 13.00, 2.25),
        reset_spacing=True,
        spc_val=0,
        ln_spc_pct=110000,
    )
    merge_and_set_text(
        find_shape(s6, "TextBox 5"),
        "Integrasi CSV kromatografi gas multi-injeksi terpadu dari profil ringan H2 hingga Oracle XE.",
        font_size=21.0,
        bold=True,
        color=COLOR_BLACK,
        box=(2.50, 3.85, 15.00, 0.85),
    )
    merge_and_set_text(
        find_shape(s6, "TextBox 7"),
        "Parser GC Multi-Injeksi\nInduk GAS-COMP, rata-rata dinamis, penanda Manual Mod.",
        font_size=16.5, color=COLOR_BLACK, box=(3.28, 8.58, 3.95, 1.10),
    )
    merge_and_set_text(
        find_shape(s6, "TextBox 9"),
        "Bukti Audit ALCOA+\nArsip raw CSV baca-saja & batas off-spec LimsSpecTitik.",
        font_size=16.5, color=COLOR_BLACK, box=(8.02, 8.58, 3.95, 1.10),
    )
    merge_and_set_text(
        find_shape(s6, "TextBox 11"),
        "Modular & Intranet-Ready\n41 aset statis luring, LDAP/DAO, nol biaya kursi.",
        font_size=16.5, color=COLOR_BLACK, box=(12.77, 8.58, 3.95, 1.10),
    )
    merge_and_set_text(find_shape(s6, "TextBox 4"), "6", font_size=21.0, bold=True, color=COLOR_BLACK)
    add_textbox(
        s6, 0.92, 10.18, 16.50, 0.45,
        "Bukti kode aktual: LimsGcReader.java, LimsGcRun.java, LimsGasSeeder.java, LimsSpecTitik.java, SecurityConfig.java (Spring Boot 2.7.18 / Java 8).",
        font_size=11.0, color=COLOR_GRAY,
    )

    # =========================================================================
    # SLIDE 7: PRODUCT: 5 MODUL LIMS (Template 6)
    # =========================================================================
    s7 = slides[6]
    merge_and_set_text(find_shape(s7, "TextBox 2"), "Produk: 5 Modul LIMS", font_size=28.0, bold=True, color=COLOR_ORANGE, box=(0.92, 0.58, 7.50, 0.55))
    merge_and_set_text(find_shape(s7, "TextBox 3"), "7", font_size=21.0, bold=True, color=COLOR_BLACK)

    # Clone existing heading+body pairs so we have 5 evenly spaced modules on the left (x=0.92..9.70)
    t5 = find_shape(s7, "TextBox 5")
    t6 = find_shape(s7, "TextBox 6")
    t8 = find_shape(s7, "TextBox 8")
    t9 = find_shape(s7, "TextBox 9")
    t11 = find_shape(s7, "TextBox 11")
    t12 = find_shape(s7, "TextBox 12")
    t14 = clone_shape(s7, t5)
    t15 = clone_shape(s7, t6)
    t16 = clone_shape(s7, t5)
    t17 = clone_shape(s7, t6)

    modules = [
        (t5, t6, "1. Sampel & GC CSV", "Alur 7 tahap, parser GC multi-injeksi, batas off-spec, LHU/CoA & trending."),
        (t8, t9, "2. QMS ISO/IEC 17025", "Dokumen terkendali, audit multi-bukti, CSAT, validasi metode & kompetensi."),
        (t11, t12, "3. Manpower & Scheduling", "Dashboard on-duty, roster shift personel, penugasan dan agenda lab."),
        (t14, t15, "4. Maintenance & Calibration", "Register aset, jadwal PM/kalibrasi, disposisi surel & 193 bomb cylinder."),
        (t16, t17, "5. Inventory FEFO, RFID & AI", "Stok dinamis mutasi INV_TRX, Code128, kiosk RFID & asisten AI luring."),
    ]
    for idx, (sh_title, sh_desc, title, desc) in enumerate(modules):
        y_base = 1.42 + idx * 1.54
        merge_and_set_text(sh_title, title, font_size=22.0, color=COLOR_BLACK, box=(0.92, y_base, 8.70, 0.45))
        merge_and_set_text(sh_desc, desc, font_size=15.0, color=COLOR_BLACK, box=(0.92, y_base + 0.44, 8.70, 0.85))

    add_textbox(
        s7, 0.92, 9.28, 8.70, 0.65,
        "Metrik kode terverifikasi: 180 berkas Java (57.892 LOC), 67 uji (10.330 LOC),\n174 template HTML (44.707 LOC), 57 tabel Oracle, & 2 modul terkunci (/env, /library).",
        font_size=10.5, color=COLOR_GRAY,
    )

    # =========================================================================
    # SLIDE 8: HOW IT WORKS (Template 7)
    # =========================================================================
    s8 = slides[7]
    merge_and_set_text(find_shape(s8, "TextBox 8"), "Cara Kerja: Alur Sampel & GC", font_size=28.0, bold=True, color=COLOR_ORANGE, box=(0.92, 0.58, 9.50, 0.55))
    merge_and_set_text(find_shape(s8, "TextBox 11"), "8", font_size=21.0, bold=True, color=COLOR_BEIGE)

    phases = [
        ("TextBox 9", "1. Registrasi", "TextBox 10", "Master GAS-COMP (7 stream / 98 chip) & antrean sample approval."),
        ("TextBox 12", "2. Reception & Prep", "TextBox 13", "Cetak label barcode Code128, alokasi analis & isolasi tolakUbah."),
        ("TextBox 14", "3. Impor GC CSV", "TextBox 15", "Unggah multi-injeksi ke LimsGcReader; pratinjau & rata-rata otomatis."),
        ("TextBox 16", "4. Validasi Mutu", "TextBox 17", "Tinjau tabel melintang, cek Manual Mod. & penanda off-spec."),
        ("TextBox 18", "5. Approval & LHU", "TextBox 19", "Terbit CoA/LHU cetak, arsip raw CSV ALCOA+ & grafik trending."),
    ]
    x_cols = [0.92, 4.60, 8.28, 11.96, 15.64]
    for (t_name, t_txt, d_name, d_txt), x in zip(phases, x_cols):
        merge_and_set_text(find_shape(s8, t_name), t_txt, font_size=23.0, color=COLOR_BLACK, box=(x, 2.82, 3.45, 0.50))
        merge_and_set_text(find_shape(s8, d_name), d_txt, font_size=15.5, color=COLOR_BLACK, box=(x, 3.42, 3.45, 1.45))

    add_textbox(
        s8, 0.92, 5.05, 18.16, 0.40,
        "Bukti rute & kode: /laboratory/register-routine, /reception, /result-entry/import/{sampleId}, /validation, /reporting/coa/{sampleId}, /trending (LimsController.java).",
        font_size=11.0, color=COLOR_GRAY,
    )

    # =========================================================================
    # SLIDE 9: STUDI KASUS SEBELUM -> SESUDAH (Duplikat Template 7)
    # =========================================================================
    s9 = slides[8]
    merge_and_set_text(find_shape(s9, "TextBox 8"), "Studi Kasus: Sebelum → Sesudah", font_size=28.0, bold=True, color=COLOR_ORANGE, box=(0.92, 0.58, 10.50, 0.55))
    merge_and_set_text(find_shape(s9, "TextBox 11"), "9", font_size=21.0, bold=True, color=COLOR_BEIGE)

    # Remove 2 extra columns from 5-col template to present 3 clean wide case columns
    for rm_name in ("TextBox 16", "TextBox 17", "TextBox 18", "TextBox 19"):
        remove_shape(find_shape(s9, rm_name))

    cases = [
        (
            "TextBox 9", "TextBox 10", 0.92,
            "1. GC Multi-Injeksi",
            [
                {"text": "Sebelum: 11 senyawa dicentang & disalin manual, 0 raw CSV, gas kapal ~3 jam.", "size": 14.5, "space_after": 4},
                {"text": "Sesudah: LimsGcReader + LimsGcRun simpan CSV mentah & rata-rata otomatis.", "size": 14.5, "space_after": 4},
                {"text": "Target TA: 0 galat salin CSV, ukur TAT & SUS lapangan.", "size": 14.5, "bold": True, "color": COLOR_ORANGE},
            ],
        ),
        (
            "TextBox 12", "TextBox 13", 7.17,
            "2. Tiket PODS & Approval",
            [
                {"text": "Sebelum: Tiket putus tanpa batas spek; 45% CSAT korektif (Pelaporan 18%).", "size": 14.5, "space_after": 4},
                {"text": "Sesudah: 7 tahap status + off-spec + trending (approval ke peran pasca-HR).", "size": 14.5, "space_after": 4},
                {"text": "Target TA: 100% lulus uji Black-box & ukur reduksi TAT.", "size": 14.5, "bold": True, "color": COLOR_ORANGE},
            ],
        ),
        (
            "TextBox 14", "TextBox 15", 13.42,
            "3. Inventori & Audit 17025",
            [
                {"text": "Sebelum: Stok statis selisih; kompetensi & bukti audit tersebar di Excel.", "size": 14.5, "space_after": 4},
                {"text": "Sesudah: Mutasi INV_TRX FEFO/RFID/AI & QMS 17025 multi-bukti terpusat.", "size": 14.5, "space_after": 4},
                {"text": "Target TA: 100% akurasi saldo stok & skor SUS ≥ 68.", "size": 14.5, "bold": True, "color": COLOR_ORANGE},
            ],
        ),
    ]
    for t_name, d_name, x, title, specs in cases:
        merge_and_set_text(find_shape(s9, t_name), title, font_size=22.0, color=COLOR_BLACK, box=(x, 2.75, 5.65, 0.48))
        set_structured_paragraphs(find_shape(s9, d_name), specs, box=(x, 3.28, 5.65, 1.75), align=PP_ALIGN.LEFT)

    add_textbox(
        s9, 0.92, 5.08, 18.16, 0.40,
        "Sumber: riset/06-studi-kasus.md (Kasus 1–7) & KERANGKA_PROPOSAL.md §1.4. Angka pasca-uji ditandai jujur sebagai target evaluasi (belum diukur).",
        font_size=11.0, color=COLOR_GRAY,
    )

    # =========================================================================
    # SLIDE 10: TARGET PELANGGAN & PAKET (Template 8)
    # =========================================================================
    s10 = slides[9]
    merge_and_set_text(find_shape(s10, "TextBox 2"), "Target Pelanggan & Paket", font_size=28.0, bold=True, color=COLOR_ORANGE, box=(0.92, 0.58, 7.80, 0.55))
    merge_and_set_text(
        find_shape(s10, "TextBox 12"),
        "Pasar global USD 5,19 M (2030, CAGR 12,5%) serta 1.500 lab uji & 342 lab kalibrasi KAN tanpa biaya per kursi.",
        font_size=26.0,
        bold=True,
        color=COLOR_BLACK,
        box=(0.92, 1.95, 7.75, 3.20),
    )
    add_textbox(
        s10, 0.92, 5.45, 7.75, 1.80,
        "• Asia-Pasifik tumbuh 13,7% CAGR (MarketsandMarkets).\n• Mengatasi beban add-on USD 1.200–1.500/alat (CloudLIMS/QBench).\n• Bebas utang teknis Python 2.7 EOL (SENAITE).",
        font_size=17.0, color=COLOR_BLACK,
    )
    add_textbox(
        s10, 0.92, 9.65, 7.75, 0.70,
        "Sumber: MarketsandMarkets (2025); BSN/KAN (2021); TheBestLIMS;\nriset/04-pasar-vendor-segmentasi.md (harga bersifat indikatif [Asumsi]).",
        font_size=10.5, color=COLOR_GRAY,
    )
    merge_and_set_text(find_shape(s10, "TextBox 3"), "10", font_size=21.0, bold=True, color=COLOR_BLACK)

    cards_10 = [
        ("TextBox 5", (9.25, 5.15, 4.55, 1.25), "LIMS Lite · CV / ≤10 Staf", "Sampel Inti + CSV/XLS + FEFO; H2/PostgreSQL · Rp 15–30 jt/thn [Asumsi]"),
        ("TextBox 7", (14.15, 5.15, 4.55, 1.25), "LIMS Pro · PT / KAN 11–50 Staf", "+ GC Multi-Injeksi + QMS 17025 + Kalibrasi + MPS · Rp 45–95 jt/thn [Asumsi]"),
        ("TextBox 9", (9.25, 8.95, 4.55, 1.25), "LIMS Enterprise · >50 Staf", "+ RFID Kiosk + Bomb Cylinder + AI + LDAP/Oracle · Rp 180–450 jt [Asumsi]"),
        ("TextBox 11", (14.15, 8.95, 4.55, 1.25), "Keunggulan Model Biaya", "Nol biaya per kursi & per templat CoA; aset luring siap intranet."),
    ]
    for cname, cbox, ctitle, cbody in cards_10:
        sh = find_shape(s10, cname)
        set_structured_paragraphs(
            sh,
            [
                {"text": ctitle, "size": 15.5, "bold": True, "color": COLOR_BLACK, "space_after": 2},
                {"text": cbody, "size": 13.5, "bold": False, "color": COLOR_BLACK},
            ],
            box=cbox,
            align=PP_ALIGN.CENTER,
        )

    # =========================================================================
    # SLIDE 11: COMPETITIVE ADVANTAGE & SOTA (Template 9)
    # =========================================================================
    s11 = slides[10]
    merge_and_set_text(find_shape(s11, "TextBox 3"), "Keunggulan Kompetitif & SOTA", font_size=28.0, bold=True, color=COLOR_ORANGE, box=(0.92, 0.58, 9.50, 0.55))
    merge_and_set_text(find_shape(s11, "TextBox 5"), "11", font_size=21.0, bold=True, color=COLOR_BEIGE)

    # Shift checkmarks + columns slightly higher so summary strip fits cleanly above bottom photo (y=9.73)
    for icon_name, x_icon in [("Freeform 2", 4.61), ("Freeform 12", 9.35), ("Freeform 13", 14.10)]:
        ic = find_shape(s11, icon_name)
        ic.top = Inches(2.55)

    adv_cols = [
        (
            "TextBox 6", "Impor GC CSV +\nBukti ALCOA+",
            "TextBox 7", "Melampaui Soi (2020) berbasis LabVIEW & Koga (2024) tanpa arsip LIMS.",
            3.17,
        ),
        (
            "TextBox 8", "5 Modul + QMS 17025\n& FEFO/RFID/AI",
            "TextBox 9", "Lampaui Azzumar (2021), Salinas (2026) LIME, & SENAITE (Py 2.7 EOL).",
            7.92,
        ),
        (
            "TextBox 10", "Skalabel & Luring\n(0 Biaya Kursi)",
            "TextBox 11", "41 aset luring jawab Oakley (2025); H2→Oracle tanpa vendor lock-in.",
            12.66,
        ),
    ]
    for t_name, t_txt, d_name, d_txt, x in adv_cols:
        merge_and_set_text(find_shape(s11, t_name), t_txt, font_size=25.0, color=COLOR_BLACK, box=(x, 4.18, 4.16, 1.15))
        merge_and_set_text(find_shape(s11, d_name), d_txt, font_size=16.5, color=COLOR_BLACK, box=(x, 5.45, 4.16, 1.35))

    add_textbox(
        s11, 2.00, 7.35, 16.00, 1.05,
        "Ringkas SOTA (14 Studi 2017–2026) & Matriks Keterlacakan (26 Kebutuhan):\n• 53,8% Tercover penuh + 23,1% Parsial (76,9% berwujud kode) · 23,1% Future Dev.\n• Pemeringkatan Judul Utama (Integrasi GC): 19,5/20 (vs Inventori 16,0 & Approval 12,0).",
        font_name="Open Sauce", font_size=14.5, bold=False, color=COLOR_BLACK, align=PP_ALIGN.CENTER,
    )
    add_textbox(
        s11, 0.92, 8.95, 18.16, 0.45,
        "Sumber: proposal/naskah/04-sota.md (Tabel 2–3); riset/05-matriks-keterlacakan.md.",
        font_size=11.0, color=COLOR_GRAY, align=PP_ALIGN.CENTER,
    )

    # =========================================================================
    # SLIDE 12: ROADMAP RISET & FUTURE DEV (Template 10)
    # =========================================================================
    s12 = slides[11]
    merge_and_set_text(find_shape(s12, "TextBox 7"), "Roadmap Riset & Future Dev", font_size=28.0, bold=True, color=COLOR_ORANGE, box=(0.92, 0.58, 9.50, 0.55))
    merge_and_set_text(find_shape(s12, "TextBox 8"), "12", font_size=21.0, bold=True, color=COLOR_BEIGE)

    roadmap_quads = [
        ("TextBox 11", "Agu–Sep '26", "TextBox 9", "Fondasi & Modul Inti", "TextBox 10", "Observasi PODS, model GAS-COMP, LimsGcReader, Oracle XE, QMS, MPS, Maintenance & Inventory.", 0.92, 2.17),
        ("TextBox 14", "Okt–Nov '26", "TextBox 12", "Validasi & Evaluasi TA", "TextBox 13", "Penanda off-spec, Trending, uji Black-Box 67 tes, rencana SUS/TAT & Seminar Hasil.", 7.58, 2.17),
        ("TextBox 17", "Now–Next", "TextBox 15", "Tutup Gap & Siap Pro/Lite", "TextBox 16", "Bulk report gas, QuaggaJS luring, hasAction/CSRF, TTE BSrE & adaptor PostgreSQL.", 0.92, 6.20),
        ("TextBox 20", "Later", "TextBox 18", "Modernisasi & LIMS 4.0", "TextBox 19", "Spring Boot 3 / Java 17+, SaaS multi-tenant, konektor non-GC & AI lintas modul.", 7.58, 6.20),
    ]
    for q_name, q_txt, t_name, t_txt, d_name, d_txt, x, y in roadmap_quads:
        merge_and_set_text(find_shape(s12, q_name), q_txt, font_size=46.0, color=COLOR_BLACK, box=(x, y + 0.15, 5.74, 1.00))
        merge_and_set_text(find_shape(s12, t_name), t_txt, font_size=24.0, color=COLOR_BLACK, box=(x, y + 1.78, 5.74, 0.50))
        merge_and_set_text(find_shape(s12, d_name), d_txt, font_size=15.5, color=COLOR_BLACK, box=(x, y + 2.34, 6.00, 1.05))

    add_textbox(
        s12, 0.92, 10.18, 13.50, 0.45,
        "Sumber: proposal/naskah/06-jadwal.md (3 Agt – 30 Nov 2026); riset/07-future-development.md (Now/Next/Later).",
        font_size=11.0, color=COLOR_GRAY,
    )

    # =========================================================================
    # SLIDE 13: METODOLOGI & EVALUASI (Duplikat Template 5)
    # =========================================================================
    s13 = slides[12]
    merge_and_set_text(find_shape(s13, "TextBox 3"), "Metodologi & Evaluasi", font_size=28.0, bold=True, color=COLOR_ORANGE, box=(0.92, 0.58, 7.50, 0.55))
    merge_and_set_text(
        find_shape(s13, "TextBox 2"),
        "Prototyping &\nEvaluasi Terukur",
        font_size=60.0,
        box=(3.50, 1.45, 13.00, 2.25),
        reset_spacing=True,
        spc_val=0,
        ln_spc_pct=110000,
    )
    merge_and_set_text(
        find_shape(s13, "TextBox 5"),
        "Iterasi 3 Agt – 30 Nov 2026 dengan target uji objektif tanpa mengarang angka pasca-uji.",
        font_size=21.0,
        bold=True,
        color=COLOR_BLACK,
        box=(2.50, 3.85, 15.00, 0.85),
    )
    merge_and_set_text(
        find_shape(s13, "TextBox 7"),
        "Model Prototyping (PAM)\nIterasi cepat bersama analis & supervisor pada alur GC serta 5 modul.",
        font_size=16.0, color=COLOR_BLACK, box=(3.24, 8.55, 4.05, 1.15),
    )
    merge_and_set_text(
        find_shape(s13, "TextBox 9"),
        "Black-Box & 67 Tes Otomatis\nTarget 100% lulus skenario uji fungsi alur sampel, GC, QMS & FEFO.",
        font_size=16.0, color=COLOR_BLACK, box=(7.98, 8.55, 4.05, 1.15),
    )
    merge_and_set_text(
        find_shape(s13, "TextBox 11"),
        "Target SUS ≥ 68 & TAT/Galat\nPengukuran komparatif sebelum–sesudah pasca-uji lapangan.",
        font_size=16.0, color=COLOR_BLACK, box=(12.72, 8.55, 4.05, 1.15),
    )
    merge_and_set_text(find_shape(s13, "TextBox 4"), "13", font_size=21.0, bold=True, color=COLOR_BLACK)
    add_textbox(
        s13, 0.92, 10.18, 16.50, 0.45,
        "Sumber: Bjarnason dkk. (2023); Mahendra dkk. (2022); Lewis (2018); KERANGKA_PROPOSAL.md §1.4 (data TAT/SUS riil menunggu evaluasi).",
        font_size=11.0, color=COLOR_GRAY,
    )

    # =========================================================================
    # SLIDE 14: PENUTUP & KONTAK AKADEMIK (Template 11)
    # =========================================================================
    s14 = slides[13]
    merge_and_set_text(find_shape(s14, "TextBox 8"), "LIMS MODULAR", font_size=14.0, bold=True, color=COLOR_BLACK, box=(16.98, 0.72, 2.25, 0.35))
    merge_and_set_text(
        find_shape(s14, "TextBox 3"),
        "Terima Kasih",
        font_size=96.0,
        box=(10.50, 3.00, 8.58, 1.85),
        reset_spacing=True,
        spc_val=0,
        ln_spc_pct=110000,
    )
    merge_and_set_text(
        find_shape(s14, "TextBox 9"),
        "SESI TANYA JAWAB & DISKUSI",
        font_size=22.0,
        bold=True,
        box=(10.50, 5.20, 8.58, 0.50),
        reset_spacing=True,
        spc_val=200,
        ln_spc_pct=120000,
    )
    add_textbox(
        s14, 10.50, 5.95, 8.58, 0.95,
        "Belva Pranama Sriwibowo · NIM 202312066\nTeknik Informatika · Sekolah Tinggi Teknologi Bontang (2026)",
        font_name="Open Sauce", font_size=16.0, bold=False, color=COLOR_GRAY, align=PP_ALIGN.RIGHT,
    )
    merge_and_set_text(
        find_shape(s14, "TextBox 4"),
        "SITUS KAMPUS",
        font_size=14.0,
        bold=True,
        color=COLOR_BLACK,
        box=(10.50, 9.45, 2.80, 0.32),
    )
    merge_and_set_text(
        find_shape(s14, "TextBox 5"),
        "stitek.ac.id",
        font_size=19.0,
        color=COLOR_BLACK,
        box=(10.50, 9.85, 2.80, 0.45),
    )
    merge_and_set_text(
        find_shape(s14, "TextBox 6"),
        "EMAIL AKADEMIK",
        font_size=14.0,
        bold=True,
        color=COLOR_BLACK,
        box=(13.50, 9.45, 5.58, 0.32),
    )
    merge_and_set_text(
        find_shape(s14, "TextBox 7"),
        "[BUTUH INPUT: email akademik mahasiswa]",
        font_size=15.0,
        color=COLOR_BLACK,
        box=(13.50, 9.85, 5.58, 0.45),
    )
    add_textbox(
        s14, 18.43, 10.65, 0.66, 0.35,
        "14", font_name="Open Sauce Bold", font_size=16.0, bold=True, color=COLOR_GRAY, align=PP_ALIGN.RIGHT,
    )

    # =========================================================================
    # SPEAKER NOTES (14 slides)
    # =========================================================================
    notes_map = parse_speaker_notes()
    for idx, slide in enumerate(slides, 1):
        notes_slide = slide.notes_slide
        tf = notes_slide.notes_text_frame
        tf.text = notes_map[idx]

    prs.save(str(OUT_PPTX))
    print(f"Saved {OUT_PPTX} ({len(prs.slides)} slides)")


if __name__ == "__main__":
    build_deck()
