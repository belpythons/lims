// Membangun docs/tugas-akhir/Draft_Laporan_TA_Belva_202312066.docx (Bab I–III).
// Format: Buku Panduan Tugas Akhir STITEK Bontang revisi 2021 — A4, Times New Roman 12,
// spasi 2 (tabel dan daftar pustaka spasi 1), margin atas/kiri 4 cm, bawah/kanan 3 cm,
// sitasi IEEE bernomor menurut urutan kemunculan pertama.
// Seluruh rujukan: terbit 2024–2026, akses terbuka, diperiksa melalui OpenAlex/naskah penerbit.
// Jalankan: node docs/tugas-akhir/laporan/build_laporan_docx.js
const fs = require("fs");
const path = require("path");
const {
  Document, Packer, Paragraph, TextRun, AlignmentType, Table, TableRow, TableCell,
  WidthType, BorderStyle, ShadingType, LevelFormat, PageBreak, Footer, PageNumber,
  VerticalAlign, HeadingLevel, TableOfContents, NumberFormat, ImageRun, LineRuleType,
} = require("docx");

const ROOT = path.join(__dirname, "..");
const OUT = path.join(ROOT, "Draft_Laporan_TA_Belva_202312066.docx");

// ---------- Rujukan (semua akses terbuka, 2024–2026) ----------
const J = (ieee) => ({ jenis: "jurnal", ieee });
const REF = {
  oakley2025: J('T. Oakley *et al.*, "Implementation of a laboratory information management system (LIMS) for microbiology in Timor-Leste: challenges, mitigation strategies, and end-user experiences," *BMC Med. Inform. Decis. Mak.*, vol. 25, no. 1, Art. no. 32, 2025, doi: 10.1186/s12911-024-02831-6.'),
  klaytong2025: J('P. Klaytong *et al.*, "Assessment of utilization of automated systems and laboratory information management systems in clinical microbiology laboratories in Thailand," *PLOS ONE*, vol. 20, no. 3, Art. no. e0320074, 2025, doi: 10.1371/journal.pone.0320074.'),
  lam2025: J('K. K. W. Lam *et al.*, "Comparison of precision of a paperless electronic input method versus the conventional paper form in an andrology laboratory: a prospective study," *Basic Clin. Androl.*, vol. 35, no. 1, 2025, doi: 10.1186/s12610-024-00248-9.'),
  hazara2026: J('A. Hazara, R. Barmanray, R. Wang, M. Kyi, and S. Fourlanos, "Lost in transcription: frequency of inaccurate manually documented point-of-care blood glucose and ketone measures in hospital," *Endocrinol. Diabetes Metab.*, vol. 9, no. 3, Art. no. e70212, 2026, doi: 10.1002/edm2.70212.'),
  gokulakrishnan2024: J('D. S. P. Gokulakrishnan and S. Venkataraman, "Ensuring data integrity: best practices and strategies in pharmaceutical industry," *Intell. Pharm.*, vol. 3, no. 4, pp. 296–303, 2024, doi: 10.1016/j.ipha.2024.09.010.'),
  miller2025: J('R. Miller, S. H. M. Chan, H. Whelan, and J. Gregório, "A comparison of data quality frameworks: a review," *Big Data Cogn. Comput.*, vol. 9, no. 4, Art. no. 93, 2025, doi: 10.3390/bdcc9040093.'),
  kunharyanto2024: J('S. A. Kunharyanto, R. M. Brando, R. Mayasari, E. Kristiningrum, and A. T. Agtusia, "SNI ISO/IEC 17025:2017 implementation impact on testing laboratory," *J. Standardisasi*, vol. 26, no. 1, pp. 31–38, 2024, doi: 10.31153/js.v26i1.1016.'),
  otkhozoria2025: J('N. Otkhozoria, L. Petriashvili, T. Zhvania, and N. Lortkipanidze, "Information risk analysis in laboratories complying with ISO/IEC 17025 standard," *Int. Sci. J. Eng. Agric.*, vol. 4, no. 5, pp. 50–61, 2025, doi: 10.46299/j.isjea.20250405.05.'),
  yuen2025: J('N. H. Y. Yuen, C. H. J. Li, K. C.-M. Kwok, and R. Leung, "Laboratory information management system (LIMS) 4.0: a model to solve the current pain points for commercial electrical and electronic laboratories," *Int. J. Eng. Bus. Manag.*, vol. 17, 2025, doi: 10.1177/18479790251385743.'),
  prabhuvenkatesh2024: J('D. Prabhu Venkatesh, K. Ramalingam, P. Ramani, and D. Nallaswamy, "Laboratory information management systems in oral pathology: a comprehensive review," *Cureus*, vol. 16, no. 5, Art. no. e60714, 2024, doi: 10.7759/cureus.60714.'),
  hemani2025: J('Y. Hemani, K. Koch, O. Mendo Diaz, A. Bachofner, S. Baffelli, and D. Bleiner, "The openBIS digital platform for instrumentation and data workflow in the analytical laboratory," *CHIMIA*, vol. 79, no. 1–2, pp. 36–45, 2025, doi: 10.2533/chimia.2025.36.'),
  ayu2026: J('B. N. Ayu, R. Anggraini, and B. Hartono, "Dampak implementasi sistem informasi laboratorium terhadap efisiensi waktu tunggu (*turnaround time*) pelayanan rumah sakit: sebuah *literature review*," *RIGGS: J. Artif. Intell. Digit. Bus.*, vol. 5, no. 2, pp. 18314–18322, 2026, doi: 10.31004/riggs.v5i2.12100.'),
  pasaribu2024: J('M. M. Pasaribu and R. Febrian, "Laboratory information systems and staff performance optimization as a method to improve laboratory turnaround time," *J. Pendidik. Tambusai*, vol. 8, no. 1, pp. 9406–9415, 2024, doi: 10.31004/jptam.v8i1.13814.'),
  vanderveen2024: J('A. M. H. van der Veen, "Credible uncertainties for natural gas properties calculated from normalised natural gas composition data," *Methane*, vol. 4, no. 1, Art. no. 1, 2024, doi: 10.3390/methane4010001.'),
  pan2024: J('S. Pan *et al.*, "Characteristic evaluation of gas chromatography with different detectors for accurate determination of sulfur hexafluoride," *Molecules*, vol. 29, no. 4, Art. no. 787, 2024, doi: 10.3390/molecules29040787.'),
  koga2024: J('T. Koga and T. Miyawaki, "Evaluation of instrument performance for an automated identification and quantification system using gas chromatography-mass spectrometry with hydrogen dedicated ion source and hydrogen carrier gas," *J. Chromatogr. Open*, vol. 6, Art. no. 100151, 2024, doi: 10.1016/j.jcoa.2024.100151.'),
  garcia2024: J('W. García, "Detecting CSV file dialects by table uniformity measurement and data type inference," *Data Sci.*, vol. 7, no. 2, pp. 55–72, 2024, doi: 10.3233/DS-240062.'),
  fitrisia2025: J('Y. Fitrisia and M. Owen, "Heavy equipment rental information system development using the prototyping method," *J. Appl. Inform. Comput.*, vol. 9, no. 2, pp. 475–482, 2025, doi: 10.30871/jaic.v9i2.9231.'),
  syarif2024: J('M. Syarif and D. Risdiansyah, "Pemanfaatan metode *prototype* dalam perancangan sistem informasi penjualan berbasis *website*," *JATI (J. Mhs. Tek. Inform.)*, vol. 8, no. 4, pp. 7945–7952, 2024, doi: 10.36040/jati.v8i4.10467.'),
  tyanafisya2025: J('A. Tyanafisya *et al.*, "Black box testing using equivalence partitioning technique on Bakkar website," *J. INSTEK (Inform. Sains Teknol.)*, vol. 10, no. 1, pp. 230–238, 2025, doi: 10.24252/instek.v10i1.52951.'),
  kartono2024: J('F. K. Kartono *et al.*, "Pengujian *black box testing* pada sistem *website* Osha Snack: pendekatan teknik *boundary value analysis*," *J. Kridatama Sains Teknol.*, vol. 6, no. 2, pp. 754–766, 2024, doi: 10.53863/kst.v6i02.1407.'),
  lorincz2026: J('J. Lörincz, K. Barišić, and V. Vlahović, "Usability testing and the system usability scale effectiveness assessment on different sensing devices of prototype and live web system counterpart," *Sensors*, vol. 26, no. 2, Art. no. 679, 2026, doi: 10.3390/s26020679.'),
  alshamari2024: J('M. Alshamari and M. M. Althobaiti, "Usability evaluation of wearable smartwatches using customized heuristics and system usability scale score," *Future Internet*, vol. 16, no. 6, Art. no. 204, 2024, doi: 10.3390/fi16060204.'),
  munandar2025: J('F. Munandar and H. B. Santoso, "User interface improvement by evaluating usability and user experience: case study of Indonesia\'s government financial management information system," *Indones. J. Comput. Sci.*, vol. 14, no. 1, 2025, doi: 10.33022/ijcs.v14i1.4630.'),
  adha2025: J('D. R. Adha, E. D. Wahyuni, and R. Hadiwiyanti, "Implementasi analisis PIECES untuk pengembangan sistem informasi *task management*," *J. Inform. Tek. Elektro Terap.*, vol. 13, no. 1, 2025, doi: 10.23960/jitet.v13i1.5726.'),
  asro2024: J('A. Asro, M. La Monica, N. Rukhviyanti, and M. Yusron, "Analisis *literature review* perencanaan strategi sistem informasi menggunakan metode PIECES *framework*," *KRESNA: J. Riset Pengabdi. Masy.*, vol. 4, no. 2, pp. 161–169, 2024, doi: 10.36080/kresna.v4i2.182.'),
  muarif2025: J('A. Mu\'arif and A. H. Tantri, "Perancangan sistem informasi inventaris berbasis web menggunakan permodelan UML," *J. Inf. Syst. Appl. Dev.*, vol. 3, no. 2, pp. 112–118, 2025, doi: 10.26905/jisad.v3i2.16127.'),
  aulia2025: J('R. Aulia, D. G. A. Candra, and A. Fauziyyah, "Analisa perancangan permodelan basis data pada pengembangan sistem informasi pendaftaran menggunakan *entity relationship diagram*," *Inventor: J. Inov. Tren Pendidik. Teknol. Inf.*, vol. 3, no. 3, pp. 100–111, 2025, doi: 10.37630/inventor.v3i3.2682.'),
  wardojo2026: J('Wardojo, V. P. I. Nuri, M. I. Alamsyah, and R. Hidayat, "Peningkatan layanan kalibrasi menggunakan aplikasi sistem informasi laboratorium PPSDM," *Maj. Ilm. Swara Patra*, vol. 16, no. 2, pp. 217–228, 2026, doi: 10.37525/sp/2026-2/3147.'),
  salinas2026: J('T. M. Salinas, L. Tornes, C. Solís, and M. Altman, "Laboratory inventory management engine (LIME): a free tool for managing laboratory inventories via barcode scanning and automatic cloud-based spreadsheet integration," *PLOS ONE*, vol. 21, no. 5, Art. no. e0336412, 2026, doi: 10.1371/journal.pone.0336412.'),
  rahanyamtel2026: J('M. H. Rahanyamtel and Susanto, "Implementasi protokol HL7 ORU^R01 pada sistem informasi laboratorium untuk integrasi *analyzer* dan sistem informasi rumah sakit," *JATI (J. Mhs. Tek. Inform.)*, vol. 10, no. 1, pp. 349–355, 2026, doi: 10.36040/jati.v10i1.16679.'),
  magdalena2026: J('V. Magdalena and K. Christianto, "Perancangan TEKLIMS (Tekla *Laboratory Information Management System*) pada laboratorium lingkungan DLH berbasis *website* (studi kasus: PT. Tekla Amerta Utama)," *JATI (J. Mhs. Tek. Inform.)*, vol. 10, no. 1, pp. 276–282, 2026, doi: 10.36040/jati.v10i1.16624.'),
  simbolon2026: J('Y. D. Simbolon, I. Lubis, V. A. Telambanua, and A. M. Husein, "Sistem informasi *biorepository* berbasis web menggunakan *framework* Laravel 10 pada Balai Laboratorium Kesehatan Masyarakat Medan," *J. Algoritma*, vol. 23, no. 1, pp. 1920–1929, 2026, doi: 10.33364/algoritma/v.23-1.3572.'),
  darip2024: J('M. Darip and Hamdan, "Dokumen perancangan perangkat lunak pelayanan laboratorium UPTD Dinas Lingkungan Hidup Kota Serang," *J. Ilm. MEDIA SISFO*, vol. 18, no. 2, pp. 150–165, 2024, doi: 10.33998/mediasisfo.2024.18.2.1701.'),
  agustina2024: J('L. Agustina, L. Lazuardi, G. Y. Sanjaya, and D. Ratmasari, "Analisis total proses pengujian dan sistem informasi laboratorium di Balai Laboratorium Kesehatan dan Pengujian Alat Kesehatan Provinsi Jawa Tengah," *J. Inf. Syst. Public Health*, vol. 9, no. 2, pp. 60–73, 2024, doi: 10.22146/jisph.84591.'),
  cao2025: J('J. Cao, Q. Fu, P. Li, B. Zhao, Z. Liu, and Y. Guo, "Design and implementation of a misalignment experimental data management platform for wind power equipment," *Energies*, vol. 18, no. 19, Art. no. 5047, 2025, doi: 10.3390/en18195047.'),
  khan2026: J('S. A. Khan, J. Volturi, K. Pammi, and D. Saikiran, "Laboratory information system using Google Sheets and Telegram: a pilot project in Gandhi Hospital," *South Asian J. Health Sci.*, 2026, doi: 10.25259/SAJHS_29_2025.'),
  sakypbekova2026: J('M. Sakypbekova, G. Amirkhanova, A. Amirkhanov, B. Amirkhanov, A. Raeva, and Y. Fu, "Hash-anchored quality-control evidence for food-production digital twins: a Solana-based LIMS-compatible framework," *Front. Food Sci. Technol.*, vol. 6, Art. no. 1873959, 2026, doi: 10.3389/frfst.2026.1873959.'),
};

const FONT = "Times New Roman";
const SZ = 24; // 12 pt
const DOUBLE = 480, SINGLE = 240;
const LEBAR_ISI = 11906 - 2268 - 1701; // 7937 DXA

// ---------- sitasi ----------
const urutan = [];
function nomor(key) {
  if (!REF[key]) throw new Error("Kunci referensi tidak dikenal: " + key);
  let i = urutan.indexOf(key);
  if (i < 0) { urutan.push(key); i = urutan.length - 1; }
  return i + 1;
}
// Teks berformat: **tebal**, *miring*, {kunci1,kunci2} -> [n], [m]
function runs(teks, opsi = {}) {
  teks = teks.replace(/\{([a-z0-9,]+)\}/g, (_, ks) =>
    ks.split(",").map((k) => `[${nomor(k.trim())}]`).join(", "));
  const hasil = [];
  const re = /(\*\*[^*]+\*\*|\*[^*]+\*)/g;
  let last = 0, m;
  const dorong = (t, ekstra) => t && hasil.push(new TextRun({ text: t.replace(/\u0000/g, "*"), font: FONT, size: opsi.size || SZ, bold: opsi.bold, italics: opsi.italics, ...ekstra }));
  while ((m = re.exec(teks))) {
    dorong(teks.slice(last, m.index));
    if (m[0].startsWith("**")) dorong(m[0].slice(2, -2), { bold: true });
    else dorong(m[0].slice(1, -1), { italics: !opsi.italics });
    last = m.index + m[0].length;
  }
  dorong(teks.slice(last));
  return hasil;
}

// ---------- blok ----------
const par = (t) => new Paragraph({ children: runs(t), alignment: AlignmentType.JUSTIFIED,
  spacing: { line: DOUBLE, before: 0, after: 0 }, indent: { firstLine: 567 } });
const parPolos = (t, o = {}) => new Paragraph({ children: runs(t, o), alignment: o.align || AlignmentType.JUSTIFIED,
  spacing: { line: o.line || DOUBLE, before: o.before || 0, after: o.after || 0 } });
const judulBab = (t) => new Paragraph({ heading: HeadingLevel.HEADING_1, children: [new TextRun({ text: t, font: FONT, size: SZ, bold: true })],
  alignment: AlignmentType.CENTER, spacing: { line: DOUBLE, before: 0, after: 240 }, keepNext: true });
const subBab = (t) => new Paragraph({ heading: HeadingLevel.HEADING_2, children: runs(t, { bold: true }),
  spacing: { line: DOUBLE, before: 240, after: 0 }, keepNext: true });
const halBaru = () => new Paragraph({ children: [new PageBreak()] });

let idDaftar = 0;
const konfigNomor = [];
function daftar(butir, format = "decimal", teksLevel = "%1.") {
  const ref = "daftar" + ++idDaftar;
  konfigNomor.push({ reference: ref, levels: [
    { level: 0, format: format === "decimal" ? LevelFormat.DECIMAL : LevelFormat.LOWER_LETTER, text: teksLevel, alignment: AlignmentType.LEFT,
      style: { paragraph: { indent: { left: 425, hanging: 425 } }, run: { font: FONT, size: SZ } } },
    { level: 1, format: LevelFormat.LOWER_LETTER, text: "%2.", alignment: AlignmentType.LEFT,
      style: { paragraph: { indent: { left: 850, hanging: 425 } }, run: { font: FONT, size: SZ } } },
  ] });
  const out = [];
  for (const b of butir) {
    const [teks, anak] = Array.isArray(b) ? b : [b, null];
    out.push(new Paragraph({ children: runs(teks), numbering: { reference: ref, level: 0 }, alignment: AlignmentType.JUSTIFIED, spacing: { line: DOUBLE } }));
    if (anak) for (const a of anak)
      out.push(new Paragraph({ children: runs(a), numbering: { reference: ref, level: 1 }, alignment: AlignmentType.JUSTIFIED, spacing: { line: DOUBLE } }));
  }
  return out;
}

const garis = { style: BorderStyle.SINGLE, size: 4, color: "000000" };
const semuaGaris = { top: garis, bottom: garis, left: garis, right: garis };
function tabel(lebar, baris, opsi = {}) {
  const total = lebar.reduce((a, b) => a + b, 0);
  const kepala = opsi.kepala || 1;
  return new Table({
    width: { size: total, type: WidthType.DXA }, columnWidths: lebar,
    rows: baris.map((r, i) => new TableRow({ tableHeader: i < kepala, cantSplit: true, children: r.map((sel, j) => {
      const s = typeof sel === "string" ? { t: sel } : sel;
      return new TableCell({
        width: { size: lebar.slice(j, j + (s.span || 1)).reduce((a, b) => a + b, 0), type: WidthType.DXA },
        columnSpan: s.span, rowSpan: s.rowSpan, borders: semuaGaris, verticalAlign: VerticalAlign.CENTER,
        shading: s.isi ? { fill: s.isi, type: ShadingType.CLEAR, color: "auto" } : (i < kepala ? { fill: "E7E6E6", type: ShadingType.CLEAR, color: "auto" } : undefined),
        margins: { top: 40, bottom: 40, left: 70, right: 70 },
        children: (s.t || "").split("\n").map((t) => new Paragraph({ children: runs(t, { size: opsi.size || 20, bold: i < kepala }),
          alignment: s.align || (i < kepala || opsi.tengah?.includes(j) ? AlignmentType.CENTER : AlignmentType.LEFT), spacing: { line: SINGLE } })),
      });
    }) })),
  });
}
const keterangan = (t, sebelum = 240, sesudah = 120) => new Paragraph({ children: runs(t), alignment: AlignmentType.CENTER,
  spacing: { line: SINGLE, before: sebelum, after: sesudah }, keepNext: true });
const spasi = () => new Paragraph({ children: [], spacing: { line: SINGLE, after: 120 } });

const subSub = (t) => new Paragraph({ heading: HeadingLevel.HEADING_3, children: runs(t, { bold: true }),
  spacing: { line: DOUBLE, before: 120, after: 0 }, keepNext: true });
const butirJudul = (t) => new Paragraph({ children: runs(t, { bold: true }), spacing: { line: DOUBLE, before: 120 }, keepNext: true });
const judulBabDua = (nomorBab, nama) => new Paragraph({ heading: HeadingLevel.HEADING_1, alignment: AlignmentType.CENTER,
  spacing: { line: DOUBLE, before: 0, after: 240 }, keepNext: true,
  children: [new TextRun({ text: nomorBab, font: FONT, size: SZ, bold: true }), new TextRun({ text: nama, font: FONT, size: SZ, bold: true, break: 1 })] });
const B = (t) => ({ t, align: AlignmentType.CENTER });
const tab = (no, t) => keterangan(`Tabel ${no} ${t}`);
const EM = " ".repeat(6);

// =====================================================================
// HALAMAN JUDUL (Lampiran-2 Panduan TA)
// =====================================================================
const JUDUL = "INTEGRASI DATA HASIL UJI KROMATOGRAFI GAS BERBASIS BERKAS CSV PADA *LABORATORY INFORMATION MANAGEMENT SYSTEM* UNTUK MENGURANGI TRANSKRIPSI MANUAL";
// Susunan sampul meniru contoh TA yang disetujui program studi: spasi 1,5, tanpa bingkai,
// lambang STITEK di tengah, baris kosong sebagai pemisah antarblok.
const SATU_SETENGAH = 360;
const tengah = (t, size, bold) => new Paragraph({ alignment: AlignmentType.CENTER,
  children: runs(t, { size, bold }), spacing: { line: SATU_SETENGAH, before: 0, after: 0 } });
const kosong = (n) => Array.from({ length: n }, () => tengah("", 24, true));
const LOGO = fs.readFileSync(path.join(ROOT, "aset", "logo-stitek.png"));
const sampul = [
  tengah(JUDUL, 28, true),
  ...kosong(1),
  tengah("Tugas Akhir", 28, true),
  ...kosong(1),
  tengah("Disusun sebagai salah satu syarat", 24, false),
  tengah("untuk menyelesaikan Program Sarjana (S1)", 24, false),
  ...kosong(3),
  new Paragraph({ alignment: AlignmentType.CENTER, spacing: { line: SINGLE, lineRule: LineRuleType.AUTO, before: 0, after: 0 },
    children: [new ImageRun({ type: "png", data: LOGO, transformation: { width: 172, height: 168 },
      altText: { title: "Lambang STITEK Bontang", description: "Lambang Sekolah Tinggi Teknologi Bontang", name: "logo-stitek" } })] }),
  ...kosong(3),
  tengah("Disusun Oleh:", 24, true),
  tengah("BELVA PRANAMA SRIWIBOWO", 24, true),
  tengah("202312066", 24, true),
  ...kosong(4),
  tengah("PROGRAM STUDI TEKNIK INFORMATIKA", 28, true),
  tengah("SEKOLAH TINGGI TEKNOLOGI BONTANG", 28, true),
  tengah("TAHUN 2026", 28, true),
];

const depan = [
  new Paragraph({ alignment: AlignmentType.CENTER, spacing: { after: 240 }, children: [new TextRun({ text: "DAFTAR ISI", font: FONT, size: SZ, bold: true })] }),
  new TableOfContents("Daftar Isi", { hyperlink: true, headingStyleRange: "1-3" }),
  new Paragraph({ spacing: { before: 240 }, children: [new TextRun({ text: "Catatan: bila daftar isi masih kosong, klik kanan pada daftar isi lalu pilih Update Field (Word) atau Perbarui Indeks (LibreOffice).", font: FONT, size: 20, italics: true, color: "7F7F7F" })] }),
];

const isi = [];
const tambah = (...x) => isi.push(...x.flat());

// =====================================================================
// BAB I PENDAHULUAN
// =====================================================================
tambah(judulBabDua("BAB I", "PENDAHULUAN"));
tambah(subBab("1.1 Latar Belakang"));
tambah(par("Laboratorium pengujian dituntut menghasilkan data yang sahih dan dapat ditelusuri. SNI ISO/IEC 17025:2017 merupakan standar yang diakui secara global untuk kompetensi laboratorium pengujian dan kalibrasi, dan penerapannya di Indonesia terbukti meningkatkan jumlah layanan serta kepuasan pelanggan laboratorium {kunharyanto2024}. Kepatuhan terhadap standar tersebut tidak hanya menuntut ketepatan teknis, tetapi juga pengelolaan risiko informasi secara sistematis, karena kelemahan pada sistem informasi laboratorium dapat mengancam akreditasi dan integritas data {otkhozoria2025}. Integritas data sendiri umumnya dijabarkan melalui prinsip ALCOA+, yaitu data harus dapat diatribusikan, terbaca, kontemporer, asli, akurat, lengkap, konsisten, tahan lama, dan tersedia {miller2025}, dengan dukungan jejak audit, tinjauan data independen, dan cadangan data {gokulakrishnan2024}."));
tambah(par("*Laboratory Information Management System* (LIMS) dikembangkan untuk menjawab tuntutan tersebut. LIMS mengotomasi penanganan sampel, analisis, dan pelaporan sehingga mutu hasil meningkat dan hasil lebih cepat tersedia, serta terbukti mengurangi kesalahan transkripsi {oakley2025}. Otomasi, digitalisasi, dan standardisasi pada LIMS juga mengurangi kesalahan dan memperpendek *turnaround time* (TAT) {prabhuvenkatesh2024,ayu2026}. Namun, keberadaan LIMS tidak serta-merta menghilangkan entri manual. Survei terhadap 81 laboratorium mikrobiologi di Thailand menunjukkan bahwa 88% laboratorium telah memakai LIMS komersial, tetapi hasil dari instrumen otomatis masih diketik ulang ke LIMS pada 73% laboratorium untuk data inkubasi, 27% untuk identifikasi, dan 25% untuk uji kepekaan {klaytong2025}. Di Indonesia, evaluasi sebuah laboratorium pengujian juga menemukan bahwa sistem informasi laboratorium yang belum tersambung dengan alat memaksa input manual dan memicu data ganda serta keterlambatan laporan {agustina2024}."));
tambah(par("Transkripsi manual merupakan sumber kesalahan yang nyata. Pada laboratorium andrologi, pencatatan hasil di kertas yang kemudian dimasukkan ke sistem informasi menimbulkan risiko kesalahan transkripsi pascaanalitik, sedangkan pemeriksaan silang oleh teknisi lain menambah biaya dan menunda pelaporan; penggantian formulir kertas dengan input elektronik menurunkan tingkat kesalahan dari 0,05% menjadi 0,01% {lam2025}. Studi di rumah sakit terhadap 4.391 pengukuran glukosa darah mendapati 7,4% hasil tidak tercatat dan 13% tercatat tidak akurat, sehingga unggahan otomatis disarankan untuk menekan kesalahan transkripsi manual {hazara2026}. Bahkan pada laboratorium modern, sebagian laboratorium masih bergantung pada catatan tulisan tangan atau lembar kerja statis yang rawan kesalahan manusia {salinas2026}."));
tambah(par("Kondisi serupa ditemukan pada laboratorium sebuah perusahaan pengolahan gas alam cair (LNG) di Bontang, Kalimantan Timur, yang menjadi lokasi penelitian ini. Laboratorium tersebut menguji komposisi gas alam menggunakan kromatografi gas (*gas chromatography*, GC). Komposisi gas alam yang diperoleh dari GC dinormalisasi, kemudian dipakai untuk menghitung sifat gas seperti nilai kalor; nilai kalor tersebut sama pentingnya dengan volume dalam kontrak jual beli gas {vanderveen2024}. Satu hasil uji komposisi gas di laboratorium ini memerlukan dua kali injeksi (*running*) yang hasilnya dirata-ratakan."));
tambah(par("Berdasarkan observasi, wawancara dengan analis dan supervisor laboratorium pada rapat 20 Agustus 2026, serta dokumentasi alur kerja, ditemukan permasalahan berikut."));
tambah(daftar([
  "Rata-rata dua injeksi GC dihitung di luar sistem, kemudian nilainya disalin secara manual ke sistem lama (PODS) untuk sekitar dua belas senyawa per sampel.",
  "Data mentah per injeksi tidak tersimpan di sistem sehingga supervisor tidak memiliki bukti asli ketika memeriksa hasil, termasuk ketika data sempat diubah secara manual pada perangkat lunak instrumen (penanda *Manual Mod.*).",
  "Hasil yang berada di luar spesifikasi (*out of specification*, OOS) belum diberitahukan secara cepat kepada pemohon uji.",
]));
tambah(par("Permasalahan tersebut juga tercermin pada survei kepuasan pelanggan laboratorium tahun 2025 dengan 59 responden. Meskipun skor rata-rata kepuasan mencapai 4,51, sebanyak 45% umpan balik bersifat korektif, dengan kategori Pelaporan (18%) dan Komunikasi (14%) sebagai yang terbanyak; beberapa responden menyebutkan perlunya batas minimum–maksimum, notifikasi OOS, dan laporan yang lama dimasukkan ke sistem."));
tambah(par("Berkas laporan GC dapat diekspor dalam format *comma-separated values* (CSV). Format CSV mudah dibaca manusia, tetapi tidak memiliki standar yang ketat sehingga muncul berbagai varian dialek; pertukaran data CSV sering memerlukan campur tangan manusia, dan deteksi struktur yang tepat diperlukan agar data tidak hilang saat dimuat {garcia2024}. Integrasi data instrumen ke dalam alur kerja laboratorium melalui platform digital terbukti meningkatkan efisiensi personel laboratorium {hemani2025}. Oleh karena itu, pemindahan data GC melalui pembacaan berkas CSV ke dalam LIMS, disertai penyimpanan data mentah per injeksi, perhitungan rata-rata otomatis, pembandingan terhadap spesifikasi, dan notifikasi OOS, menjadi solusi yang realistis tanpa mengubah instrumen yang sudah ada."));
tambah(par("Penelitian LIMS yang telah ada umumnya berfokus pada laboratorium klinis atau pada administrasi layanan laboratorium {magdalena2026,darip2024,wardojo2026}, sedangkan penelitian yang mengintegrasikan data instrumen menggunakan protokol klinis HL7 {rahanyamtel2026} atau ditujukan untuk data sensor riset {cao2025}. Penelitian ini berbeda karena menyasar data keluaran GC pada laboratorium pengujian industri gas alam, menyimpan setiap injeksi beserta berkas mentahnya sebagai bukti, dan mengevaluasi hasilnya secara kuantitatif. Berdasarkan uraian tersebut, penelitian ini mengangkat judul “Integrasi Data Hasil Uji Kromatografi Gas Berbasis Berkas CSV pada *Laboratory Information Management System* untuk Mengurangi Transkripsi Manual”."));

tambah(subBab("1.2 Rumusan Masalah"));
tambah(par("Berdasarkan latar belakang tersebut, rumusan masalah penelitian ini adalah sebagai berikut."));
tambah(daftar([
  "Bagaimana membangun modul integrasi data hasil uji GC berbasis berkas CSV pada LIMS yang menyimpan data per injeksi dan berkas mentahnya, menghitung rata-rata secara otomatis, serta membandingkan hasil dengan batas spesifikasi?",
  "Bagaimana memastikan modul tersebut berfungsi sesuai kebutuhan dan memindahkan data dari laporan instrumen ke LIMS secara tepat?",
  "Bagaimana penerimaan pengguna terhadap modul tersebut ditinjau dari waktu entri dan *usability*?",
]));

tambah(subBab("1.3 Batasan Masalah"));
tambah(par("Agar penelitian terarah, ditetapkan batasan masalah sebagai berikut."));
tambah(daftar([
  "Penelitian dilakukan pada laboratorium sebuah perusahaan pengolahan LNG di Bontang, Kalimantan Timur, dan hanya mencakup parameter komposisi gas hasil uji GC.",
  "Data dipindahkan melalui unggah berkas CSV laporan GC (*Gas Analysis Report*), bukan melalui komunikasi langsung dengan instrumen; nilai yang dibaca adalah *Norm. Amount* (%) per senyawa dan *Higher Heating Value* (HHV).",
  "Modul dikembangkan sebagai bagian dari LIMS berbasis web yang sudah ada (Java 8, Spring Boot 2.7.18, Thymeleaf, Oracle XE 11.2).",
  "Notifikasi OOS ditujukan kepada pemohon uji melalui surel dan notifikasi di dalam aplikasi; penyebab keterlambatan pengujian lain di luar parameter GC tidak dibahas.",
  "Evaluasi meliputi *black-box testing*, ketepatan data terhadap laporan instrumen, waktu dan langkah entri per sampel, serta *System Usability Scale* (SUS).",
]));

tambah(subBab("1.4 Tujuan Penelitian"));
tambah(par("Tujuan penelitian ini adalah sebagai berikut."));
tambah(daftar([
  ["Membangun modul integrasi data hasil uji GC berbasis berkas CSV pada LIMS yang mampu:", [
    "membaca berkas CSV laporan GC dan memetakan setiap senyawa ke sub-parameter komposisi gas;",
    "menyimpan setiap injeksi beserta berkas mentahnya sebagai bukti yang dapat diunduh kembali;",
    "menghitung rata-rata injeksi yang dipakai secara otomatis;",
    "menandai injeksi yang memuat data hasil ubahan manual (*Manual Mod.*);",
    "membandingkan hasil dengan batas spesifikasi titik sampel; dan",
    "mengirimkan notifikasi OOS kepada pemohon uji.",
  ]],
  "Menguji fungsi modul melalui *black-box testing* dan memastikan ketepatan data yang dipindahkan dari laporan instrumen ke LIMS.",
  "Mengukur penerimaan pengguna melalui perbandingan waktu dan langkah entri per sampel sebelum dan sesudah penggunaan modul, serta skor SUS.",
]));

tambah(subBab("1.5 Manfaat Penelitian"));
tambah(par("Manfaat yang diharapkan dari penelitian ini adalah sebagai berikut."));
tambah(daftar([
  "Aspek teoritis dan akademis: menambah kajian penerapan integrasi data instrumen pada LIMS untuk laboratorium pengujian industri di Indonesia, khususnya terkait prinsip integritas data dan ketertelusuran, serta menjadi rujukan bagi mahasiswa Program Studi Teknik Informatika STITEK Bontang.",
  "Aspek praktis bagi laboratorium: mengurangi pengetikan ulang dan perhitungan rata-rata secara manual, menyediakan bukti data mentah per injeksi bagi supervisor, dan mendukung pemenuhan persyaratan pengendalian data SNI ISO/IEC 17025:2017.",
  "Aspek praktis bagi pengguna hasil uji: hasil OOS dapat diketahui lebih cepat sehingga tindak lanjut proses dapat segera dilakukan.",
  "Bagi penulis: menerapkan ilmu analisis dan perancangan sistem, rekayasa perangkat lunak, dan basis data pada permasalahan nyata di industri.",
], "letter", "%1."));

tambah(subBab("1.6 Metodologi Penelitian"));
tambah(subSub("1.6.1 Lokasi dan Objek Penelitian"));
tambah(par("Penelitian dilaksanakan di laboratorium sebuah perusahaan pengolahan gas alam cair (LNG) di Bontang, Kalimantan Timur. Objek penelitian adalah alur pencatatan hasil uji komposisi gas dari instrumen GC hingga terbitnya Laporan Hasil Uji (LHU) pada LIMS laboratorium tersebut. Nama perusahaan, alamat server, dan identitas personel tidak dicantumkan untuk menjaga kerahasiaan."));
tambah(subSub("1.6.2 Metode Pengumpulan Data"));
tambah(daftar([
  "Observasi: mengamati langsung alur kerja analis sejak injeksi sampel ke GC, pengolahan laporan instrumen, perhitungan rata-rata, hingga pengetikan hasil ke sistem.",
  "Wawancara: tanya jawab dengan analis dan supervisor laboratorium, antara lain pada rapat 20 Agustus 2026, mengenai kendala pencatatan dan kebutuhan fitur.",
  "Dokumentasi: mengumpulkan contoh berkas CSV laporan GC, daftar senyawa, data batas spesifikasi titik sampel, dan rekap survei kepuasan pelanggan 2025.",
  "Studi literatur: menelaah jurnal akses terbuka terbitan 2024–2026 terkait LIMS, integritas data, kromatografi gas, metode pengembangan, dan metode evaluasi.",
], "letter", "%1."));
tambah(subSub("1.6.3 Metode Pengembangan Sistem"));
tambah(par("Sistem dikembangkan menggunakan metode *prototyping*. Metode ini mempercepat pengembangan dan mencegah ketidaksesuaian antara pengembang dan pengguna karena pengguna dapat mencoba purwarupa sejak awal {fitrisia2025}; purwarupa juga berfungsi sebagai simulasi program yang membantu pengguna memahami sistem yang akan dibangun {syarif2024}. Tahapannya adalah sebagai berikut."));
tambah(daftar([
  "Komunikasi: mengidentifikasi masalah dan kebutuhan bersama analis dan supervisor.",
  "Perencanaan cepat: menentukan ruang lingkup fitur dan jadwal iterasi.",
  "Pemodelan desain cepat: merancang proses (UML), basis data (ERD), dan antarmuka.",
  "Konstruksi purwarupa: membangun modul pada LIMS dengan data uji berupa berkas CSV nyata.",
  "Penyerahan dan umpan balik: purwarupa dicoba pengguna; masukan dipakai untuk iterasi berikutnya hingga modul diterima.",
]));
tambah(subSub("1.6.4 Metode Pengujian dan Evaluasi"));
tambah(par("Pengujian dan evaluasi dilakukan melalui empat cara berikut."));
tambah(daftar([
  "**Pengujian fungsional** (*black-box testing*) dengan teknik *equivalence partitioning*, yaitu membagi masukan menjadi partisi valid dan tidak valid {tyanafisya2025}, serta *boundary value analysis* yang menguji nilai minimum, maksimum, dan di luar batas {kartono2024}.",
  "**Uji ketepatan data**: setiap nilai senyawa dan HHV di LIMS dibandingkan dengan laporan instrumen.",
  "**Pengukuran waktu dan langkah entri** per sampel sebelum dan sesudah penggunaan modul.",
  "**Evaluasi** *usability* menggunakan kuesioner SUS.",
]));
tambah(par("Tingkat kelulusan *black-box testing* dan ketepatan data dihitung dengan persamaan (1) dan (2)."));
tambah(keterangan("L = (N*l* / N*u*) × 100%" + EM + "(1)", 120, 0));
tambah(keterangan("K = (N*s* / N*b*) × 100%" + EM + "(2)", 60, 120));
tambah(parPolos("dengan L adalah tingkat kelulusan, N*l* jumlah skenario lulus, N*u* jumlah skenario uji, K ketepatan data, N*s* jumlah nilai yang sama dengan laporan instrumen, dan N*b* jumlah nilai yang dibandingkan. Penurunan waktu entri dihitung dengan persamaan (3)."));
tambah(keterangan("P = ((T*0* − T*1*) / T*0*) × 100%" + EM + "(3)", 120, 120));
tambah(parPolos("dengan T*0* adalah rata-rata waktu entri per sampel sebelum modul dan T*1* sesudah modul."));
tambah(par("Skor SUS dihitung dengan mengurangkan 1 dari nilai setiap butir ganjil, mengurangkan nilai setiap butir genap dari 5, lalu mengalikan jumlahnya dengan 2,5 sehingga diperoleh skor 0–100 {lorincz2026}, seperti pada persamaan (4)."));
tambah(keterangan("SUS = 2,5 × [Σ(S*ganjil* − 1) + Σ(5 − S*genap*)]" + EM + "(4)", 120, 120));
tambah(par("Skor di atas 68 berada di atas rata-rata (persentil ke-50), skor di atas 80 tergolong sangat baik, dan skor di bawah 51 tergolong buruk {alshamari2024}. Target penelitian ini adalah tingkat kelulusan 100%, ketepatan data 100%, penurunan waktu entri per sampel, dan skor SUS ≥ 68."));
tambah(subSub("1.6.5 Jadwal Penelitian"));
tambah(par("Penelitian berlangsung enam bulan, dimulai pada 3 Agustus 2026 (Bulan I) hingga Januari 2027 (Bulan VI), seperti pada Tabel 1.1."));
tambah(tab("1.1", "Jadwal penelitian"));
const A = "808080";
const jadwal = [
  ["Studi literatur dan observasi alur pencatatan hasil uji GC", [1, 2]],
  ["Pengumpulan data: berkas CSV GC, wawancara analis dan supervisor, data batas spesifikasi", [1, 2]],
  ["Analisis sistem berjalan dan kebutuhan sistem", [2]],
  ["Perancangan sistem (proses, basis data, antarmuka)", [2, 3]],
  ["Konstruksi dan iterasi purwarupa bersama pengguna", [3, 4]],
  ["*Black-box testing* dan uji ketepatan data", [4, 5]],
  ["Pengukuran waktu entri dan evaluasi SUS", [5]],
  ["Analisis hasil dan penyusunan naskah Tugas Akhir", [5, 6]],
  ["Seminar hasil dan ujian sidang Tugas Akhir", [6]],
];
tambah(tabel([500, 3837, 600, 600, 600, 600, 600, 600], [
  [{ t: "No", rowSpan: 2 }, { t: "Kegiatan", rowSpan: 2 }, { t: "Bulan", span: 6 }],
  ["I\nAgu", "II\nSep", "III\nOkt", "IV\nNov", "V\nDes", "VI\nJan"],
  ...jadwal.map(([k, b], i) => [B(String(i + 1)), k, ...[1, 2, 3, 4, 5, 6].map((n) => b.includes(n) ? { t: "", isi: A } : "")]),
], { kepala: 2 }));
tambah(spasi());

tambah(subBab("1.7 Sistematika Penulisan"));
tambah(par("Laporan ini disusun dengan sistematika berikut."));
tambah(daftar([
  "**BAB I PENDAHULUAN** berisi latar belakang, rumusan masalah, batasan masalah, tujuan, manfaat, metodologi penelitian (lokasi, pengumpulan data, pengembangan sistem, pengujian, dan jadwal), serta sistematika penulisan.",
  "**BAB II TINJAUAN UMUM** berisi landasan teori, penelitian terdahulu beserta *state of the art*, dan kerangka pemikiran.",
  "**BAB III ANALISIS DAN PERANCANGAN SISTEM** berisi analisis sistem berjalan, kelemahan, kebutuhan, dan kelayakan sistem, serta perancangan proses, basis data, antarmuka, dan rancangan pengujian.",
  "**BAB IV** dan **BAB V** berisi hasil implementasi, pengujian, kesimpulan, dan saran; kedua bab ini disusun setelah tahap implementasi dan pengujian selesai sehingga belum termasuk dalam draf ini.",
], "decimal", "%1."));

// =====================================================================
// BAB II TINJAUAN UMUM
// =====================================================================
tambah(halBaru(), judulBabDua("BAB II", "TINJAUAN UMUM"));
tambah(subBab("2.1 Tinjauan Pustaka"));
tambah(subSub("2.1.1 Landasan Teori"));

tambah(butirJudul("2.1.1.1 *Laboratory Information Management System* (LIMS)"));
tambah(par("LIMS adalah sistem informasi yang mengelola data laboratorium sejak penerimaan sampel, analisis, hingga pelaporan. Implementasi LIMS mengotomasi penanganan sampel, analisis, dan pelaporan sehingga mutu meningkat, hasil lebih cepat tersedia, dan kesalahan transkripsi berkurang; tantangan implementasinya antara lain keterbatasan jaringan dan pendanaan {oakley2025}. Otomasi, digitalisasi, dan standardisasi yang dibawa LIMS meminimalkan kesalahan, memaksimalkan kapasitas, dan memperpendek TAT {prabhuvenkatesh2024}. Pada laboratorium pengujian komersial, tantangan efisiensi dan keandalan tetap muncul karena banyak penerapan sistem informasi belum menghasilkan perbaikan yang berarti, sehingga diusulkan model LIMS 4.0 yang lebih terintegrasi {yuen2025}."));

tambah(butirJudul("2.1.1.2 SNI ISO/IEC 17025:2017 dan Integritas Data"));
tambah(par("SNI ISO/IEC 17025:2017 adalah standar yang diakui secara global untuk persyaratan umum kompetensi laboratorium pengujian dan kalibrasi; penerapannya meningkatkan jumlah layanan dan kepuasan pelanggan laboratorium {kunharyanto2024}. Laboratorium yang mematuhi standar ini harus mengelola risiko informasi secara sistematis, karena LIMS yang tidak dipelihara dan rendahnya kesadaran staf merupakan risiko paling kritis terhadap akreditasi dan integritas data {otkhozoria2025}."));
tambah(par("Integritas data diterjemahkan melalui prinsip ALCOA+, yaitu *attributable, legible, contemporaneous, original, accurate*, ditambah *complete, consistent, enduring,* dan *available* {miller2025}. Praktik pendukungnya mencakup dokumentasi yang baik, manajemen perubahan, tinjauan data independen, tanda tangan elektronik, jejak audit (*audit trail*), serta cadangan dan pemulihan data {gokulakrishnan2024}. Pada penelitian ini, prinsip *original* dan *attributable* diwujudkan dengan menyimpan berkas CSV asli per injeksi beserta identitas pengunggah dan waktunya."));

tambah(butirJudul("2.1.1.3 Transkripsi Manual dan *Turnaround Time*"));
tambah(par("Transkripsi manual adalah penyalinan hasil dari satu media ke media lain oleh manusia, misalnya dari laporan instrumen ke sistem informasi. Penyalinan dari kertas ke sistem informasi menimbulkan risiko kesalahan pascaanalitik, dan pemeriksaan silang oleh teknisi lain menambah biaya serta menunda pelaporan {lam2025}. Pencatatan manual hasil alat ukur di rumah sakit menghasilkan 13% data tidak akurat, sehingga unggahan otomatis disarankan {hazara2026}."));
tambah(par("*Turnaround time* (TAT) merupakan tolok ukur mutu kinerja laboratorium, dan perbaikannya dapat dicapai melalui sistem informasi laboratorium dan optimalisasi kinerja analis {pasaribu2024}. Sistem informasi laboratorium mempercepat TAT melalui otomasi alur kerja, integrasi data, dan pengurangan kesalahan administratif, sedangkan TAT memengaruhi kecepatan pengambilan keputusan {ayu2026}."));

tambah(butirJudul("2.1.1.4 Kromatografi Gas dan Analisis Komposisi Gas Alam"));
tambah(par("Kromatografi gas (GC) memisahkan komponen campuran gas di dalam kolom dengan bantuan gas pembawa, lalu mendeteksi setiap komponen dengan detektor seperti *thermal conductivity detector* (TCD) atau *flame photometric detector* (FPD) {pan2024}. Komposisi gas alam diukur dengan GC dan dinormalisasi, kemudian dipakai untuk menghitung sifat gas seperti nilai kalor; karena nilai kalor sama pentingnya dengan volume dalam kontrak jual beli, operator umumnya hanya mencatat komposisi ternormalisasi {vanderveen2024}. Sistem identifikasi dan kuantifikasi otomatis berbasis GC mampu menangani ratusan senyawa, tetapi puncak dengan intensitas rendah tetap memerlukan pemeriksaan manual oleh analis {koga2024}; hal ini menunjukkan bahwa keputusan analis tetap perlu tercatat di samping hasil otomatis."));
tambah(par("Pada laboratorium lokasi penelitian, perangkat lunak GC menghasilkan *Gas Analysis Report* per injeksi yang memuat *Norm. Amount* (%) per senyawa, *Higher Heating Value* (HHV), baris total, dan penanda *Manual Mod.* bila data sempat diubah secara manual pada perangkat lunak instrumen."));

tambah(butirJudul("2.1.1.5 Format Berkas *Comma-Separated Values* (CSV)"));
tambah(par("CSV adalah format teks tabular yang memisahkan kolom dengan pemisah tertentu. Format ini mudah dibaca manusia tetapi tidak memiliki standar yang ketat, sehingga muncul berbagai dialek (pemisah, tanda kutip, dan baris judul yang berbeda); pertukarannya sering memerlukan campur tangan manusia, dan deteksi dialek yang tepat diperlukan agar data tidak hilang saat dimuat {garcia2024}. Karena itu, pembaca berkas GC pada penelitian ini dirancang khusus untuk susunan laporan yang tetap dari instrumen, termasuk baris total yang kolom senyawanya kosong."));

tambah(butirJudul("2.1.1.6 Integrasi Data Instrumen Laboratorium"));
tambah(par("Integrasi data instrumen adalah pemindahan data hasil ukur dari instrumen ke sistem informasi tanpa pengetikan ulang. Platform openBIS, misalnya, diadaptasi untuk mengintegrasikan alur data instrumen analisis kimia ke dalam *electronic lab notebook* dan LIMS sehingga efisiensi personel laboratorium meningkat {hemani2025}. Integrasi dapat dilakukan melalui protokol komunikasi seperti HL7 {rahanyamtel2026} atau melalui impor berkas keluaran instrumen {cao2025}. Pendekatan impor berkas dipilih pada penelitian ini karena tidak memerlukan perubahan pada instrumen maupun perangkat lunak bawaannya."));

tambah(butirJudul("2.1.1.7 Metode *Prototyping*"));
tambah(par("*Prototyping* adalah metode pengembangan yang membangun purwarupa sistem secara cepat untuk dievaluasi pengguna. Metode ini mempercepat pengembangan dan menghindari ketidaksesuaian antara pengembang dan pengguna; pada penerapannya, sistem diuji dengan *black-box testing* dan pengujian *usability* {fitrisia2025}. Purwarupa juga mensimulasikan program bagi pengguna dan dapat dipadukan dengan pemodelan UML serta evaluasi SUS {syarif2024}."));

tambah(butirJudul("2.1.1.8 *Unified Modeling Language* (UML) dan *Entity Relationship Diagram* (ERD)"));
tambah(par("UML adalah bahasa pemodelan untuk menggambarkan kebutuhan dan rancangan perangkat lunak. Penggunaan UML seperti *use case diagram*, *activity diagram*, dan *sequence diagram* membantu mengurangi cacat perancangan sistem informasi berbasis web {muarif2025}. ERD memodelkan entitas data dan relasinya; tahapannya meliputi analisis kebutuhan data, pemodelan ER, transformasi ke model relasional, normalisasi, dan perancangan fisik {aulia2025}."));

tambah(butirJudul("2.1.1.9 Analisis PIECES"));
tambah(par("PIECES adalah kerangka analisis kelemahan sistem yang terdiri atas enam dimensi: *Performance* (kinerja), *Information and Data* (informasi dan data), *Economics* (ekonomi), *Control and Security* (pengendalian dan keamanan), *Efficiency* (efisiensi), dan *Service* (layanan) {asro2024}. Analisis PIECES dipakai untuk mengidentifikasi masalah sistem berbasis kertas sebelum merancang sistem informasi pengganti {adha2025}."));

tambah(butirJudul("2.1.1.10 *Black-Box Testing*"));
tambah(par("*Black-box testing* mengevaluasi sistem tanpa melihat kode program dengan berfokus pada masukan dan keluaran {kartono2024}. Teknik *equivalence partitioning* membagi masukan menjadi partisi valid dan tidak valid sehingga jumlah kasus uji lebih efisien {tyanafisya2025}, sedangkan *boundary value analysis* menguji nilai pada batas minimum, maksimum, dan di luar batas {kartono2024}."));

tambah(butirJudul("2.1.1.11 *System Usability Scale* (SUS)"));
tambah(par("SUS adalah kuesioner sepuluh butir dengan skala Likert 1–5 untuk mengukur *usability*. Skor dihitung dengan mengurangkan 1 dari butir ganjil, mengurangkan butir genap dari 5, lalu mengalikan jumlahnya dengan 2,5 sehingga menghasilkan skor 0–100; pengujian purwarupa dengan sepuluh peserta sudah dapat mendeteksi masalah *usability* sejak awal {lorincz2026}. Skor di atas 68 berada di atas rata-rata, di atas 80 tergolong sangat baik, dan di bawah 51 tergolong buruk {alshamari2024}. SUS juga dipakai untuk membandingkan sistem sebelum dan sesudah perbaikan, misalnya kenaikan skor dari 67,39 menjadi 84,35 setelah antarmuka diperbaiki {munandar2025}."));

// ---------- 2.1.2 Penelitian terdahulu ----------
tambah(subSub("2.1.2 Penelitian Terdahulu"));
tambah(par("Penelitian terdahulu yang relevan dirangkum pada Tabel 2.1. Seluruh penelitian terbit pada 2024–2026 dan dapat diakses secara terbuka."));
tambah(tab("2.1", "Penelitian terdahulu"));
const PT = [
  ["rahanyamtel2026", "Gerbang HL7 ORU^R01 dari *analyzer* ke sistem informasi laboratorium rumah sakit; *prototyping*; uji fungsional, kinerja, dan integrasi.", "10/10 uji fungsional lulus; waktu kirim rata-rata ±0,24 s; data mentah dan data terverifikasi disimpan terpisah dengan log audit.", "Klinis dan memakai protokol HL7; tanpa pembandingan spesifikasi, SUS, dan pengukuran waktu entri."],
  ["magdalena2026", "LIMS web untuk laboratorium lingkungan menuju ISO/IEC 17025 dengan lima peran; *waterfall*; *black-box*.", "12 kasus uji *black-box* valid (100%).", "Hasil uji tetap dientri manual; tanpa impor data instrumen dan bukti berkas mentah."],
  ["simbolon2026", "Sistem *biorepository* dan pelacakan sampel dengan log jejak audit; *prototype* 4 iterasi; *black-box* dan uji waktu.", "14/14 skenario valid; waktu pencarian turun dari 432 s menjadi 11,8 s.", "Mengelola penyimpanan sampel, bukan data hasil uji instrumen."],
  ["darip2024", "Aplikasi layanan laboratorium pengujian lingkungan pemerintah; *black-box* dan uji beta 33 responden.", "Seluruh 20 instrumen uji lulus; skor uji beta 90,9%.", "Fokus administrasi layanan; tanpa integrasi instrumen dan notifikasi OOS."],
  ["wardojo2026", "Sistem informasi laboratorium kalibrasi berbasis web di lingkungan migas; SDLC; observasi, wawancara, dokumentasi.", "Waktu penyelesaian turun dari 5–7 menjadi 2–3 hari kerja; klien naik dari 7 menjadi 18 perusahaan.", "Mengelola administrasi layanan kalibrasi; tidak mengolah data keluaran instrumen."],
  ["agustina2024", "Evaluasi sistem informasi laboratorium pengujian kesehatan dengan indikator *six sigma* dan model HOT-fit.", "Sistem belum tersambung dengan alat sehingga input manual memicu data ganda dan laporan terlambat.", "Evaluasi sistem yang ada; tidak membangun solusi."],
  ["cao2025", "Platform data uji laboratorium industri berbasis Spring Boot dengan impor massal berkas mentah instrumen.", "Impor 9 jam dibanding ±5 hari manual; efisiensi pengolahan naik 78%; tanpa kehilangan data selama 12 bulan.", "Data sensor riset; tanpa alur sampel–validasi–LHU, spesifikasi, dan SUS."],
  ["klaytong2025", "Survei 81 laboratorium mikrobiologi tentang pemakaian instrumen otomatis dan LIMS.", "88% memakai LIMS komersial, tetapi hasil instrumen masih dientri manual pada 25–73% laboratorium.", "Survei; tidak membangun sistem."],
  ["khan2026", "Sistem informasi laboratorium berbiaya rendah dari keluaran *analyzer* dengan pelaporan melalui Telegram; studi pilot.", "TAT berkurang setengah; kesalahan pelaporan turun dari ≤10% menjadi <2,5% per hari.", "Berbasis lembar kerja; tanpa bukti berkas mentah dan logika spesifikasi."],
  ["sakypbekova2026", "Kerangka verifikasi keaslian bukti mutu LIMS laboratorium pangan dengan *hash* pada *blockchain*.", "100% modifikasi pascavalidasi terdeteksi.", "Fokus keaslian bukti; tanpa impor instrumen, rata-rata, dan notifikasi OOS."],
];
tambah(tabel([450, 1300, 2150, 2087, 1950], [
  ["No", "Peneliti", "Objek dan Metode", "Hasil", "Perbedaan dengan Penelitian Ini"],
  ...PT.map(([k, o, h, p], i) => [B(String(i + 1)), "{" + k + "}", o, h, p]),
], { size: 18 }));
tambah(spasi());

tambah(par("Posisi penelitian ini terhadap penelitian terdahulu (*state of the art*) dirangkum pada Tabel 2.2. Tanda ✓ berarti aspek dibahas, ○ berarti dibahas sebagian atau hanya melalui survei/evaluasi, dan – berarti tidak dibahas."));
tambah(tab("2.2", "Matriks *state of the art*"));
tambah(par("Keterangan aspek: A1 laboratorium pengujian industri; A2 pemindahan data instrumen tanpa entri manual; A3 penyimpanan data mentah atau jejak audit sebagai bukti; A4 perhitungan otomatis hasil; A5 pembandingan spesifikasi dan notifikasi; A6 evaluasi kuantitatif."));
const SOTA = [
  ["rahanyamtel2026", "–", "✓", "✓", "–", "–", "✓"],
  ["magdalena2026", "✓", "–", "–", "–", "–", "○"],
  ["simbolon2026", "–", "–", "○", "–", "–", "✓"],
  ["darip2024", "✓", "–", "–", "–", "–", "○"],
  ["wardojo2026", "✓", "–", "–", "–", "–", "○"],
  ["agustina2024", "○", "○", "–", "–", "–", "○"],
  ["cao2025", "○", "✓", "✓", "○", "–", "○"],
  ["klaytong2025", "–", "○", "–", "–", "–", "–"],
  ["khan2026", "–", "✓", "–", "○", "○", "○"],
  ["sakypbekova2026", "○", "–", "✓", "–", "–", "○"],
];
tambah(tabel([637, 2500, 800, 800, 800, 800, 800, 800], [
  ["No", "Penelitian", "A1", "A2", "A3", "A4", "A5", "A6"],
  ...SOTA.map(([k, ...a], i) => [B(String(i + 1)), "{" + k + "}", ...a.map(B)]),
  [B(String(SOTA.length + 1)), "**Penelitian ini**", ...["✓", "✓", "✓", "✓", "✓", "✓"].map(B)],
], { size: 20 }));
tambah(spasi());
tambah(par("Berdasarkan matriks tersebut, belum ada penelitian yang ditelaah yang menggabungkan keenam aspek. Penelitian sistem informasi laboratorium di Indonesia umumnya berfokus pada administrasi layanan dengan entri hasil secara manual {magdalena2026,darip2024,wardojo2026}, padahal ketiadaan sambungan dengan alat terbukti memicu input manual dan keterlambatan laporan {agustina2024}. Penelitian integrasi instrumen yang ada berada pada konteks klinis {rahanyamtel2026,khan2026} atau data sensor riset {cao2025}. Kebaruan penelitian ini adalah sebagai berikut."));
tambah(daftar([
  "Integrasi data GC berbasis berkas CSV pada LIMS laboratorium pengujian industri gas alam, yang mengalir hingga validasi, persetujuan, dan LHU.",
  "Ketertelusuran sesuai prinsip integritas data: setiap injeksi dan berkas mentahnya disimpan sebagai bukti, rata-rata dihitung sistem, dan penanda *Manual Mod.* diteruskan kepada supervisor.",
  "Evaluasi kuantitatif melalui ketepatan data terhadap laporan instrumen, waktu dan langkah entri per sampel, serta skor SUS.",
], "letter", "%1."));

// ---------- 2.2 Kerangka pemikiran ----------
tambah(subBab("2.2 Kerangka Pemikiran"));
tambah(par("Kerangka pemikiran disusun dengan membandingkan kondisi saat ini dengan kondisi yang seharusnya, lalu menurunkan solusi, metode, dan indikator keberhasilan dari kesenjangan tersebut, seperti pada Tabel 2.3."));
tambah(tab("2.3", "Kerangka pemikiran"));
tambah(tabel([2400, 2700, 2837], [
  ["Kondisi Saat Ini", "Kondisi yang Seharusnya", "Solusi pada Modul"],
  ["Rata-rata dua injeksi dihitung di luar sistem lalu diketik ulang untuk ±12 senyawa.", "Data berpindah dari instrumen ke sistem tanpa diketik ulang {klaytong2025,hazara2026}.", "Unggah berkas CSV; senyawa dipetakan otomatis; rata-rata dihitung sistem."],
  ["Data mentah per injeksi tidak tersimpan; perubahan manual di perangkat lunak instrumen tidak terlihat.", "Data asli tersimpan, dapat diatribusikan, dan tertelusur (ALCOA+) {miller2025,gokulakrishnan2024}.", "Setiap injeksi dan berkas CSV asli disimpan; penanda *Manual Mod.* ditampilkan kepada supervisor."],
  ["Batas spesifikasi tidak tampil saat entri; hasil OOS lambat diketahui pemohon.", "Penyimpangan segera terdeteksi dan dikomunikasikan sehingga TAT pendek {ayu2026}.", "Pembandingan otomatis dengan spesifikasi titik sampel; notifikasi OOS."],
  [{ t: "**Metode:** *prototyping* lima tahap bersama analis dan supervisor {fitrisia2025}.", span: 3 }],
  [{ t: "**Indikator keberhasilan:** kelulusan *black-box* 100%; ketepatan data 100%; waktu entri per sampel turun; skor SUS ≥ 68 {alshamari2024}.", span: 3 }],
], { size: 20 }));
tambah(spasi());

tambah(subBab("2.3 Hipotesis"));
tambah(par("Penelitian ini merupakan penelitian rekayasa perangkat lunak yang tidak menguji hubungan antarvariabel secara statistik, sehingga tidak dirumuskan hipotesis. Keberhasilan penelitian diukur dengan indikator pada Tabel 2.3."));

// =====================================================================
// BAB III ANALISIS DAN PERANCANGAN SISTEM
// =====================================================================
tambah(halBaru(), judulBabDua("BAB III", "ANALISIS DAN PERANCANGAN SISTEM"));
tambah(subBab("3.1 Analisis Sistem"));
tambah(subSub("3.1.1 Analisis Sistem yang Berjalan"));
tambah(butirJudul("3.1.1.1 Gambaran Umum Tempat Penelitian"));
tambah(par("Penelitian dilakukan di laboratorium sebuah perusahaan pengolahan gas alam cair (LNG) di Bontang, Kalimantan Timur. Laboratorium ini menguji sampel dari berbagai titik proses dan produk, termasuk komposisi gas alam menggunakan GC, untuk memastikan mutu sesuai spesifikasi. Laboratorium menerapkan SNI ISO/IEC 17025:2017, sehingga setiap hasil uji harus melalui tahap entri oleh analis, validasi, dan persetujuan oleh supervisor sebelum diterbitkan sebagai LHU. Pencatatan hasil uji saat ini dilakukan pada sistem lama (PODS), sementara LIMS berbasis web sedang dikembangkan untuk menggantikannya."));
tambah(butirJudul("3.1.1.2 Prosedur Sistem yang Berjalan"));
tambah(par("Prosedur pencatatan hasil uji komposisi gas yang berjalan saat ini diuraikan pada Tabel 3.1."));
tambah(tab("3.1", "Prosedur sistem yang berjalan"));
tambah(tabel([500, 1500, 3637, 2300], [
  ["No", "Pelaku", "Kegiatan", "Media"],
  [B("1"), "Analis", "Menginjeksikan sampel ke GC (*running* 1).", "Instrumen GC"],
  [B("2"), "Perangkat lunak GC", "Mengolah kromatogram dan menampilkan laporan *running* 1.", "Perangkat lunak instrumen"],
  [B("3"), "Analis", "Menginjeksikan ulang sampel (*running* 2) dan memperoleh laporan kedua.", "Instrumen GC"],
  [B("4"), "Analis", "Menghitung rata-rata kedua injeksi untuk setiap senyawa dan HHV.", "Kalkulator atau lembar kerja, di luar sistem"],
  [B("5"), "Analis", "Mengetik ulang nilai rata-rata ±12 senyawa satu per satu.", "Sistem lama (PODS)"],
  [B("6"), "Supervisor", "Memeriksa hasil tanpa akses ke data mentah per injeksi; bila tidak sesuai, hasil dikembalikan ke analis.", "Sistem lama (PODS)"],
  [B("7"), "Sistem lama", "Menerbitkan laporan hasil uji; pemohon mengetahui hasil OOS dari laporan atau komunikasi terpisah.", "Laporan, surel, telepon"],
], { size: 20, tengah: [0] }));
tambah(spasi());

tambah(subSub("3.1.2 Analisis Kelemahan Sistem"));
tambah(par("Kelemahan sistem yang berjalan dianalisis menggunakan kerangka PIECES {asro2024,adha2025}, seperti pada Tabel 3.2."));
tambah(tab("3.2", "Analisis PIECES sistem yang berjalan"));
tambah(tabel([1700, 3200, 3037], [
  ["Aspek", "Kelemahan Sistem Berjalan", "Usulan Perbaikan"],
  ["*Performance*", "Perhitungan rata-rata dan pengetikan ulang ±12 senyawa memperlambat entri per sampel.", "Nilai dibaca dari berkas CSV dan rata-rata dihitung otomatis."],
  ["*Information*", "Data mentah per injeksi tidak tersimpan; batas spesifikasi tidak tampil saat entri.", "Setiap injeksi dan berkas mentah disimpan; status terhadap spesifikasi ditampilkan."],
  ["*Economics*", "Waktu analis dan supervisor tersita untuk penyalinan dan pemeriksaan silang.", "Mengurangi pekerjaan berulang tanpa membeli perangkat atau lisensi baru."],
  ["*Control*", "Perubahan manual pada perangkat lunak instrumen dan kesalahan ketik tidak terdeteksi.", "Penanda *Manual Mod.*, pencatatan pengunggah dan waktu, serta bukti berkas asli."],
  ["*Efficiency*", "Data yang sama ditangani berkali-kali: dibaca, dihitung, lalu diketik.", "Satu kali unggah per injeksi; induk parameter komposisi gas menggantikan pendaftaran per senyawa."],
  ["*Service*", "Hasil OOS lambat diketahui pemohon; pelanggan mengeluhkan pelaporan dan komunikasi.", "Notifikasi OOS otomatis kepada pemohon uji setelah hasil disetujui."],
], { size: 20 }));
tambah(spasi());

tambah(subSub("3.1.3 Analisis Kebutuhan Sistem"));
tambah(butirJudul("3.1.3.1 Kebutuhan Perangkat Keras"));
tambah(par("Modul berjalan pada infrastruktur LIMS yang sudah ada sehingga tidak memerlukan perangkat keras baru. Kebutuhan perangkat keras dirangkum pada Tabel 3.3."));
tambah(tab("3.3", "Kebutuhan perangkat keras"));
tambah(tabel([2600, 5337], [
  ["Perangkat", "Keterangan"],
  ["Server aplikasi", "Server LIMS eksisting yang menjalankan Java 8 dan Apache Tomcat, dengan ruang penyimpanan untuk berkas CSV mentah."],
  ["Server basis data", "Server Oracle Database XE 11.2 eksisting."],
  ["Komputer analis", "Komputer laboratorium yang dapat membuka berkas ekspor laporan GC dan peramban web."],
  ["Komputer supervisor", "Komputer dengan peramban web untuk validasi dan persetujuan."],
  ["Komputer pengembang", "Komputer untuk pengembangan dan pengujian dengan basis data H2."],
], { size: 20 }));
tambah(spasi());
tambah(butirJudul("3.1.3.2 Kebutuhan Perangkat Lunak"));
tambah(tab("3.4", "Kebutuhan perangkat lunak"));
tambah(tabel([2600, 5337], [
  ["Perangkat Lunak", "Kegunaan"],
  ["Java 8 dan Spring Boot 2.7.18", "Bahasa pemrograman dan kerangka kerja aplikasi LIMS."],
  ["Thymeleaf", "Mesin templat antarmuka web."],
  ["Spring Security", "Autentikasi dan pengendalian akses berbasis peran."],
  ["Oracle Database XE 11.2", "Basis data produksi."],
  ["H2 Database", "Basis data pengembangan dan pengujian lokal."],
  ["Apache Maven", "Pengelolaan dependensi dan pembuatan berkas WAR."],
  ["Spring Boot Mail", "Pengiriman surel notifikasi OOS."],
  ["Peramban web", "Akses aplikasi oleh pengguna."],
], { size: 20 }));
tambah(spasi());
tambah(butirJudul("3.1.3.3 Kebutuhan Informasi"));
tambah(daftar([
  "Nilai *Norm. Amount* (%) setiap senyawa dan HHV dari setiap injeksi.",
  "Identitas injeksi: nama berkas, nama sampel, metode, instrumen, tanggal injeksi, dan kalibrasi terakhir.",
  "Penanda *Manual Mod.* dan hasil evaluasi pada laporan instrumen.",
  "Rata-rata injeksi yang dipakai per senyawa beserta statusnya terhadap batas spesifikasi.",
  "Identitas pengunggah, waktu unggah, validator, dan pemberi persetujuan.",
], "letter", "%1."));
tambah(butirJudul("3.1.3.4 Kebutuhan Pengguna"));
tambah(tab("3.5", "Kebutuhan pengguna"));
tambah(tabel([1800, 6137], [
  ["Pengguna", "Kebutuhan"],
  ["Analis", "Mengunggah berkas CSV per injeksi, melihat pratinjau, memilih injeksi yang dipakai, melihat rata-rata dan status spesifikasi, mengunduh kembali berkas mentah, serta mengirim hasil ke validasi."],
  ["Supervisor", "Melihat hasil beserta penanda *Manual Mod.* dan berkas mentahnya, memvalidasi atau mengembalikan hasil, dan menyetujui hasil."],
  ["Pemohon uji", "Menerima notifikasi bila hasil uji berada di luar spesifikasi."],
  ["Administrator", "Mengelola master parameter, sub-parameter senyawa, dan batas spesifikasi titik sampel."],
], { size: 20 }));
tambah(spasi());
tambah(butirJudul("3.1.3.5 Kebutuhan Fungsional dan Nonfungsional"));
tambah(tab("3.6", "Kebutuhan fungsional"));
tambah(tabel([900, 7037], [
  ["Kode", "Kebutuhan Fungsional"],
  [B("KF-01"), "Sistem membaca berkas CSV *Gas Analysis Report* dan menampilkan pratinjau nilai per senyawa sebelum disimpan."],
  [B("KF-02"), "Sistem memetakan nama senyawa pada berkas ke sub-parameter komposisi gas."],
  [B("KF-03"), "Sistem menyimpan setiap injeksi sebagai satu catatan beserta berkas CSV aslinya."],
  [B("KF-04"), "Sistem menghitung rata-rata hanya dari injeksi yang ditandai dipakai, dan menghitung ulang saat analis memakai atau mengeluarkan injeksi."],
  [B("KF-05"), "Sistem menampilkan peringatan untuk injeksi yang memuat penanda *Manual Mod.*"],
  [B("KF-06"), "Sistem membandingkan hasil rata-rata dengan batas minimum–maksimum titik sampel dan menandai hasil OOS."],
  [B("KF-07"), "Sistem menyediakan unduhan berkas mentah bagi analis dan supervisor."],
  [B("KF-08"), "Sistem mengirimkan notifikasi OOS kepada pemohon uji setelah hasil disetujui."],
  [B("KF-09"), "Sistem menolak berkas yang bukan laporan GC yang valid dan menampilkan pesan kesalahan."],
], { size: 20 }));
tambah(spasi());
tambah(tab("3.7", "Kebutuhan nonfungsional"));
tambah(tabel([900, 7037], [
  ["Kode", "Kebutuhan Nonfungsional"],
  [B("KN-01"), "Keamanan: hanya pengguna dengan peran yang sesuai yang dapat mengunggah, memvalidasi, dan menyetujui."],
  [B("KN-02"), "Ketertelusuran: setiap injeksi mencatat pengunggah dan waktu unggah; berkas asli tidak diubah."],
  [B("KN-03"), "Ketepatan: nilai yang disimpan sama persis dengan nilai pada laporan instrumen."],
  [B("KN-04"), "Kompatibilitas: berjalan pada Java 8 dan Oracle XE 11.2 dengan *context path* aplikasi yang ada."],
  [B("KN-05"), "*Usability*: antarmuka mudah digunakan dengan target skor SUS ≥ 68."],
], { size: 20 }));
tambah(spasi());

tambah(subSub("3.1.4 Analisis Kelayakan Sistem"));
tambah(daftar([
  "Kelayakan teknologi: modul dibangun di atas teknologi LIMS yang sudah berjalan (Java 8, Spring Boot, Oracle XE), dan berkas CSV dapat diekspor dari perangkat lunak GC tanpa perubahan instrumen.",
  "Kelayakan operasional: alur kerja analis dan supervisor tidak berubah secara mendasar; pengetikan ulang dan perhitungan manual digantikan oleh unggah berkas.",
  "Kelayakan ekonomi: tidak memerlukan pembelian perangkat keras atau lisensi baru karena memanfaatkan infrastruktur dan perangkat lunak yang sudah dimiliki.",
  "Kelayakan hukum: data tetap berada di server internal perusahaan, dan pengendalian akses serta penyimpanan bukti mendukung persyaratan SNI ISO/IEC 17025:2017.",
], "letter", "%1."));

// ---------- 3.2 Perancangan ----------
tambah(subBab("3.2 Perancangan Sistem"));
tambah(subSub("3.2.1 Perancangan Proses"));
tambah(par("Perancangan proses menggunakan pendekatan UML {muarif2025}. Aktor dan *use case* modul dijabarkan dalam bentuk tabel pada Tabel 3.8 dan Tabel 3.9."));
tambah(tab("3.8", "Definisi aktor"));
tambah(tabel([1800, 6137], [
  ["Aktor", "Deskripsi"],
  ["Analis", "Pengguna yang melakukan pengujian GC dan memasukkan hasil uji ke LIMS."],
  ["Supervisor", "Pengguna yang memvalidasi dan menyetujui hasil uji."],
  ["Pemohon Uji", "Pihak yang mengajukan sampel dan menerima notifikasi OOS."],
], { size: 20 }));
tambah(spasi());
tambah(tab("3.9", "Definisi *use case*"));
tambah(tabel([900, 2600, 1400, 3037], [
  ["Kode", "*Use Case*", "Aktor", "Deskripsi"],
  [B("UC-01"), "Unggah berkas CSV GC", "Analis", "Mengunggah satu berkas per injeksi; mencakup (*include*) UC-08 dan UC-09."],
  [B("UC-02"), "Lihat daftar *running* dan pratinjau", "Analis, Supervisor", "Menampilkan seluruh injeksi sampel beserta nilai per senyawa."],
  [B("UC-03"), "Pakai atau keluarkan injeksi", "Analis", "Menentukan injeksi yang masuk perhitungan rata-rata."],
  [B("UC-04"), "Unduh berkas mentah", "Analis, Supervisor", "Mengunduh berkas CSV asli suatu injeksi."],
  [B("UC-05"), "Validasi hasil uji", "Supervisor", "Memeriksa hasil dan memvalidasi atau mengembalikan ke analis."],
  [B("UC-06"), "Setujui hasil uji", "Supervisor", "Menyetujui hasil; memicu UC-07 bila ada OOS."],
  [B("UC-07"), "Terima notifikasi OOS", "Pemohon Uji", "Menerima surel dan notifikasi aplikasi untuk hasil OOS (*extend* dari UC-06)."],
  [B("UC-08"), "Hitung rata-rata otomatis", "Sistem", "Menghitung rata-rata injeksi yang dipakai."],
  [B("UC-09"), "Bandingkan dengan spesifikasi", "Sistem", "Menentukan status sesuai atau OOS."],
], { size: 20, tengah: [0] }));
tambah(spasi());
tambah(par("Skenario utama *use case* unggah berkas CSV GC diuraikan pada Tabel 3.10."));
tambah(tab("3.10", "Skenario *use case* UC-01 Unggah berkas CSV GC"));
tambah(tabel([2000, 5937], [
  ["Unsur", "Uraian"],
  ["Aktor", "Analis"],
  ["Prakondisi", "Sampel telah diterima dan memiliki parameter induk komposisi gas; analis telah masuk ke LIMS."],
  ["Alur utama", "1. Analis membuka halaman *Result Entry* sampel.\n2. Analis memilih berkas CSV laporan GC dan menekan Unggah.\n3. Sistem membaca berkas, memetakan senyawa, dan menampilkan pratinjau.\n4. Sistem menyimpan injeksi beserta berkas aslinya.\n5. Sistem menghitung rata-rata injeksi yang dipakai dan membandingkannya dengan spesifikasi.\n6. Sistem menampilkan daftar *running*, rata-rata, status, dan peringatan *Manual Mod.* bila ada."],
  ["Alur alternatif", "3a. Berkas bukan laporan GC yang valid: sistem menolak berkas dan menampilkan pesan kesalahan.\n3b. Ada senyawa yang tidak dikenal: sistem menampilkan peringatan dan tidak menyimpan nilai senyawa tersebut."],
  ["Pascakondisi", "Injeksi tersimpan, rata-rata dan status spesifikasi diperbarui, dan hasil siap dikirim ke validasi."],
], { size: 20 }));
tambah(spasi());
tambah(par("Prosedur sistem usulan yang menggantikan prosedur pada Tabel 3.1 diuraikan pada Tabel 3.11."));
tambah(tab("3.11", "Prosedur sistem usulan"));
tambah(tabel([500, 1500, 5937], [
  ["No", "Pelaku", "Kegiatan"],
  [B("1"), "Analis", "Menginjeksikan sampel ke GC dan mengekspor laporan setiap injeksi sebagai berkas CSV."],
  [B("2"), "Analis", "Mengunggah berkas CSV setiap injeksi ke LIMS."],
  [B("3"), "LIMS", "Membaca berkas, memetakan senyawa, menyimpan injeksi beserta berkas mentah, menghitung rata-rata, menandai *Manual Mod.*, dan membandingkan hasil dengan spesifikasi."],
  [B("4"), "Analis", "Meninjau daftar *running*, memakai atau mengeluarkan injeksi bila perlu, lalu mengirim hasil ke validasi."],
  [B("5"), "Supervisor", "Memeriksa hasil dengan membuka berkas mentah bila perlu, kemudian memvalidasi dan menyetujui."],
  [B("6"), "LIMS", "Mengirim notifikasi OOS kepada pemohon uji bila ada hasil di luar spesifikasi, lalu menerbitkan LHU."],
], { size: 20, tengah: [0] }));
tambah(spasi());

tambah(subSub("3.2.2 Perancangan Basis Data"));
tambah(par("Basis data dirancang mengikuti tahapan pemodelan ER, transformasi ke model relasional, dan perancangan fisik {aulia2025}. Entitas yang terlibat dan relasinya dirangkum pada Tabel 3.12."));
tambah(tab("3.12", "Entitas dan relasi"));
tambah(tabel([2100, 2900, 2937], [
  ["Entitas", "Deskripsi", "Relasi"],
  ["lims_sample", "Data sampel: kode sampel, titik sampel, jenis, status, pendaftaran, dan persetujuan.", "1–N ke lims_sample_test; 1–N ke lims_gc_run."],
  ["lims_sample_test", "Parameter uji per sampel beserta hasil, satuan, status, pengentri, dan validator.", "N–1 ke lims_sample; mengacu ke master parameter melalui kode uji."],
  ["lims_gc_run", "Satu baris per injeksi GC beserta nilai senyawa dan berkas mentahnya.", "N–1 ke lims_sample (kolom sample_id)."],
  ["lims_master_item", "Master data umum, antara lain parameter uji (modul TEST) termasuk induk komposisi gas dan sub-parameter senyawa, serta batas spesifikasi titik sampel (modul SPSPEC).", "Relasi rekursif induk–sub melalui parent_id."],
], { size: 20 }));
tambah(spasi());
tambah(par("Struktur tabel lims_gc_run sebagai tabel utama modul diuraikan pada Tabel 3.13."));
tambah(tab("3.13", "Struktur tabel lims_gc_run"));
tambah(tabel([2100, 1700, 4137], [
  ["Kolom", "Tipe", "Keterangan"],
  ["id", "NUMBER (PK)", "Kunci utama dari *sequence* SEQ_BLIMS_GC_RUN."],
  ["sample_id", "NUMBER", "Sampel pemilik injeksi (wajib)."],
  ["urutan", "NUMBER", "Nomor urut injeksi dalam sampel (wajib)."],
  ["dipakai", "NUMBER(1)", "Penanda injeksi dipakai dalam rata-rata."],
  ["berkas", "VARCHAR2(300)", "Nama berkas CSV asli."],
  ["nama_sample", "VARCHAR2(120)", "Nama sampel pada laporan instrumen."],
  ["metode", "VARCHAR2(120)", "Metode analisis pada laporan."],
  ["instrumen", "VARCHAR2(60)", "Nama instrumen GC."],
  ["tanggal_injeksi", "VARCHAR2(60)", "Tanggal dan waktu injeksi."],
  ["kalibrasi_terakhir", "VARCHAR2(60)", "Tanggal kalibrasi terakhir instrumen."],
  ["manual_mod", "NUMBER(1)", "Penanda data diubah manual pada perangkat lunak instrumen."],
  ["evaluasi", "VARCHAR2(60)", "Hasil evaluasi pada laporan."],
  ["evaluasi_catatan", "VARCHAR2(300)", "Catatan evaluasi pada laporan."],
  ["total_norm", "VARCHAR2(40)", "Total *Norm. Amount* (%)."],
  ["total_hhv", "VARCHAR2(40)", "Total HHV."],
  ["hhv_hitung_ulang", "VARCHAR2(40)", "HHV hasil hitung ulang pada baris evaluasi kedua."],
  ["nilai", "VARCHAR2(2000)", "Pasangan senyawa=nilai, dipisah titik koma."],
  ["diunggah_oleh", "VARCHAR2(60)", "Pengguna pengunggah."],
  ["diunggah_pada", "TIMESTAMP", "Waktu unggah."],
], { size: 20 }));
tambah(spasi());
tambah(par("Batas spesifikasi disimpan pada lims_master_item modul SPSPEC dengan kolom code berisi titik sampel, c1 berisi kode parameter, num1 dan num2 berisi batas minimum dan maksimum, serta c2 berisi target TAT dalam jam. Dengan rancangan ini, penambahan batas spesifikasi tidak memerlukan perubahan struktur tabel."));

tambah(subSub("3.2.3 Perancangan Antarmuka"));
tambah(par("Rancangan antarmuka mengikuti tata letak LIMS yang ada, yaitu menu navigasi di sisi kiri dan area kerja di sisi kanan. Rancangan setiap halaman diuraikan pada Tabel 3.14."));
tambah(tab("3.14", "Rancangan antarmuka"));
tambah(tabel([2000, 3000, 2937], [
  ["Halaman", "Elemen", "Fungsi"],
  ["*Result Entry* – Komposisi Gas", "Identitas sampel; kolom pilih berkas dan tombol Unggah; tabel daftar *running* (no, berkas, tanggal injeksi, *Manual Mod.*, dipakai, aksi); tabel rata-rata per senyawa (nilai tiap *running*, rata-rata, spesifikasi, status); kotak peringatan; tombol Kirim ke Validasi.", "Analis mengunggah berkas, meninjau injeksi, memakai atau mengeluarkan injeksi, mengunduh berkas mentah, dan mengirim hasil ke validasi."],
  ["Pratinjau Berkas", "Tabel nilai senyawa dan HHV dari satu berkas, identitas injeksi, dan tautan unduh berkas asli.", "Menampilkan isi berkas mentah tanpa mengubahnya."],
  ["*Validation* – Komposisi Gas", "Daftar sampel menunggu validasi dengan penanda *Manual Mod.* dan jumlah OOS; tabel rincian rata-rata, spesifikasi, status, dan tautan berkas mentah; kolom catatan; tombol Kembalikan ke Analis serta Validasi dan Setujui.", "Supervisor memeriksa bukti dan memutuskan hasil."],
  ["Notifikasi OOS", "Surel dan notifikasi aplikasi berisi kode sampel, titik sampel, senyawa OOS, nilai, dan batas spesifikasi.", "Memberi tahu pemohon uji tentang hasil di luar spesifikasi."],
], { size: 20 }));
tambah(spasi());

tambah(subSub("3.2.4 Rancangan Pengujian"));
tambah(par("Rancangan skenario *black-box testing* dengan teknik *equivalence partitioning* dan *boundary value analysis* {tyanafisya2025,kartono2024} diuraikan pada Tabel 3.15."));
tambah(tab("3.15", "Rancangan skenario *black-box testing*"));
tambah(tabel([800, 3400, 3737], [
  ["Kode", "Skenario", "Hasil yang Diharapkan"],
  [B("BB-01"), "Unggah berkas CSV laporan GC yang valid.", "Injeksi tersimpan dan nilai senyawa tampil sesuai laporan."],
  [B("BB-02"), "Unggah berkas yang bukan laporan GC atau berkas kosong.", "Berkas ditolak dengan pesan kesalahan."],
  [B("BB-03"), "Unggah dua injeksi untuk satu sampel.", "Rata-rata dihitung dari kedua injeksi."],
  [B("BB-04"), "Keluarkan satu injeksi dari perhitungan.", "Rata-rata dihitung ulang dari injeksi yang tersisa."],
  [B("BB-05"), "Unggah berkas dengan penanda *Manual Mod.*", "Peringatan tampil bagi analis dan supervisor."],
  [B("BB-06"), "Hasil tepat pada batas minimum atau maksimum spesifikasi.", "Status Sesuai."],
  [B("BB-07"), "Hasil sedikit di luar batas spesifikasi.", "Status OOS."],
  [B("BB-08"), "Unduh berkas mentah suatu injeksi.", "Berkas yang diunduh identik dengan berkas yang diunggah."],
  [B("BB-09"), "Supervisor menyetujui sampel dengan hasil OOS.", "Notifikasi OOS terkirim kepada pemohon uji."],
  [B("BB-10"), "Pengguna tanpa peran analis mencoba mengunggah berkas.", "Akses ditolak."],
], { size: 20 }));
tambah(spasi());
tambah(par("Uji ketepatan data dilakukan dengan membandingkan setiap nilai senyawa dan HHV pada LIMS dengan laporan instrumen menggunakan persamaan (2). Pengukuran waktu entri dilakukan pada sampel yang sama dengan cara lama dan cara baru menggunakan persamaan (3). Evaluasi *usability* menggunakan sepuluh butir kuesioner SUS dalam bahasa Indonesia dengan skala 1 (sangat tidak setuju) hingga 5 (sangat setuju) yang dihitung dengan persamaan (4) {lorincz2026}."));

// ---------- Daftar Pustaka ----------
const pustaka = [halBaru(), new Paragraph({ heading: HeadingLevel.HEADING_1, alignment: AlignmentType.CENTER, spacing: { after: 240 },
  children: [new TextRun({ text: "DAFTAR PUSTAKA", font: FONT, size: SZ, bold: true })] })];
urutan.forEach((k, i) => {
  pustaka.push(new Paragraph({ children: [new TextRun({ text: `[${i + 1}]\t`, font: FONT, size: SZ }), ...runs(REF[k].ieee)],
    alignment: AlignmentType.LEFT, tabStops: [{ type: "left", position: 567 }], indent: { left: 567, hanging: 567 },
    spacing: { line: SINGLE, after: 120 } }));
});

// =====================================================================
const kaki = (fmt) => new Footer({ children: [new Paragraph({ alignment: AlignmentType.CENTER,
  children: [new TextRun({ children: [PageNumber.CURRENT], font: FONT, size: SZ })] })] });
const halaman = { size: { width: 11906, height: 16838 }, margin: { top: 2268, left: 2268, bottom: 1701, right: 1701, footer: 850 } };
const doc = new Document({
  creator: "Belva Pranama Sriwibowo",
  title: "Draf Laporan Tugas Akhir (Bab I-III) - Belva Pranama Sriwibowo (202312066)",
  features: { updateFields: true },
  styles: {
    default: { document: { run: { font: FONT, size: SZ } } },
    paragraphStyles: [
      { id: "Heading1", name: "Heading 1", basedOn: "Normal", next: "Normal", quickFormat: true,
        run: { font: FONT, size: SZ, bold: true }, paragraph: { spacing: { before: 0, after: 240 }, keepNext: true, outlineLevel: 0 } },
      { id: "Heading2", name: "Heading 2", basedOn: "Normal", next: "Normal", quickFormat: true,
        run: { font: FONT, size: SZ, bold: true }, paragraph: { spacing: { before: 240, after: 0 }, keepNext: true, outlineLevel: 1 } },
      { id: "Heading3", name: "Heading 3", basedOn: "Normal", next: "Normal", quickFormat: true,
        run: { font: FONT, size: SZ, bold: true }, paragraph: { spacing: { before: 120, after: 0 }, keepNext: true, outlineLevel: 2 } },
    ],
  },
  numbering: { config: konfigNomor },
  sections: [
    { properties: { page: halaman }, children: sampul },
    { properties: { page: { ...halaman, pageNumbers: { start: 1, formatType: NumberFormat.LOWER_ROMAN } } }, footers: { default: kaki() }, children: depan },
    { properties: { page: { ...halaman, pageNumbers: { start: 1, formatType: NumberFormat.DECIMAL } } }, footers: { default: kaki() }, children: [...isi, ...pustaka] },
  ],
});
const tidakDipakai = Object.keys(REF).filter((k) => !urutan.includes(k));
Packer.toBuffer(doc).then((buf) => {
  fs.writeFileSync(OUT, buf);
  console.log(`Tersimpan: ${OUT}\nReferensi dikutip: ${urutan.length} (semua jurnal akses terbuka 2024–2026)`);
  if (tidakDipakai.length) console.log("Tidak dikutip:", tidakDipakai.join(", "));
});
