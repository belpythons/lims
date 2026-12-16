"""Verifikasi pustaka Tugas Akhir LIMS Modular lalu bangun metadata, PDF OA, BibTeX, RIS, dan index.csv.

Metadata TIDAK diketik tangan untuk artikel ber-DOI: seluruhnya ditarik ulang dari
doi.org (CSL-JSON), OpenAlex, Crossref, Unpaywall, dan DOAJ API. Untuk standar/pedoman
resmi tanpa DOI, skrip memverifikasi respons HTTP 200 dari URL resmi penerbit.
Entri yang gagal verifikasi dilaporkan GAGAL dan mengembalikan exit code != 0.

Pakai:
    python verifikasi_pustaka.py
"""

import csv
import html
import json
import pathlib
import re
import sys
import time
import unicodedata
import urllib.parse

import requests

HERE = pathlib.Path(__file__).parent
PDF_DIR = HERE / "pdf"
META_DIR = HERE / "metadata-only"

MAILTO = "research@stitek.ac.id"
USER_AGENT = f"TugasAkhir-LIMS/1.0 (mailto:{MAILTO}; Academic TA Research)"
BROWSER_UA = (
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
    "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
)
AKSES_TANGGAL = "2026-12-14"
AKSES_IEEE = "14 Dec. 2026"
MAX_PDF_BYTES = 95 * 1024 * 1024  # 95 MB batas GitHub

# Daftar referensi terpilih (45 entri: 41 jurnal/prosiding + 4 standar/pedoman resmi).
# Urutan di sini TIDAK menentukan nomor IEEE; nomor ditetapkan saat build proposal
# berdasarkan urutan kemunculan pertama di naskah.
TERPILIH = [
    # 1. LIMS Review, Implementation, Challenges & Open-Source / Cloud LIMS
    {
        "doi": "10.1093/gigascience/gix025",
        "topik": "open-source-lims",
        "jenis": "jurnal",
        "sinta_scopus": "Scopus Q1",
        "kw_file": "metalims-open-source",
        "dipakai_di": "Latar Belakang; Tinjauan Literatur; SOTA",
    },
    {
        "doi": "10.1089/bio.2017.0014",
        "topik": "open-source-lims",
        "jenis": "jurnal",
        "sinta_scopus": "Scopus Q2",
        "kw_file": "baobab-open-source-lims",
        "dipakai_di": "Tinjauan Literatur; SOTA",
    },
    {
        "doi": "10.1186/s12911-024-02831-6",
        "topik": "lims-implementation",
        "jenis": "jurnal",
        "sinta_scopus": "Scopus Q2",
        "kw_file": "lims-timor-leste-challenges",
        "dipakai_di": "Latar Belakang; Tinjauan Literatur; SOTA",
    },
    {
        "doi": "10.3390/jmp3040022",
        "topik": "lims-multisite",
        "jenis": "jurnal",
        "sinta_scopus": "DOAJ",
        "kw_file": "multisite-lims-upscaling",
        "dipakai_di": "Latar Belakang; Tinjauan Literatur; SOTA",
    },
    {
        "doi": "10.7759/cureus.60714",
        "topik": "lims-review",
        "jenis": "jurnal",
        "sinta_scopus": "DOAJ",
        "kw_file": "lims-comprehensive-review",
        "dipakai_di": "Latar Belakang; Tinjauan Literatur",
    },
    {
        "doi": "10.1371/journal.pone.0320074",
        "topik": "lims-utilization",
        "jenis": "jurnal",
        "sinta_scopus": "Scopus Q1",
        "kw_file": "lims-utilization-assessment",
        "dipakai_di": "Latar Belakang; Tinjauan Literatur",
    },

    # 2. ISO/IEC 17025:2017, Akreditasi, & Data Integrity (ALCOA+, 21 CFR Part 11)
    {
        "url": "https://www.nist.gov/nvlap",
        "doi": "10.6028/NIST.HB.150-2020",
        "topik": "iso17025-standar",
        "jenis": "standar",
        "sinta_scopus": "-",
        "kw_file": "nist-hb150-iso17025",
        "dipakai_di": "Latar Belakang; Tinjauan Literatur",
    },
    {
        "url": "https://bsn.go.id/",
        "topik": "sni-iso17025-bsn",
        "jenis": "standar",
        "sinta_scopus": "-",
        "kw_file": "bsn-sni-iso17025",
        "dipakai_di": "Latar Belakang; Tinjauan Literatur",
        "manual_meta": {
            "key": "bsn2018",
            "judul": "SNI ISO/IEC 17025:2017 Persyaratan Umum Kompetensi Laboratorium Pengujian dan Laboratorium Kalibrasi",
            "penulis": ["Badan Standardisasi Nasional"],
            "tahun": 2018,
            "jurnal": "Badan Standardisasi Nasional (BSN)",
            "penerbit": "Badan Standardisasi Nasional",
            "abstrak": (
                "Adopsi identik standar internasional ISO/IEC 17025:2017 sebagai Standar Nasional "
                "Indonesia (SNI) yang menjadi acuan Komite Akreditasi Nasional (KAN) dalam menilai "
                "kompetensi, ketidakberpihakan, pengendalian rekaman teknis (klausul 7.5), pengendalian "
                "data dan manajemen informasi (klausul 7.11), serta sistem manajemen mutu laboratorium "
                "pengujian dan kalibrasi di Indonesia."
            ),
        },
    },
    {
        "url": "https://www.fda.gov/media/119267/download",
        "topik": "data-integrity-fda",
        "jenis": "laporan",
        "sinta_scopus": "-",
        "kw_file": "fda-data-integrity-cgmp",
        "dipakai_di": "Latar Belakang; Tinjauan Literatur",
        "manual_meta": {
            "key": "fda2018",
            "judul": "Data Integrity and Compliance With Drug CGMP: Questions and Answers — Guidance for Industry",
            "penulis": ["U.S. Food and Drug Administration"],
            "tahun": 2018,
            "jurnal": "U.S. Department of Health and Human Services, Food and Drug Administration (FDA)",
            "penerbit": "U.S. Food and Drug Administration",
            "pdf_url": "https://www.fda.gov/media/119267/download",
            "abstrak": (
                "Pedoman resmi FDA mengenai integritas data laboratorium dan sistem komputerisasi "
                "tervalidasi (21 CFR Part 11), mencakup prinsip ALCOA (Attributable, Legible, "
                "Contemporaneous, Original, Accurate), jejak audit elektronik, pelestarian data mentah, "
                "dan pencegahan perubahan data tidak sah."
            ),
        },
    },
    {
        "url": "https://assets.publishing.service.gov.uk/media/5aa2b9ede5274a3e391e37f3/MHRA_GxP_data_integrity_guide_March_edited_Final.pdf",
        "topik": "data-integrity-mhra",
        "jenis": "laporan",
        "sinta_scopus": "-",
        "kw_file": "mhra-gxp-data-integrity",
        "dipakai_di": "Latar Belakang; Tinjauan Literatur",
        "manual_meta": {
            "key": "mhra2018",
            "judul": "'GXP' Data Integrity Guidance and Definitions",
            "penulis": ["Medicines and Healthcare products Regulatory Agency"],
            "tahun": 2018,
            "jurnal": "UK Medicines and Healthcare products Regulatory Agency (MHRA)",
            "penerbit": "MHRA",
            "pdf_url": "https://assets.publishing.service.gov.uk/media/5aa2b9ede5274a3e391e37f3/MHRA_GxP_data_integrity_guide_March_edited_Final.pdf",
            "abstrak": (
                "Pedoman MHRA mengenai tata kelola integritas data GxP sepanjang siklus hidup data, "
                "mencakup ALCOA+, pengendalian sistem komputerisasi, definisi data mentah dan metadata, "
                "review jejak audit, serta mitigasi risiko sistem hibrida."
            ),
        },
    },
    {
        "doi": "10.3390/standards3010006",
        "topik": "iso17025-fmea",
        "jenis": "jurnal",
        "sinta_scopus": "DOAJ",
        "kw_file": "fmea-iso17025-lab",
        "dipakai_di": "Tinjauan Literatur",
    },
    {
        "doi": "10.1007/s00769-023-01540-3",
        "topik": "iso17025-risk",
        "jenis": "jurnal",
        "sinta_scopus": "Scopus Q2",
        "kw_file": "lab-risk-management",
        "dipakai_di": "Latar Belakang; Tinjauan Literatur",
    },
    {
        "doi": "10.1186/s12913-020-05934-8",
        "topik": "iso17025-impact",
        "jenis": "jurnal",
        "sinta_scopus": "Scopus Q1",
        "kw_file": "iso17025-accreditation-impact",
        "dipakai_di": "Latar Belakang; Tinjauan Literatur",
    },
    {
        "doi": "10.30574/wjaets.2025.17.2.1499",
        "topik": "data-integrity-audit-trail",
        "jenis": "jurnal",
        "sinta_scopus": "-",
        "kw_file": "cfr-part11-audit-trail",
        "dipakai_di": "Tinjauan Literatur",
    },

    # 3. Integrasi Instrumen, Kromatografi Gas (GC), & Manajemen Data Lab
    {
        "doi": "10.1016/j.jcoa.2024.100151",
        "topik": "instrument-gc",
        "jenis": "jurnal",
        "sinta_scopus": "Scopus Q2",
        "kw_file": "automated-gcms-performance",
        "dipakai_di": "Tinjauan Literatur",
    },
    {
        "doi": "10.1016/j.chroma.2017.04.052",
        "topik": "instrument-gc-processing",
        "jenis": "jurnal",
        "sinta_scopus": "Scopus Q1",
        "kw_file": "gcms-data-processing",
        "dipakai_di": "Tinjauan Literatur",
    },
    {
        "doi": "10.1177/2211068216680331",
        "topik": "instrument-les-bpms",
        "jenis": "jurnal",
        "sinta_scopus": "Scopus Q2",
        "kw_file": "les-bpms-lab-automation",
        "dipakai_di": "Tinjauan Literatur; SOTA",
    },
    {
        "doi": "10.1093/database/baz004",
        "topik": "lims-data-integration",
        "jenis": "jurnal",
        "sinta_scopus": "Scopus Q1",
        "kw_file": "distributed-lims-integration",
        "dipakai_di": "Tinjauan Literatur; SOTA",
    },

    # 4. Kesalahan Transkripsi Manual & Penurunan Turnaround Time (TAT)
    {
        "doi": "10.2147/oaem.s155988",
        "topik": "tat-reduction",
        "jenis": "jurnal",
        "sinta_scopus": "Scopus Q2",
        "kw_file": "lab-tat-reduction",
        "dipakai_di": "Latar Belakang; Tinjauan Literatur",
    },
    {
        "doi": "10.1136/bmjoq-2021-001538",
        "topik": "tat-barcode-workflow",
        "jenis": "jurnal",
        "sinta_scopus": "Scopus Q2",
        "kw_file": "tat-barcode-improvement",
        "dipakai_di": "Latar Belakang; Tinjauan Literatur",
    },
    {
        "doi": "10.7759/cureus.80038",
        "topik": "tat-lean-six-sigma",
        "jenis": "jurnal",
        "sinta_scopus": "DOAJ",
        "kw_file": "lean-six-sigma-lab-tat",
        "dipakai_di": "Latar Belakang; Tinjauan Literatur",
    },

    # 5. Manajemen Inventori Laboratorium (FEFO, Barcode, RFID)
    {
        "doi": "10.1371/journal.pone.0336412",
        "topik": "lab-inventory-barcode",
        "jenis": "jurnal",
        "sinta_scopus": "Scopus Q1",
        "kw_file": "lime-lab-inventory",
        "dipakai_di": "Tinjauan Literatur; SOTA",
    },
    {
        "doi": "10.51903/dn7ejk03",
        "topik": "chem-lab-inventory",
        "jenis": "jurnal",
        "sinta_scopus": "DOAJ",
        "kw_file": "chemical-lab-inventory-prototype",
        "dipakai_di": "Tinjauan Literatur; SOTA",
    },
    {
        "doi": "10.56397/fms.2024.06.07",
        "topik": "rfid-inventory-roi",
        "jenis": "jurnal",
        "sinta_scopus": "-",
        "kw_file": "rfid-inventory-roi",
        "dipakai_di": "Tinjauan Literatur",
    },

    # 6. Alur Persetujuan Berjenjang, RBAC, & LDAP
    {
        "doi": "10.1109/access.2019.2947377",
        "topik": "workflow-rbac",
        "jenis": "jurnal",
        "sinta_scopus": "Scopus Q1",
        "kw_file": "dynamic-workflow-rbac",
        "dipakai_di": "Tinjauan Literatur; SOTA",
    },
    {
        "doi": "10.3390/info17010046",
        "topik": "approval-workflow",
        "jenis": "jurnal",
        "sinta_scopus": "Scopus Q2",
        "kw_file": "document-approval-workflow",
        "dipakai_di": "Tinjauan Literatur; SOTA",
    },

    # 7. Laboratory 4.0 & Asisten AI di Laboratorium
    {
        "doi": "10.1177/18479790251385743",
        "topik": "lims-40",
        "jenis": "jurnal",
        "sinta_scopus": "Scopus Q2",
        "kw_file": "lims-40-testing-labs",
        "dipakai_di": "Latar Belakang; Tinjauan Literatur; SOTA",
    },
    {
        "doi": "10.1109/ISPCE61193.2024.10555032",
        "topik": "lims-40-industry50",
        "jenis": "prosiding",
        "sinta_scopus": "Scopus",
        "kw_file": "lims-40-industry50-ispce",
        "dipakai_di": "Tinjauan Literatur; SOTA",
    },
    {
        "doi": "10.3390/app15137387",
        "topik": "ai-intelligent-lab",
        "jenis": "jurnal",
        "sinta_scopus": "Scopus Q2",
        "kw_file": "ai-intelligent-laboratory",
        "dipakai_di": "Tinjauan Literatur",
    },

    # 8. Metodologi Prototyping, SUS, Evolusi Skema Basis Data
    {
        "doi": "10.1007/s10664-023-10331-w",
        "topik": "prototyping",
        "jenis": "jurnal",
        "sinta_scopus": "Scopus Q1",
        "kw_file": "empirical-prototyping-model",
        "dipakai_di": "Tujuan Penelitian; Tinjauan Literatur",
    },
    {
        "doi": "10.1080/10447318.2018.1455307",
        "topik": "sus-benchmark",
        "jenis": "jurnal",
        "sinta_scopus": "Scopus Q1",
        "kw_file": "sus-past-present-future",
        "dipakai_di": "Tujuan Penelitian; Tinjauan Literatur",
    },
    {
        "doi": "10.3390/s26020679",
        "topik": "sus-usability-testing",
        "jenis": "jurnal",
        "sinta_scopus": "Scopus Q1",
        "kw_file": "sus-usability-prototype",
        "dipakai_di": "Tinjauan Literatur",
    },
    {
        "doi": "10.1109/tkde.2024.3362273",
        "topik": "schema-evolution",
        "jenis": "jurnal",
        "sinta_scopus": "Scopus Q1",
        "kw_file": "relational-schema-evolution",
        "dipakai_di": "Tinjauan Literatur",
    },

    # 9. Jurnal Nasional Indonesia Terindeks Sinta (13 entri terverifikasi)
    {
        "doi": "10.31153/js.v24i1.966",
        "topik": "sinta-iso17025-risk",
        "jenis": "jurnal",
        "sinta_scopus": "Sinta 2",
        "kw_file": "bsn-manajemen-risiko-17025",
        "dipakai_di": "Latar Belakang; Tinjauan Literatur",
    },
    {
        "doi": "10.56705/ijodas.v4i2.72",
        "topik": "sinta-fefo-inventory",
        "jenis": "jurnal",
        "sinta_scopus": "Sinta 2",
        "kw_file": "fefo-inventory-monitoring",
        "dipakai_di": "Tinjauan Literatur; SOTA",
    },
    {
        "doi": "10.31937/si.v13i1.2678",
        "topik": "sinta-lims-iso17025",
        "jenis": "jurnal",
        "sinta_scopus": "Sinta 3",
        "kw_file": "adopsi-iso17025-lims",
        "dipakai_di": "Latar Belakang; Tinjauan Literatur; SOTA",
    },
    {
        "doi": "10.14421/jiska.2020.51-02",
        "topik": "sinta-lims-tas",
        "jenis": "jurnal",
        "sinta_scopus": "Sinta 3",
        "kw_file": "perancangan-lims-tas",
        "dipakai_di": "Latar Belakang; Tinjauan Literatur; SOTA",
    },
    {
        "doi": "10.31153/instrumentasi.v45i2.285",
        "topik": "sinta-lims-bsn",
        "jenis": "jurnal",
        "sinta_scopus": "Sinta 3",
        "kw_file": "penerapan-lims-snsu-bsn",
        "dipakai_di": "Latar Belakang; Tinjauan Literatur; SOTA",
    },
    {
        "doi": "10.24167/sisforma.v9i2.4359",
        "topik": "sinta-integrated-lims",
        "jenis": "jurnal",
        "sinta_scopus": "Sinta 3",
        "kw_file": "integrated-lims-sisforma",
        "dipakai_di": "Tinjauan Literatur; SOTA",
    },
    {
        "doi": "10.33019/jurnalecotipe.v8i1.1922",
        "topik": "sinta-inventory-barcode",
        "jenis": "jurnal",
        "sinta_scopus": "Sinta 3",
        "kw_file": "inventory-barcode-lab",
        "dipakai_di": "Tinjauan Literatur",
    },
    {
        "doi": "10.33395/sinkron.v7i4.11755",
        "topik": "sinta-blackbox-sus",
        "jenis": "jurnal",
        "sinta_scopus": "Sinta 3",
        "kw_file": "blackbox-sus-sinkron",
        "dipakai_di": "Tujuan Penelitian; Tinjauan Literatur",
    },
    {
        "doi": "10.36040/jati.v9i4.14067",
        "topik": "sinta-testing-levels",
        "jenis": "jurnal",
        "sinta_scopus": "Sinta 4",
        "kw_file": "pengujian-web-jati",
        "dipakai_di": "Tinjauan Literatur",
    },
    {
        "doi": "10.33022/ijcs.v14i1.4630",
        "topik": "sinta-usability-ui",
        "jenis": "jurnal",
        "sinta_scopus": "Sinta 4",
        "kw_file": "evaluasi-usability-ijcs",
        "dipakai_di": "Tinjauan Literatur",
    },
    {
        "doi": "10.23960/jitet.v14i1.8193",
        "topik": "sinta-blackbox-sus-warehouse",
        "jenis": "jurnal",
        "sinta_scopus": "Sinta 5",
        "kw_file": "blackbox-sus-warehouse",
        "dipakai_di": "Tujuan Penelitian; Tinjauan Literatur",
    },
    {
        "doi": "10.37277/stch.v30i1.499",
        "topik": "sinta-gc-komunikasi",
        "jenis": "jurnal",
        "sinta_scopus": "Sinta 5",
        "kw_file": "komunikasi-data-gc-sainstech",
        "dipakai_di": "Latar Belakang; Tinjauan Literatur; SOTA",
    },
    {
        "doi": "10.31004/riggs.v5i2.12100",
        "topik": "sinta-sil-tat",
        "jenis": "jurnal",
        "sinta_scopus": "Sinta 5",
        "kw_file": "sil-turnaround-time-riggs",
        "dipakai_di": "Latar Belakang; Tinjauan Literatur",
    },
]

# Koreksi metadata cacat dari sisi penerbit (auditable).
KOREKSI = {}


def bersih(s):
    return re.sub(r"\s+", " ", re.sub(r"<[^>]+>", " ", html.unescape(str(s or "")))).strip()


def decode_openalex_abstract(inv_idx):
    if not isinstance(inv_idx, dict):
        return ""
    pos = {}
    for word, idxs in inv_idx.items():
        for i in idxs:
            pos[i] = word
    return " ".join(pos[k] for k in sorted(pos)).strip()


def fetch_csl(doi):
    r = requests.get(
        f"https://doi.org/{doi}",
        headers={"Accept": "application/vnd.citationstyles.csl+json", "User-Agent": USER_AGENT},
        timeout=25,
    )
    r.raise_for_status()
    return r.json()


def fetch_openalex(doi):
    try:
        u = f"https://api.openalex.org/works/https://doi.org/{urllib.parse.quote(doi)}?mailto={MAILTO}"
        r = requests.get(u, headers={"User-Agent": USER_AGENT}, timeout=20)
        if r.status_code == 200:
            return r.json()
    except Exception:
        pass
    return {}


def fetch_unpaywall(doi):
    try:
        u = f"https://api.unpaywall.org/v2/{urllib.parse.quote(doi)}?email={MAILTO}"
        r = requests.get(u, headers={"User-Agent": USER_AGENT}, timeout=20)
        if r.status_code == 200:
            return r.json()
    except Exception:
        pass
    return {}


def fetch_crossref(doi):
    try:
        u = f"https://api.crossref.org/works/{urllib.parse.quote(doi)}?mailto={MAILTO}"
        r = requests.get(u, headers={"User-Agent": USER_AGENT}, timeout=20)
        if r.status_code == 200:
            return r.json().get("message", {})
    except Exception:
        pass
    return {}


def fetch_doaj_by_doi(doi):
    try:
        u = f"https://doaj.org/api/search/articles/doi:{urllib.parse.quote(doi)}?pageSize=1"
        r = requests.get(u, headers={"User-Agent": USER_AGENT}, timeout=20)
        if r.status_code == 200:
            res = r.json().get("results") or []
            return res[0] if res else {}
    except Exception:
        pass
    return {}


def penulis_bersih(d, doi):
    buang = (KOREKSI.get(doi) or {}).get("buang_penulis_mengandung")
    out = []
    for a in d.get("author") or d.get("institution") or []:
        teks = " ".join(str(a.get(k, "")) for k in ("family", "given", "literal", "name"))
        if buang and buang.lower() in teks.lower():
            continue
        out.append(a)
    return out


def nama(a):
    if "family" in a:
        given = (a.get("given") or "").strip(" -")
        return f"{a.get('family', '')}, {given}".strip(", ")
    return a.get("literal", "") or a.get("name", "")


def ieee_nama(a):
    if "family" not in a:
        return (a.get("literal") or a.get("name") or "").strip()
    fam = (a.get("family") or "").strip()
    given = (a.get("given") or "").strip(" -")
    inisial = " ".join(f"{p[0]}." for p in given.replace(".", " ").split() if p)
    return f"{inisial} {fam}".strip()


def tahun_csl(d):
    for k in ("issued", "published-print", "published-online", "created"):
        dp = (d.get(k) or {}).get("date-parts")
        if dp and dp[0] and dp[0][0]:
            return int(dp[0][0])
    return None


def ascii_slug(s):
    s = unicodedata.normalize("NFKD", str(s or "")).encode("ascii", "ignore").decode()
    return "".join(c for c in s.lower() if c.isalnum())


def base_key(pen_list, yr, fallback_key=None):
    if fallback_key:
        return fallback_key
    fam = "anon"
    if pen_list:
        p0 = pen_list[0]
        fam = p0.get("family") or p0.get("literal") or p0.get("name") or "anon"
        # Untuk organisasi seperti NIST, pakai akronim jika panjang
        if "acronym" in p0 and p0["acronym"]:
            fam = p0["acronym"][0]
    slug = ascii_slug(fam) or "anon"
    return f"{slug}{yr or ''}"


def first_author_slug(pen_list, fallback="anon"):
    if not pen_list:
        return fallback
    p0 = pen_list[0]
    if "acronym" in p0 and p0["acronym"]:
        return ascii_slug(p0["acronym"][0]) or fallback
    fam = p0.get("family") or p0.get("literal") or p0.get("name") or fallback
    slug = ascii_slug(fam)
    return slug[:24] or fallback


def ke_ieee(d, doi, url, pen_list, jenis):
    nm = [ieee_nama(a) for a in pen_list] or ["Anonim"]
    if len(nm) == 1:
        orang = nm[0]
    elif len(nm) == 2:
        orang = f"{nm[0]} and {nm[1]}"
    else:
        orang = ", ".join(nm[:-1]) + f", and {nm[-1]}"

    judul = bersih(d.get("title")).rstrip(".")
    venue = bersih(d.get("container-title") or d.get("publisher"))
    yr = tahun_csl(d)

    ekor = []
    if venue:
        ekor.append(f"*{venue}*")
    if d.get("volume"):
        ekor.append(f"vol. {bersih(d['volume'])}")
    if d.get("issue"):
        ekor.append(f"no. {bersih(d['issue'])}")
    if d.get("page"):
        hal = bersih(d["page"]).replace("-", "–")
        ekor.append(f"pp. {hal}" if "–" in hal else f"p. {hal}")
    if yr:
        ekor.append(str(yr))
    if doi:
        ekor.append(f"doi: {doi}")
    elif url:
        ekor.append(f"[Online]. Available: {url}. [Accessed: {AKSES_IEEE}]")

    return f'{orang}, "{judul}," ' + ", ".join(ekor) + "."


def ke_bib(d, doi, url, key, pen_list, jenis):
    pen = " and ".join(nama(a) for a in pen_list) or "Anonim"
    entry_type = {
        "jurnal": "article",
        "prosiding": "inproceedings",
        "buku": "book",
        "standar": "techreport",
        "laporan": "techreport",
    }.get(jenis, "misc")
    venue_key = "booktitle" if jenis == "prosiding" else ("institution" if jenis in ("standar", "laporan") else "journal")
    f = [
        f"  author    = {{{pen}}}",
        f"  title     = {{{bersih(d.get('title'))}}}",
    ]
    venue = bersih(d.get("container-title") or d.get("publisher"))
    if venue:
        f.append(f"  {venue_key:<9} = {{{venue}}}")
    f.append(f"  year      = {{{tahun_csl(d)}}}")
    for bib, src in (("volume", "volume"), ("number", "issue"), ("pages", "page")):
        if d.get(src):
            f.append(f"  {bib:<9} = {{{bersih(d[src])}}}")
    if d.get("publisher"):
        f.append(f"  publisher = {{{bersih(d['publisher'])}}}")
    if doi:
        f.append(f"  doi       = {{{doi}}}")
    f.append(f"  url       = {{{url}}}")
    return f"@{entry_type}{{" + key + ",\n" + ",\n".join(f) + "\n}\n"


def ke_ris(d, doi, url, pen_list, jenis):
    ty = {"jurnal": "JOUR", "prosiding": "CONF", "buku": "BOOK", "standar": "STD", "laporan": "RPRT"}.get(jenis, "GEN")
    b = [f"TY  - {ty}"]
    for a in pen_list:
        b.append(f"AU  - {nama(a)}")
    venue = bersih(d.get("container-title") or d.get("publisher"))
    b += [f"TI  - {bersih(d.get('title'))}"]
    if venue:
        b.append(f"JO  - {venue}")
    b.append(f"PY  - {tahun_csl(d)}")
    for tag, src in (("VL", "volume"), ("IS", "issue"), ("SP", "page")):
        if d.get(src):
            b.append(f"{tag}  - {bersih(d[src])}")
    if d.get("publisher"):
        b.append(f"PB  - {bersih(d['publisher'])}")
    if doi:
        b.append(f"DO  - {doi}")
    b += [f"UR  - {url}", "ER  - ", ""]
    return "\n".join(b)


def try_download_pdf(urls, dest_path):
    """Coba unduh PDF legal dari daftar URL kandidat; validasi header %PDF- & batas 95 MB."""
    tried = []
    for u in urls:
        if not u:
            continue
        for ua in (BROWSER_UA, USER_AGENT):
            try:
                r = requests.get(
                    u,
                    headers={"User-Agent": ua, "Accept": "application/pdf,*/*;q=0.8"},
                    timeout=35,
                    allow_redirects=True,
                )
                ctype = r.headers.get("Content-Type", "")
                head = r.content[:8]
                if r.status_code == 200 and head.startswith(b"%PDF-") and len(r.content) > 1000:
                    if len(r.content) > MAX_PDF_BYTES:
                        tried.append({"url": u, "status": r.status_code, "note": f"Excluded >95MB ({len(r.content)} bytes)"})
                        continue
                    dest_path.write_bytes(r.content)
                    return True, u, tried
                tried.append({"url": u, "status": r.status_code, "ctype": ctype, "head": repr(head[:8])})
                # Jika 403/404, coba UA kedua tidak perlu kalau sama-sama 404
                if r.status_code == 404:
                    break
            except Exception as e:
                tried.append({"url": u, "error": f"{type(e).__name__}: {str(e)[:80]}"})
                break
    return False, "", tried


def main():
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    PDF_DIR.mkdir(parents=True, exist_ok=True)
    META_DIR.mkdir(parents=True, exist_ok=True)

    raw_items = []
    gagal = []

    for idx, spec in enumerate(TERPILIH, 1):
        doi = spec.get("doi", "").strip()
        explicit_url = spec.get("url", "").strip()
        topik = spec["topik"]
        jenis = spec["jenis"]

        if doi:
            try:
                d = fetch_csl(doi)
            except Exception as e:
                gagal.append((doi, topik, f"{type(e).__name__}: {e}"))
                print(f"GAGAL  {doi:<40} {e}")
                continue

            oa_data = fetch_openalex(doi)
            uw_data = fetch_unpaywall(doi)
            cr_data = {}
            doaj_data = {}

            abstrak = decode_openalex_abstract(oa_data.get("abstract_inverted_index"))
            if not abstrak:
                cr_data = fetch_crossref(doi)
                abstrak = bersih(cr_data.get("abstract", ""))
            if not abstrak:
                doaj_data = fetch_doaj_by_doi(doi)
                abstrak = bersih((doaj_data.get("bibjson") or {}).get("abstract", ""))

            pen_list = penulis_bersih(d, doi)
            yr = tahun_csl(d)
            url = f"https://doi.org/{doi}"
            metode = "doi_csl"

            cand_pdfs = []
            best_uw = uw_data.get("best_oa_location") or {}
            if best_uw.get("url_for_pdf"):
                cand_pdfs.append(best_uw["url_for_pdf"])
            best_oa = oa_data.get("best_oa_location") or {}
            if best_oa.get("pdf_url"):
                cand_pdfs.append(best_oa["pdf_url"])
            for loc in uw_data.get("oa_locations") or []:
                if loc.get("url_for_pdf"):
                    cand_pdfs.append(loc["url_for_pdf"])
            if doaj_data:
                for l in (doaj_data.get("bibjson") or {}).get("link") or []:
                    if l.get("url") and ("pdf" in str(l.get("content_type", "")).lower() or "pdf" in l["url"].lower()):
                        cand_pdfs.append(l["url"])
            # NIST DOI PDF fallback
            if doi.startswith("10.6028/NIST.HB."):
                cand_pdfs.append(f"https://nvlpubs.nist.gov/nistpubs/hb/{doi.split('/')[-1]}.pdf")
            # Deduplicate preserving order
            cand_pdfs = list(dict.fromkeys(cand_pdfs))
            unpaywall_is_oa = bool(uw_data.get("is_oa") or (oa_data.get("open_access") or {}).get("is_oa"))

            raw_items.append(
                {
                    "spec": spec,
                    "csl": d,
                    "doi": doi,
                    "url": url,
                    "metode": metode,
                    "pen_list": pen_list,
                    "tahun": yr,
                    "abstrak": abstrak,
                    "cand_pdfs": cand_pdfs,
                    "unpaywall_is_oa": unpaywall_is_oa,
                    "api_raw": {
                        "openalex_oa": oa_data.get("open_access"),
                        "unpaywall_is_oa": uw_data.get("is_oa"),
                        "unpaywall_best": best_uw,
                    },
                }
            )
            print(f"RESOLVE [{idx:02d}] OK   {doi:<38} ({yr}) {bersih(d.get('title'))[:52]}", flush=True)
            time.sleep(0.3)
        else:
            # Non-DOI resmi: verifikasi HTTP 200
            mm = spec["manual_meta"]
            try:
                r = requests.get(explicit_url, headers={"User-Agent": BROWSER_UA}, timeout=25, allow_redirects=True)
                if r.status_code != 200:
                    raise RuntimeError(f"HTTP {r.status_code}")
            except Exception as e:
                gagal.append((explicit_url, topik, f"{type(e).__name__}: {e}"))
                print(f"GAGAL  {explicit_url:<40} {e}")
                continue

            d = {
                "title": mm["judul"],
                "container-title": mm["jurnal"],
                "publisher": mm["penerbit"],
                "issued": {"date-parts": [[mm["tahun"]]]},
            }
            pen_list = [{"literal": p} for p in mm["penulis"]]
            cand_pdfs = [mm["pdf_url"]] if mm.get("pdf_url") else []
            raw_items.append(
                {
                    "spec": spec,
                    "csl": d,
                    "doi": "",
                    "url": explicit_url,
                    "metode": "url_http_200",
                    "pen_list": pen_list,
                    "tahun": mm["tahun"],
                    "abstrak": mm["abstrak"],
                    "cand_pdfs": cand_pdfs,
                    "unpaywall_is_oa": bool(cand_pdfs),
                    "api_raw": {"http_status": 200, "verified_url": explicit_url},
                }
            )
            print(f"RESOLVE [{idx:02d}] 200  {explicit_url[:38]:<38} ({mm['tahun']}) {mm['judul'][:52]}", flush=True)

    # Deduplikasi kunci <penulis1><tahun>[a-z]
    base_counts = {}
    for item in raw_items:
        bk = base_key(item["pen_list"], item["tahun"], item["spec"].get("manual_meta", {}).get("key"))
        item["base_key"] = bk
        base_counts[bk] = base_counts.get(bk, 0) + 1

    seen_suffix = {}
    for item in raw_items:
        bk = item["base_key"]
        if base_counts[bk] == 1:
            item["key"] = bk
        else:
            idx_c = seen_suffix.get(bk, 0)
            seen_suffix[bk] = idx_c + 1
            item["key"] = f"{bk}{chr(ord('a') + idx_c)}"

    # Unduh PDF OA legal & tulis metadata-only JSON
    bib_all, ris_all, tabel, csv_rows = [], [], [], []

    for no, item in enumerate(raw_items, 1):
        spec = item["spec"]
        d = item["csl"]
        key = item["key"]
        doi = item["doi"]
        url = item["url"]
        yr = item["tahun"]
        pen_list = item["pen_list"]
        pen_str = [nama(a) for a in pen_list]
        judul = bersih(d.get("title"))
        venue = bersih(d.get("container-title") or d.get("publisher"))
        penerbit = bersih(d.get("publisher"))

        p1_slug = first_author_slug(pen_list, fallback=key)
        pdf_name = f"{yr}_{p1_slug}_{spec['kw_file']}.pdf"
        pdf_path = PDF_DIR / pdf_name

        # Jika sudah ada file valid di disk, pertahankan agar deterministik & cepat; jika belum, unduh
        if pdf_path.exists() and pdf_path.stat().st_size > 1000 and pdf_path.read_bytes()[:5] == b"%PDF-":
            pdf_ok, used_pdf_url, tried = True, "(cached local valid PDF)", []
        else:
            pdf_ok, used_pdf_url, tried = try_download_pdf(item["cand_pdfs"], pdf_path)
            if not pdf_ok and pdf_path.exists():
                pdf_path.unlink()

        if pdf_ok:
            pdf_rel = f"pdf/{pdf_name}"
            file_col = pdf_rel
            oa_bool = True
            oa_label = "Ya"
            # Hapus file metadata-only lama jika sebelumnya gagal lalu kini berhasil
            old_meta = META_DIR / f"{key}.json"
            if old_meta.exists():
                old_meta.unlink()
        else:
            pdf_rel = ""
            file_col = f"metadata-only/{key}.json"
            oa_bool = False
            oa_label = "Tidak"
            reason = (
                "Closed access (Unpaywall is_oa=False, tidak ada PDF OA legal)"
                if not item["unpaywall_is_oa"]
                else "Status OA tercatat di indeks, tetapi unduhan otomatis PDF gagal/diblokir penerbit (non-%PDF- atau 403/404)"
            )
            meta_payload = {
                "key": key,
                "doi": doi,
                "url": url,
                "judul": judul,
                "penulis": pen_str,
                "tahun": yr,
                "venue": venue,
                "penerbit": penerbit,
                "jenis": spec["jenis"],
                "sinta_scopus": spec["sinta_scopus"],
                "unpaywall_is_oa": item["unpaywall_is_oa"],
                "reason_non_oa": reason,
                "abstrak_verbatim": item["abstrak"],
                "checked_pdf_urls": tried,
                "api_raw": item["api_raw"],
                "akses_terakhir": AKSES_TANGGAL,
            }
            (META_DIR / f"{key}.json").write_text(
                json.dumps(meta_payload, indent=1, ensure_ascii=False), encoding="utf-8"
            )

        ieee_str = ke_ieee(d, doi, url, pen_list, spec["jenis"])
        bib_all.append(ke_bib(d, doi, url, key, pen_list, spec["jenis"]))
        ris_all.append(ke_ris(d, doi, url, pen_list, spec["jenis"]))

        tabel.append(
            {
                "key": key,
                "doi": doi or url,
                "url": url,
                "topik": spec["topik"],
                "judul": judul,
                "penulis": pen_str,
                "tahun": yr,
                "jurnal": venue,
                "penerbit": penerbit,
                "jenis": spec["jenis"],
                "sinta_scopus": spec["sinta_scopus"],
                "oa": oa_bool,
                "pdf_file": pdf_rel,
                "ieee": ieee_str,
                "dikoreksi": doi in KOREKSI,
                "metode_verifikasi": item["metode"],
                "akses_terakhir": AKSES_TANGGAL,
            }
        )

        csv_rows.append(
            [
                no,
                key,
                judul,
                "; ".join(pen_str),
                yr,
                venue,
                spec["jenis"],
                doi,
                url,
                oa_label,
                file_col,
                spec["sinta_scopus"],
                spec["dipakai_di"],
            ]
        )
        tag = f"PDF OK ({pdf_name})" if pdf_ok else f"META-ONLY ({key}.json)"
        print(f"OUT [{no:02d}] {key:<22} | {spec['jenis']:<9} | {spec['sinta_scopus']:<9} | {tag}", flush=True)

    (HERE / "referensi.bib").write_text("".join(bib_all), encoding="utf-8")
    (HERE / "referensi.ris").write_text("".join(ris_all), encoding="utf-8")
    (HERE / "terverifikasi.json").write_text(
        json.dumps(tabel, indent=1, ensure_ascii=False), encoding="utf-8"
    )
    with open(HERE / "index.csv", "w", encoding="utf-8", newline="") as f:
        w = csv.writer(f)
        w.writerow(["no", "kunci", "judul", "penulis", "tahun", "venue", "jenis", "DOI", "URL", "OA?", "file", "sinta/scopus", "dipakai_di"])
        w.writerows(csv_rows)

    # Bersihkan berkas sisa di pdf/ dan metadata-only/ yang tidak termasuk dalam hasil verifikasi terkini
    valid_pdfs = {pathlib.Path(r["pdf_file"]).name for r in tabel if r["pdf_file"]}
    for p in PDF_DIR.glob("*.pdf"):
        if p.name not in valid_pdfs:
            p.unlink()
    valid_metas = {f"{r['key']}.json" for r in tabel if not r["pdf_file"]}
    for p in META_DIR.glob("*.json"):
        if p.name not in valid_metas:
            p.unlink()

    jp = sum(1 for r in tabel if r["jenis"] in ("jurnal", "prosiding"))
    sinta_cnt = sum(1 for r in tabel if str(r["sinta_scopus"]).startswith("Sinta"))
    pdf_cnt = sum(1 for r in tabel if r["oa"])
    meta_cnt = len(tabel) - pdf_cnt
    print(f"\nRINGKASAN: {len(tabel)} terverifikasi, {len(gagal)} gagal.")
    print(f"  Jurnal/Prosiding : {jp}/{len(tabel)} ({jp*100/len(tabel):.1f}%)")
    print(f"  Jurnal Sinta     : {sinta_cnt}")
    print(f"  OA PDF diunduh   : {pdf_cnt}")
    print(f"  Metadata-only    : {meta_cnt}")
    for id_, tp, e in gagal:
        print(f"  GAGAL: {id_} ({tp}) -> {e}")
    if gagal:
        sys.exit(1)


if __name__ == "__main__":
    main()
