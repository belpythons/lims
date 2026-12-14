// Membangun docs/tugas-akhir/Proposal_TA_Belva_202312066.docx
// Format mengikuti Buku Panduan Tugas Akhir STITEK Bontang revisi 2021:
// A4, Times New Roman 12, spasi 2 (tabel & daftar pustaka spasi 1),
// margin atas 4 cm, kiri 4 cm, bawah 3 cm, kanan 3 cm, alinea menjorok 1 cm,
// sitasi IEEE bernomor menurut urutan kemunculan pertama.
// Jalankan: node docs/tugas-akhir/proposal/build_proposal_docx.js
const fs = require("fs");
const path = require("path");
const {
  Document, Packer, Paragraph, TextRun, AlignmentType, Table, TableRow, TableCell,
  WidthType, BorderStyle, ShadingType, LevelFormat, PageBreak, Footer, PageNumber,
  VerticalAlign, HeadingLevel,
  ImageRun, LineRuleType,
} = require("docx");

const ROOT = path.join(__dirname, "..");
const OUT = path.join(ROOT, "Proposal_TA_Belva_202312066.docx");
const REFS = JSON.parse(fs.readFileSync(path.join(ROOT, "referensi", "terverifikasi.json"), "utf8"));
const REF = Object.fromEntries(REFS.map((r) => [r.key, r]));
// Rujukan standar di luar terverifikasi.json
REF.rfc4180 = { key: "rfc4180", jenis: "standar", ieee: 'Y. Shafranovich, "Common Format and MIME Type for Comma-Separated Values (CSV) Files," RFC 4180, Internet Engineering Task Force, Oct. 2005, doi: 10.17487/RFC4180.' };
// Perbaikan kecil format pada entri hasil ekspor CSL
const PERBAIKAN_IEEE = {
  kaushik2018: (s) => s.replace("vol. Volume 10", "vol. 10"),
  leaman2020: (s) => s.replace("LaboratoryAccreditation", "Laboratory Accreditation"),
  white2021: (s) => s.replace(/B\*(\d)/g, "B\u0000$1"), // bintang alel HLA bukan penanda miring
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

// =====================================================================
// KONTEN
// =====================================================================
const JUDUL = "INTEGRASI DATA HASIL UJI KROMATOGRAFI GAS BERBASIS BERKAS CSV PADA *LABORATORY INFORMATION MANAGEMENT SYSTEM* UNTUK MENGURANGI TRANSKRIPSI MANUAL";

// ---------- Halaman Judul (Lampiran-1 Panduan TA) ----------
const tengah = (t, size, bold, before = 0, after = 0) => new Paragraph({ alignment: AlignmentType.CENTER,
  children: runs(t, { size, bold }), spacing: { line: SINGLE, before, after } });
const sampul = [
  tengah("Proposal Penelitian", 28, true, 200, 120),
  tengah("USULAN JUDUL TUGAS AKHIR", 28, true, 0, 600),
  tengah(JUDUL, 28, true, 0, 700),
  new Paragraph({ alignment: AlignmentType.CENTER, spacing: { before: 900, after: 1500 },
    children: [new TextRun({ text: "[Tempel di sini: lambang resmi STITEK Bontang]", font: FONT, size: 20, italics: true, color: "7F7F7F" })] }),
  tengah("Disusun Oleh:", 24, true, 0, 120),
  tengah("BELVA PRANAMA SRIWIBOWO", 24, true),
  tengah("202312066", 24, true, 0, 2600),
  tengah("PROGRAM STUDI TEKNIK INFORMATIKA", 28, true),
  tengah("SEKOLAH TINGGI TEKNOLOGI BONTANG", 28, true),
  tengah("2026", 28, true),
];

const isi = [];
const tambah = (...x) => isi.push(...x.flat());

// ---------- Judul usulan ----------
tambah(judulBab("JUDUL USULAN PENELITIAN"));
tambah(new Paragraph({ alignment: AlignmentType.CENTER, children: runs(JUDUL, { bold: true }), spacing: { line: DOUBLE, after: 240 } }));
tambah(par("Judul di atas terdiri atas 18 kata, memenuhi batas maksimal 20 kata pada Buku Panduan Tugas Akhir. Istilah *integrasi data berbasis berkas CSV* dipilih secara sengaja: data dipindahkan dari berkas laporan yang diekspor perangkat lunak instrumen, bukan melalui komunikasi langsung dengan instrumen, sehingga judul tidak menjanjikan lebih dari yang dikerjakan."));

// ---------- 1. Latar Belakang ----------
tambah(subBab("1. Latar Belakang Masalah"));
tambah(par("Laboratorium pengujian yang menerapkan SNI ISO/IEC 17025:2017 dituntut menghasilkan data uji yang valid, tertelusur, dan terkendali sejak rekaman teknis dibuat hingga laporan hasil diterbitkan {bsn2018}. Standar tersebut mengatur rekaman teknis (klausul 7.5), pelaporan hasil (klausul 7.8), serta pengendalian data dan manajemen informasi (klausul 7.11), sehingga setiap perpindahan data dari instrumen ke laporan menjadi bagian yang diperiksa dalam akreditasi {bsn2018,leaman2020}."));
tambah(par("Seiring perkembangan teknologi informasi, laboratorium beralih dari pencatatan kertas dan lembar sebar ke *Laboratory Information Management System* (LIMS). LIMS mengotomatiskan penanganan sampel, analisis, dan pelaporan sehingga mutu data meningkat, kesalahan transkripsi berkurang, dan hasil dapat diterima lebih cepat {oakley2025}. Namun, titik paling rawan tetap berada pada perpindahan data dari instrumen ke sistem informasi. Pedoman integritas data MHRA menetapkan bahwa data harus memenuhi prinsip ALCOA (*attributable, legible, contemporaneous, original, accurate*) dan bahwa setiap transkripsi manual harus diverifikasi oleh orang kedua atau oleh sistem yang tervalidasi {mhra2018}. FDA secara khusus menyatakan bahwa perubahan pada data kromatografi dan urutan injeksi harus terdokumentasi dalam jejak audit, dan tidak dapat diterima apabila data dicatat pada kertas yang dibuang setelah disalin ke rekaman permanen {fda2018}. Survei terhadap 81 laboratorium mikrobiologi klinik di Thailand menunjukkan bahwa masalah ini bersifat umum: meskipun 88% laboratorium telah memakai LIMS komersial, banyak laboratorium masih memasukkan hasil dari instrumen otomatis secara manual, yaitu 73% untuk data inkubasi, 27% untuk identifikasi bakteri, dan 25% untuk uji kepekaan antimikroba {klaytong2025}."));
tambah(par("Laboratorium sebuah perusahaan pengolahan gas alam cair (LNG) di Bontang, Kalimantan Timur, merupakan laboratorium pengujian terakreditasi yang melayani pengujian untuk kegiatan operasi kilang dan penjualan LNG. Berdasarkan hasil observasi, wawancara, dan dokumentasi rapat perencanaan tanggal 20 Agustus 2026, sistem lama yang digunakan laboratorium, PODS, menurut penuturan anggota tim laboratorium \"hanya mengubah catatan fisik jadi catatan digital\", yaitu memindahkan formulir permintaan uji dari kertas ke layar tanpa menghubungkannya dengan data instrumen. Pada pengujian komposisi gas dengan kromatografi gas (*gas chromatography*, GC), satu injeksi menghasilkan satu laporan yang memuat seluruh senyawa (nitrogen, metana, etana, propana, dan seterusnya) beserta nilai kalor (*higher heating value*, HHV). Pengujian dilakukan dalam dua injeksi (*Running 1* dan *Running 2*); analis merata-ratakan kedua hasil di luar sistem, kemudian menyalin nilai rata-rata tersebut secara manual."));
tambah(par("Kondisi tersebut menimbulkan beberapa permasalahan. Pertama, nilai mentah setiap injeksi tidak tersimpan sebagai bukti, sehingga supervisor tidak dapat memastikan bahwa nilai yang dilaporkan memang rata-rata dari berkas aslinya, sebuah kekhawatiran yang disampaikan secara eksplisit pada rapat yang sama. Kedua, penyalinan manual berpotensi menimbulkan kesalahan transkripsi dan memperlambat penerbitan laporan. Ketiga, setiap senyawa terdaftar sebagai parameter yang setara dengan pH, sehingga pendaftaran satu sampel gas menuntut pemilihan sekitar selusin parameter satu per satu. Keempat, hasil yang keluar dari spesifikasi (*out-of-specification*, OOS) belum diberitahukan secara cepat kepada pemohon."));
tambah(par("Dampak kondisi tersebut tercermin pada Laporan Survei Kepuasan Pelanggan Laboratorium tahun 2025 yang melibatkan 59 responden dari Departemen Operation, Maintenance, Technical, Supply Chain, dan surveyor. Walaupun skor kepuasan rata-rata berada pada kategori sangat baik (4,51 dari 5,00), 45% umpan balik bersifat korektif dan aspek yang paling banyak disorot adalah Pelaporan (18%) dan Komunikasi (14%). Umpan balik tertulis pelanggan antara lain menyatakan bahwa laporan hasil uji \"terkadang lama diinput di sistem\", batas spesifikasi minimum dan maksimum belum dicantumkan di samping tabel hasil, hasil OOS diharapkan segera disampaikan, dan data analisis gas/LNG tidak dapat ditarik sekaligus untuk rentang waktu tertentu. Memo manajemen laboratorium yang menyertai laporan tersebut menetapkan peningkatan sistem pelaporan hasil uji agar lebih cepat, terstandar, terintegrasi, dan mudah diakses, termasuk percepatan notifikasi hasil OOS, sebagai tindak lanjut."));
tambah(par("Berdasarkan kondisi tersebut, dibutuhkan sebuah modul pada LIMS yang memindahkan data hasil uji GC dari berkas keluaran instrumen langsung ke dalam sistem. Integrasi berbasis berkas CSV dipilih karena perangkat lunak instrumen GC di lokasi penelitian sudah mampu mengekspor laporan dalam format tersebut, sehingga tidak diperlukan perubahan pada instrumen maupun lisensi *driver* tambahan. Modul membaca berkas laporan, memetakan setiap senyawa ke sub-parameter dari satu parameter induk komposisi gas, menyimpan setiap injeksi sebagai *Running* tersendiri lengkap dengan berkas mentahnya sebagai bukti audit, menghitung rata-rata secara otomatis, menandai data yang telah diubah secara manual pada perangkat lunak instrumen (penanda *Manual Mod.*), membandingkan hasil dengan batas spesifikasi, lalu meneruskannya ke tahap validasi, persetujuan, dan Laporan Hasil Uji (LHU). Purwarupa awal modul telah tersedia pada LIMS yang dikembangkan penulis untuk lokasi penelitian; penelitian ini menyempurnakannya, melengkapinya dengan notifikasi hasil OOS, dan mengevaluasinya secara terukur."));
tambah(par("Penelitian ini memiliki perbedaan dibandingkan penelitian-penelitian sebelumnya. Penelitian LIMS di Indonesia umumnya berfokus pada pengelolaan administrasi, aset, penjadwalan, dan dokumen mutu laboratorium {saputra2020,azzumar2021,wijaya2022,wibisono2023}, sedangkan kajian internasional menunjukkan bahwa integrasi data dan otomatisasi alur kerja berkontribusi pada percepatan *turnaround time* (TAT) {ayu2026}, yang pada gilirannya memengaruhi kecepatan pengambilan keputusan oleh pengguna hasil uji {kaushik2018}. Penelitian ini menangani perpindahan data instrumen GC ke alur validasi dan pelaporan LIMS pada laboratorium pengujian industri, lengkap dengan penyimpanan data mentah sebagai bukti audit."));
tambah(par("Berdasarkan uraian tersebut, penelitian ini mengangkat judul \"Integrasi Data Hasil Uji Kromatografi Gas Berbasis Berkas CSV pada *Laboratory Information Management System* untuk Mengurangi Transkripsi Manual\"."));
tambah(subBab("1.1 Rumusan Masalah"));
tambah(par("Berdasarkan latar belakang tersebut, rumusan masalah penelitian ini adalah sebagai berikut."));
tambah(daftar([
  "Bagaimana merancang dan membangun modul yang memindahkan data hasil uji GC dari berkas keluaran instrumen ke LIMS tanpa penyalinan manual, dengan tetap menyimpan data mentah setiap injeksi sebagai bukti audit?",
  "Bagaimana menguji fungsionalitas modul dan ketepatan data yang dihasilkannya, serta seberapa besar perubahan waktu dan jumlah langkah entri hasil dibandingkan dengan alur manual?",
  "Bagaimana tingkat penerimaan analis dan supervisor laboratorium terhadap modul tersebut berdasarkan *System Usability Scale* (SUS)?",
]));
tambah(subBab("1.2 Batasan Masalah"));
tambah(par("Agar penelitian tetap terarah dan sesuai dengan rumusan masalah, ditetapkan batasan masalah sebagai berikut."));
tambah(daftar([
  "Data yang diolah adalah data komposisi gas dari instrumen GC dalam format CSV yang diekspor oleh perangkat lunak instrumen {rfc4180}.",
  "Penelitian tidak mencakup komunikasi langsung dengan instrumen (antarmuka serial atau *driver*) maupun instrumen selain GC.",
  "Modul inventori, alur persetujuan permintaan uji, dan modul sistem manajemen mutu pada LIMS berada di luar ruang lingkup penelitian.",
  "Batas spesifikasi tiap senyawa menggunakan nilai yang ditetapkan pihak laboratorium, bukan nilai yang ditentukan peneliti.",
  "Pengguna yang terlibat dalam evaluasi adalah analis dan supervisor laboratorium pada lokasi penelitian.",
]));
tambah(subBab("1.3 Kerangka Pemikiran"));
tambah(par("Kerangka pemikiran menggambarkan alur logis penelitian, mulai dari permasalahan di lokasi penelitian, peluang dan landasan yang tersedia, solusi yang diusulkan, metode pengembangan, hingga pengujian dan hasil yang diharapkan. Kerangka pemikiran penelitian ini disajikan pada Gambar 1."));
tambah(par("Permasalahan utama berupa penyalinan dan perhitungan rata-rata hasil uji GC secara manual, ketiadaan data mentah sebagai bukti, banyaknya parameter yang didaftarkan satu per satu, serta lambatnya penyampaian hasil OOS. Peluang penyelesaiannya tersedia karena perangkat lunak instrumen GC dapat mengekspor laporan ke berkas CSV dan LIMS beserta purwarupa modul sudah tersedia, sedangkan landasannya adalah persyaratan SNI ISO/IEC 17025:2017, prinsip integritas data, dan kesenjangan penelitian terdahulu. Dari keduanya dirumuskan modul integrasi data hasil uji GC berbasis berkas CSV yang dikembangkan dengan metode *prototyping*, kemudian diuji dan dievaluasi untuk memastikan bahwa transkripsi manual berkurang tanpa mengorbankan ketepatan data."));
tambah(new Paragraph({ alignment: AlignmentType.CENTER, keepNext: true, spacing: { before: 120, after: 0, line: 240, lineRule: LineRuleType.AUTO },
  children: [new ImageRun({ type: "png", data: fs.readFileSync(path.join(__dirname, "kerangka_pemikiran.png")),
    transformation: { width: 520, height: Math.round(520 * 1408 / 1600) } })] }));
tambah(keterangan("Gambar 1. Kerangka pemikiran penelitian", 120, 240));

// ---------- 2. Tujuan ----------
tambah(subBab("2. Tujuan Penelitian"));
tambah(par("Berdasarkan rumusan masalah, tujuan penelitian ini adalah sebagai berikut."));
tambah(daftar([
  ["Merancang dan membangun modul integrasi data hasil uji GC berbasis berkas CSV pada LIMS berdasarkan analisis alur pencatatan yang sedang berjalan, yang meliputi:", [
    "pembacaan berkas CSV laporan GC, khususnya kolom *Norm. Amount* (%) dan HHV;",
    "pemetaan senyawa ke sub-parameter di bawah satu parameter induk komposisi gas;",
    "penyimpanan setiap injeksi beserta berkas mentahnya dan perhitungan rata-rata otomatis;",
    "penandaan data yang diubah manual pada perangkat lunak instrumen (*Manual Mod.*);",
    "pembandingan hasil terhadap batas spesifikasi per senyawa; dan",
    "notifikasi hasil OOS kepada pemohon uji setelah hasil disetujui.",
  ]],
  "Menguji fungsionalitas modul dengan *black-box testing*, menguji ketepatan data dengan membandingkan nilai hasil impor terhadap nilai pada laporan instrumen untuk seluruh berkas uji dengan target kesesuaian 100%, serta mengukur waktu dan jumlah langkah entri hasil per sampel pada alur manual dan alur impor.",
  "Mengukur tingkat penerimaan modul oleh analis dan supervisor laboratorium menggunakan SUS dengan target skor minimal 68 {lewis2018}.",
]));

// ---------- 3. Manfaat ----------
tambah(subBab("3. Manfaat Penelitian"));
tambah(par("Penelitian ini diharapkan memberikan manfaat bagi pihak-pihak berikut."));
tambah(daftar([
  "**Bagi laboratorium**: menghilangkan penyalinan dan perhitungan rata-rata manual hasil uji GC, menyediakan data mentah setiap injeksi sebagai bukti rekaman teknis untuk audit akreditasi SNI ISO/IEC 17025:2017, serta memudahkan supervisor memeriksa data yang ditandai *Manual Mod.*",
  "**Bagi pengguna hasil uji**: hasil uji komposisi gas dapat diterima lebih cepat dan dilengkapi batas spesifikasi, serta pemohon segera diberi tahu apabila terdapat hasil OOS, sesuai harapan yang disampaikan pada survei kepuasan pelanggan.",
  "**Bagi penulis**: menerapkan ilmu rekayasa perangkat lunak, basis data, dan pengujian sistem yang diperoleh selama perkuliahan untuk menyelesaikan permasalahan nyata di industri.",
  "**Bagi Sekolah Tinggi Teknologi Bontang**: menambah referensi penelitian tentang integrasi data instrumen pada sistem informasi laboratorium industri yang dapat dikembangkan pada penelitian berikutnya.",
]));

// ---------- 4. Tinjauan Literatur ----------
tambah(subBab("4. Tinjauan Literatur"));
tambah(par("Tinjauan literatur menguraikan teori yang menjadi dasar setiap unsur pada judul penelitian, yaitu integrasi data, data hasil uji, kromatografi gas, berkas CSV, LIMS, dan transkripsi manual, serta metode pengembangan dan pengujian yang digunakan."));
tambah(subBab("4.1 Integrasi Data"));
tambah(par("Integrasi data adalah proses menyatukan data dari sumber yang berbeda sehingga dapat diakses dan diolah dalam satu sistem. Pada lingkungan laboratorium, penyatuan data dari berbagai sumber ke dalam satu platform LIMS memungkinkan data ditelusuri dan dikueri secara terpadu {grand2019}. Tinjauan pustaka 2016–2026 tentang sistem informasi laboratorium menyimpulkan bahwa integrasi data dan otomatisasi alur kerja mempercepat TAT serta mengurangi kesalahan administrasi {ayu2026}. Pada penelitian ini, integrasi data berarti perpindahan nilai hasil uji dari berkas keluaran instrumen ke basis data LIMS tanpa diketik ulang oleh analis."));
tambah(subBab("4.2 Data Hasil Uji dan Integritas Data"));
tambah(par("SNI ISO/IEC 17025:2017 merupakan adopsi identik standar internasional persyaratan umum kompetensi laboratorium pengujian dan kalibrasi {bsn2018}. Klausul 7.5 mensyaratkan rekaman teknis memuat hasil dan data asli, serta setiap perubahan rekaman dapat ditelusuri ke versi sebelumnya dengan data asli tetap disimpan. Klausul 7.11 mensyaratkan sistem manajemen informasi laboratorium divalidasi fungsinya sebelum digunakan dan perhitungan serta transfer data diperiksa secara sistematis. Akreditasi terhadap standar ini terbukti berdampak pada mutu layanan laboratorium {okezue2020}, dan prosedur akreditasi menjadikan persyaratan tersebut sebagai bahan penilaian {leaman2020}."));
tambah(par("Integritas data dijabarkan lebih rinci oleh regulator. MHRA mendefinisikan data asli (*raw data*), salinan sah (*true copy*), dan jejak audit {mhra2018}. FDA menegaskan bahwa data kromatografi harus disimpan pada setiap langkah atau injeksi dan perubahan atasnya harus terekam dalam jejak audit {fda2018}. Perbandingan persyaratan peninjauan jejak audit antara FDA 21 CFR Part 11 dan EU GMP Annex 11 juga telah dikaji {upendra2025}. Prinsip-prinsip ini menjadi dasar rancangan modul: berkas CSV asli disimpan utuh, nilai rata-rata dihitung sistem, dan penanda *Manual Mod.* dari instrumen diteruskan ke supervisor."));
tambah(subBab("4.3 Kromatografi Gas"));
tambah(par("Kromatografi gas memisahkan komponen campuran gas di dalam kolom, kemudian detektor mengukur setiap komponen yang keluar. Perangkat lunak instrumen mengolah sinyal tersebut menjadi laporan per injeksi yang memuat nama senyawa, luas puncak, dan kadar ternormalisasi, serta dapat menghitung nilai kalor. Pengolahan data kromatografi merupakan bidang riset tersendiri karena volume dan kerumitan datanya {johnsen2017}, dan sistem identifikasi serta kuantifikasi otomatis berbasis kromatografi terus dikembangkan {koga2024}. Upaya membawa data GC keluar dari instrumen ke sistem pelaporan juga telah dilakukan di Indonesia, misalnya melalui komunikasi data berbasis LabView secara nirkabel {soi2020}."));
tambah(subBab("4.4 Berkas CSV"));
tambah(par("*Comma-Separated Values* (CSV) adalah format berkas teks yang menyimpan data tabular, dengan satu baris per rekaman dan kolom yang dipisahkan koma; baris pertama dapat berisi nama kolom {rfc4180}. Format ini dipilih karena dapat diekspor oleh perangkat lunak instrumen tanpa lisensi tambahan dan dapat dibaca oleh program. Berkas CSV dari instrumen GC di lokasi penelitian memuat blok *Gas Analysis Report* dengan kolom *Compound*, *Norm. Amount* (%), dan HHV, serta baris penanda *Manual Mod.* apabila data sempat diubah secara manual. Urutan dan nama kolom dapat berbeda antarversi perangkat lunak, sehingga modul harus mengenali kolom berdasarkan namanya, bukan posisinya."));
tambah(subBab("4.5 *Laboratory Information Management System*"));
tambah(par("LIMS adalah sistem informasi yang mengelola siklus data laboratorium, mulai dari registrasi sampel, penugasan analis, entri hasil, validasi, hingga pelaporan. Implementasi LIMS mikrobiologi di Timor-Leste meningkatkan *throughput* sampel, pengelolaan data, dan pelaporan hasil, termasuk menurunkan kesalahan transkripsi, meskipun konektivitas internet serta keberlanjutan dana dan dukungan teknis tetap menjadi tantangan {oakley2025}. LIMS juga tersedia dalam bentuk sumber terbuka, misalnya MetaLIMS untuk laboratorium metagenomik {heinle2017} dan Baobab LIMS untuk *biobanking* {bendou2017}, yang kemudian dipakai untuk mengoordinasikan spesimen pada studi genetika di enam negara Afrika {oluwole2022}. Kajian komprehensif tentang LIMS juga telah dilakukan pada bidang patologi oral {prabhuvenkatesh2024}. Di Indonesia, LIMS telah dirancang dengan metode *Total Architecture Synthesis* {saputra2020}, dibangun di atas platform *ownCloud* sesuai ISO/IEC 17025:2017 {azzumar2021}, dan dikembangkan dengan metode FAST berdasarkan prinsip SNI ISO/IEC 17025:2017 {wijaya2022}."));
tambah(subBab("4.6 Transkripsi Manual dan *Turnaround Time*"));
tambah(par("Transkripsi manual adalah penyalinan data dari satu media ke media lain oleh manusia, misalnya dari laporan instrumen ke lembar sebar lalu ke sistem informasi. Karena berisiko menimbulkan kesalahan, setiap transkripsi manual harus diverifikasi oleh orang kedua atau digantikan sistem yang tervalidasi {mhra2018}. Transkripsi juga menambah waktu proses. TAT adalah selang waktu sejak sampel diterima hingga hasil diterima pengguna; penurunan TAT laboratorium terbukti memperpendek lama tinggal pasien di instalasi gawat darurat {kaushik2018}, dan proyek peningkatan mutu dapat menurunkan TAT pengujian tertentu secara nyata {white2021}. Pada penelitian ini, yang diukur adalah komponen TAT yang dipengaruhi langsung oleh modul, yaitu waktu entri hasil."));
tambah(subBab("4.7 Metode *Prototyping*"));
tambah(par("*Prototyping* adalah metode pengembangan perangkat lunak yang bersifat iteratif: purwarupa dibangun, dievaluasi pengguna, lalu diperbaiki berdasarkan umpan balik. Model *Prototyping Aspects Model* menguraikan lima aspek *prototyping*, yaitu tujuan, cakupan purwarupa, media purwarupa, penggunaan purwarupa, dan strategi eksplorasi {bjarnason2023}. Metode ini sesuai dengan penelitian ini karena purwarupa awal sudah tersedia dan perlu disempurnakan melalui iterasi bersama analis dan supervisor."));
tambah(subBab("4.8 *Black-Box Testing* dan *System Usability Scale*"));
tambah(par("*Black-box testing* menguji perangkat lunak berdasarkan masukan dan keluaran tanpa memeriksa kode program. SUS adalah kuesioner sepuluh butir berskala Likert yang menghasilkan skor 0–100 untuk menilai kebergunaan sistem {lewis2018}. Kedua metode lazim digunakan bersama, misalnya pada evaluasi aplikasi yang memakai 16 kasus uji *black-box* dan SUS dengan 58 responden hingga memperoleh skor 75,56 (*grade* B) {mahendra2022}. SUS juga dapat membandingkan kebergunaan purwarupa dan sistem yang telah berjalan dengan jumlah peserta yang kecil, yakni 10 orang {lorincz2026}."));

// ---------- 5. Penelitian Terdahulu dan SOTA ----------
tambah(subBab("5. Penelitian Terdahulu dan *State of the Art*"));
tambah(par("Untuk menjamin orisinalitas penelitian, disajikan matriks penelitian terdahulu pada Tabel 1. Penelitian yang ditelaah dibatasi pada publikasi lima tahun terakhir (2022–2026) yang naskah lengkapnya dapat diakses secara sah, sehingga hasil yang dikutip berasal dari naskah aslinya."));
tambah(keterangan("Tabel 1. Matriks penelitian terdahulu"));
tambah(tabel([400, 1150, 2000, 2250, 2137], [
  ["No", "Peneliti & Tahun", "Judul Penelitian", "Metode & Hasil", "Relevansi & Perbedaan"],
  ["1", "Oluwole dkk. (2022) {oluwole2022}", "The Implementation of Laboratory Information Management System in Multi-Site Genetics Study in Africa", "Baobab LIMS untuk koordinasi biospesimen di enam negara. Hasil: 3.144 partisipan teregistrasi; 30 sampel gagal QC teridentifikasi.", "Relevansi: LIMS mengendalikan alur sampel dan QC.\nBeda: tidak membahas data keluaran instrumen analitik."],
  ["2", "Wijaya dkk. (2022) {wijaya2022}", "Adoption of SNI ISO/IEC 17025:2017 Principles for Laboratory Management Information System Development", "Metode FAST; kebutuhan diturunkan dari klausul SNI ISO/IEC 17025:2017. Hasil: proses operasional lebih sederhana dan waktu lebih singkat.", "Relevansi: penurunan kebutuhan dari klausul 17025.\nBeda: tata kelola laboratorium, bukan data hasil uji."],
  ["3", "Wibisono dkk. (2023) {wibisono2023}", "Development of Integrated Laboratory Management Information System", "*Research and development* dan UML untuk 64 laboratorium. Hasil: sistem valid dan reliabel menurut uji respons pengguna.", "Relevansi: SI laboratorium terintegrasi di Indonesia.\nBeda: aset dan administrasi laboratorium."],
  ["4", "Oakley dkk. (2025) {oakley2025}", "Implementation of a LIMS for microbiology in Timor-Leste: challenges, mitigation strategies, and end-user experiences", "*Checklist* dan survei 19 ilmuwan serta 15 klinisi. Hasil: kesalahan transkripsi turun dan pelaporan terstandar; kendala internet dan dana.", "Relevansi: bukti LIMS menurunkan kesalahan transkripsi.\nBeda: domain klinis; tanpa multi-injeksi dan berkas mentah instrumen."],
  ["5", "Klaytong dkk. (2025) {klaytong2025}", "Assessment of utilization of automated systems and LIMS in clinical microbiology laboratories in Thailand", "Survei 81 laboratorium. Hasil: 88% memakai LIMS komersial, tetapi 73%, 27%, dan 25% masih mengentri hasil tiga jenis instrumen secara manual.", "Relevansi: entri manual dari instrumen masih umum.\nBeda: survei; penelitian ini membangun dan mengukur solusi."],
  ["6", "Ayu dkk. (2026) {ayu2026}", "Dampak Implementasi Sistem Informasi Laboratorium terhadap Efisiensi Waktu Tunggu (TAT) Pelayanan Rumah Sakit", "Tinjauan pustaka 2016–2026. Hasil: otomatisasi alur kerja dan integrasi data mempercepat TAT serta mengurangi kesalahan administrasi.", "Relevansi: dasar integrasi data untuk percepatan TAT.\nBeda: kajian pustaka; penelitian ini diuji langsung."],
], { tengah: [0] }));
tambah(spasi());
tambah(par("Posisi penelitian ini terhadap penelitian terdahulu (*state of the art*) dirangkum pada Tabel 2. Tanda ✓ berarti aspek tersebut dibahas, ○ berarti hanya dikaji melalui survei atau pustaka, dan – berarti tidak dibahas dalam publikasi yang ditelaah."));
tambah(keterangan("Tabel 2. Matriks *state of the art*"));
const B = (t) => ({ t, align: AlignmentType.CENTER });
const SOTA = ["oluwole2022", "wijaya2022", "wibisono2023", "oakley2025", "klaytong2025", "ayu2026"];
tambah(tabel([2537, 720, 720, 720, 720, 720, 720, 1080], [
  ["Aspek", ...SOTA.map((k) => "{" + k + "}"), "Penelitian ini"],
  ["Laboratorium pengujian industri", B("–"), B("–"), B("–"), B("–"), B("–"), B("–"), B("✓")],
  ["Alur sampel hingga laporan", B("✓"), B("✓"), B("–"), B("✓"), B("○"), B("○"), B("✓")],
  ["Perpindahan data instrumen ke LIMS tanpa entri manual", B("–"), B("–"), B("–"), B("–"), B("○"), B("○"), B("✓")],
  ["Data mentah per injeksi disimpan sebagai bukti audit", B("–"), B("–"), B("–"), B("–"), B("–"), B("–"), B("✓")],
  ["Pembandingan spesifikasi dan notifikasi OOS", B("–"), B("–"), B("–"), B("–"), B("–"), B("–"), B("✓")],
  ["Evaluasi kuantitatif (ketepatan data, waktu, SUS)", B("–"), B("–"), B("○"), B("○"), B("–"), B("–"), B("✓")],
]));
tambah(spasi());
tambah(par("Berdasarkan matriks tersebut, ditemukan kesenjangan (*research gap*) pada penelitian sebelumnya: LIMS terbukti menurunkan kesalahan transkripsi {oakley2025}, tetapi entri manual dari instrumen masih umum terjadi {klaytong2025}, dan penelitian LIMS di Indonesia yang ditelaah belum menyentuh data keluaran instrumen. Penelitian ini mengisi kesenjangan tersebut melalui tiga hal berikut."));
tambah(daftar([
  "Integrasi data instrumen pada laboratorium industri: data GC dipindahkan dari berkas keluaran instrumen ke alur validasi, persetujuan, dan LHU pada laboratorium pengujian LNG, bukan hanya pengelolaan administrasi laboratorium.",
  "Ketertelusuran sesuai prinsip integritas data: setiap injeksi dan berkas mentahnya disimpan sebagai bukti, rata-rata dihitung sistem secara tertelusur, dan penanda *Manual Mod.* diteruskan kepada supervisor.",
  "Evaluasi kuantitatif: modul dievaluasi melalui ketepatan data terhadap laporan instrumen, waktu dan langkah entri per sampel, serta skor SUS, bukan hanya kepuasan pengguna.",
], "letter", "%1."));

// ---------- 6. Metodologi ----------
tambah(subBab("6. Metodologi Penelitian"));
tambah(par("Metodologi penelitian menjelaskan tahapan, metode pengumpulan data, metode pengembangan sistem, serta metode pengujian dan evaluasi yang digunakan untuk menjawab rumusan masalah."));
tambah(subBab("6.1 Tahapan Penelitian"));
tambah(par("Penelitian dilaksanakan melalui tahapan berikut, yang waktunya dirinci pada Tabel 3."));
tambah(daftar([
  "Identifikasi masalah dan studi literatur.",
  "Pengumpulan data di lokasi penelitian.",
  "Analisis sistem berjalan (*as-is*) dan kebutuhan sistem.",
  "Pengembangan modul dengan metode *prototyping*.",
  "Pengujian fungsional dan uji ketepatan data.",
  "Pengukuran waktu dan langkah entri serta evaluasi SUS.",
  "Analisis hasil, penarikan kesimpulan, dan penyusunan laporan.",
]));
tambah(subBab("6.2 Metode Pengumpulan Data"));
tambah(daftar([
  "**Observasi**: mengamati langsung proses pengujian GC di laboratorium, mulai dari injeksi sampel, ekspor laporan instrumen, perhitungan rata-rata, hingga pengisian hasil ke sistem, termasuk mencatat waktu dan langkah setiap tahap sebagai data awal.",
  "**Wawancara terstruktur**: menggali kebutuhan dan kendala bersama analis dan supervisor laboratorium, antara lain daftar senyawa yang sah, satuan, aturan pembulatan, batas spesifikasi per titik sampel, dan pihak yang perlu menerima notifikasi OOS.",
  "**Dokumentasi**: mengumpulkan berkas CSV keluaran instrumen GC, transkrip rapat perencanaan, dan laporan survei kepuasan pelanggan sebagai data pendukung dan data uji.",
  "**Studi literatur**: mengkaji jurnal nasional dan internasional, standar, serta pedoman integritas data yang berkaitan dengan LIMS, data instrumen, dan evaluasi sistem sebagaimana diuraikan pada Bagian 4 dan 5.",
]));
tambah(subBab("6.3 Metode Pengembangan Sistem"));
tambah(par("Pengembangan modul menggunakan metode *prototyping* yang bersifat iteratif {bjarnason2023}. Purwarupa awal yang sudah tersedia pada LIMS menjadi titik awal, kemudian disempurnakan melalui tahapan berikut."));
tambah(daftar([
  "**Komunikasi**: menyepakati kebutuhan dengan analis dan supervisor berdasarkan hasil analisis sistem berjalan.",
  "**Perencanaan cepat**: menentukan fitur yang dikerjakan pada setiap iterasi beserta urutan prioritasnya.",
  "**Pemodelan desain cepat**: menyusun *use case diagram*, *activity diagram*, rancangan tabel basis data, dan rancangan antarmuka unggah berkas serta tinjauan hasil.",
  "**Konstruksi purwarupa**: mengimplementasikan rancangan pada LIMS yang dibangun dengan Java, Spring Boot, dan basis data Oracle.",
  "**Penyerahan dan umpan balik**: purwarupa dicoba oleh analis dan supervisor menggunakan berkas CSV nyata; umpan balik menjadi masukan iterasi berikutnya hingga kebutuhan terpenuhi.",
]));
tambah(subBab("6.4 Metode Pengujian dan Evaluasi"));
tambah(par("Pengujian dan evaluasi dilakukan untuk menjawab rumusan masalah kedua dan ketiga, dengan rincian sebagai berikut."));
tambah(daftar([
  ["**Pengujian fungsional** (*black-box testing*). Kasus uji disusun dari kebutuhan fungsional {valerian2025,syahrohim2026}, antara lain:", [
    "unggah berkas CSV yang valid dari satu injeksi dan dua injeksi;",
    "berkas dengan urutan kolom berbeda, berkas bukan CSV, dan berkas tanpa kolom wajib;",
    "senyawa yang belum terdaftar sebagai sub-parameter;",
    "berkas yang memuat penanda *Manual Mod.*;",
    "nilai di dalam dan di luar batas spesifikasi; dan",
    "pengiriman notifikasi OOS setelah hasil disetujui.",
  ]],
  "**Uji ketepatan data**. Setiap nilai hasil impor dibandingkan dengan nilai pada laporan instrumen untuk seluruh berkas uji, termasuk nilai rata-rata yang dihitung sistem dibandingkan dengan perhitungan manual. Ketepatan data dihitung dengan Persamaan (1) dengan target 100%.",
]));
tambah(keterangan("K = (N*s* / N) × 100%\u2003\u2003\u2003\u2003\u2003\u2003(1)", 120, 120));
tambah(parPolos("dengan K adalah ketepatan data, N*s* adalah jumlah nilai yang sesuai, dan N adalah jumlah seluruh nilai yang dibandingkan.", { after: 120 }));
tambah(daftar([
  "**Pengukuran waktu dan langkah entri**. Untuk sekumpulan sampel yang sama, waktu sejak laporan instrumen tersedia hingga hasil tersimpan di LIMS beserta jumlah langkahnya diukur pada alur manual dan pada alur impor. Hasil disajikan sebagai rata-rata per sampel dan persentase perubahannya dihitung dengan Persamaan (2).",
], "decimal", "3."));
tambah(keterangan("P = ((T*m* − T*i*) / T*m*) × 100%\u2003\u2003\u2003\u2003\u2003\u2003(2)", 120, 120));
tambah(parPolos("dengan P adalah persentase penurunan waktu, T*m* adalah rata-rata waktu entri alur manual, dan T*i* adalah rata-rata waktu entri alur impor.", { after: 120 }));
tambah(daftar([
  "**Evaluasi SUS**. Analis dan supervisor yang menggunakan modul mengisi sepuluh butir kuesioner SUS berskala 1–5. Untuk butir bernomor ganjil, skor kontribusi adalah nilai jawaban dikurangi 1; untuk butir bernomor genap, skor kontribusi adalah 5 dikurangi nilai jawaban. Jumlah skor kontribusi dikalikan 2,5 sehingga menghasilkan skor 0–100 {lewis2018}, seperti pada Persamaan (3). Skor rata-rata responden dibandingkan dengan target minimal 68.",
], "decimal", "4."));
tambah(keterangan("SUS = 2,5 × [Σ(X*ganjil* − 1) + Σ(5 − X*genap*)]\u2003\u2003\u2003\u2003\u2003\u2003(3)", 120, 120));
tambah(parPolos("dengan X*ganjil* dan X*genap* adalah nilai jawaban responden pada butir bernomor ganjil dan genap.", { after: 240 }));

// ---------- 7. Lokasi ----------
tambah(subBab("7. Lokasi Penelitian"));
tambah(par("Penelitian dilaksanakan di laboratorium sebuah perusahaan pengolahan gas alam cair (LNG) di Bontang, Kalimantan Timur. Laboratorium tersebut telah menerapkan SNI ISO/IEC 17025:2017 dan melayani pelanggan internal dari Departemen Operation, Maintenance, Technical, dan Supply Chain, serta surveyor yang mewakili pembeli pada kegiatan penjualan LNG dan LPG. Analisis komposisi gas rutin dilakukan pada tujuh titik sampel, mulai dari gas umpan (*feed gas*), kolom-kolom fraksionasi, hingga produk LNG, dengan dua belas senyawa per titik, menggunakan instrumen GC dan metode uji GPA 2261."));
tambah(par("Lokasi ini dipilih karena tiga alasan. Pertama, masalah penelitian terdokumentasi secara nyata melalui transkrip rapat perencanaan dan laporan survei kepuasan pelanggan. Kedua, tersedia berkas CSV keluaran instrumen GC yang sesungguhnya untuk dijadikan data uji. Ketiga, penulis memiliki akses ke LIMS yang dikembangkan untuk laboratorium ini serta ke analis dan supervisor sebagai responden evaluasi."));
tambah(par("Seluruh kegiatan pengumpulan data, pengembangan, dan evaluasi sebagaimana diuraikan pada Bagian 6 dilaksanakan di lokasi ini bersama analis dan supervisor laboratorium."));
tambah(par("Sesuai kesepakatan kerahasiaan, nama perusahaan, nama personel, dan alamat sistem internal disamarkan dalam seluruh naskah."));

// ---------- 8. Jadwal ----------
tambah(subBab("8. Jadwal Penelitian"));
tambah(par("Penelitian berlangsung enam bulan, dimulai pada 3 Agustus 2026 (Bulan I) hingga Januari 2027 (Bulan VI). Rincian kegiatan disajikan pada Tabel 3."));
tambah(keterangan("Tabel 3. Jadwal penelitian"));
const A = "808080";
const jadwal = [
  ["Studi literatur dan observasi alur pencatatan hasil uji GC", [1, 2]],
  ["Pengumpulan data: berkas CSV GC, wawancara analis dan supervisor, data batas spesifikasi", [1, 2]],
  ["Analisis sistem berjalan dan kebutuhan sistem", [2]],
  ["Perancangan sistem (UML, basis data, antarmuka)", [2, 3]],
  ["Penyempurnaan modul melalui iterasi purwarupa bersama pengguna", [3, 4]],
  ["*Black-box testing* dan uji ketepatan data", [4, 5]],
  ["Pengukuran waktu entri dan evaluasi SUS", [5]],
  ["Analisis hasil dan penyusunan naskah Tugas Akhir", [5, 6]],
  ["Seminar hasil dan ujian sidang Tugas Akhir", [6]],
];
tambah(tabel([500, 3837, 600, 600, 600, 600, 600, 600], [
  [{ t: "No", rowSpan: 2 }, { t: "Deskripsi Kegiatan", rowSpan: 2 }, { t: "Bulan", span: 6 }],
  ["I\nAgu", "II\nSep", "III\nOkt", "IV\nNov", "V\nDes", "VI\nJan"],
  ...jadwal.map(([k, b], i) => [B(String(i + 1)), k, ...[1, 2, 3, 4, 5, 6].map((n) => b.includes(n) ? { t: "", isi: A } : "")]),
], { kepala: 2 }));

// ---------- Daftar Pustaka ----------
const pustaka = [halBaru(), judulBab("DAFTAR PUSTAKA")];
urutan.forEach((k, i) => {
  let s = REF[k].ieee;
  if (PERBAIKAN_IEEE[k]) s = PERBAIKAN_IEEE[k](s);
  pustaka.push(new Paragraph({ children: [new TextRun({ text: `[${i + 1}]\t`, font: FONT, size: SZ }), ...runs(s)],
    alignment: AlignmentType.LEFT, tabStops: [{ type: "left", position: 567 }], indent: { left: 567, hanging: 567 },
    spacing: { line: SINGLE, after: 120 } }));
});

// =====================================================================
const kaki = new Footer({ children: [new Paragraph({ alignment: AlignmentType.CENTER,
  children: [new TextRun({ children: [PageNumber.CURRENT], font: FONT, size: SZ })] })] });
const halaman = { size: { width: 11906, height: 16838 }, margin: { top: 2268, left: 2268, bottom: 1701, right: 1701, footer: 850 } };
const doc = new Document({
  creator: "Belva Pranama Sriwibowo",
  title: "Proposal Tugas Akhir - Belva Pranama Sriwibowo (202312066)",
  styles: {
    default: { document: { run: { font: FONT, size: SZ } } },
    paragraphStyles: [
      { id: "Heading1", name: "Heading 1", basedOn: "Normal", next: "Normal", quickFormat: true,
        run: { font: FONT, size: SZ, bold: true }, paragraph: { spacing: { before: 0, after: 240 }, keepNext: true, outlineLevel: 0 } },
      { id: "Heading2", name: "Heading 2", basedOn: "Normal", next: "Normal", quickFormat: true,
        run: { font: FONT, size: SZ, bold: true }, paragraph: { spacing: { before: 240, after: 0 }, keepNext: true, outlineLevel: 1 } },
    ],
  },
  numbering: { config: konfigNomor },
  sections: [
    { properties: { page: { ...halaman, borders: { pageBorderTop: garis, pageBorderBottom: garis, pageBorderLeft: garis, pageBorderRight: garis } } }, children: sampul },
    { properties: { page: { ...halaman, pageNumbers: { start: 1 } } }, footers: { default: kaki }, children: [...isi, ...pustaka] },
  ],
});
Packer.toBuffer(doc).then((buf) => {
  fs.writeFileSync(OUT, buf);
  const jurnal = urutan.filter((k) => ["jurnal", "prosiding"].includes(REF[k].jenis)).length;
  console.log(`Tersimpan: ${OUT}\nReferensi: ${urutan.length} (jurnal/prosiding ${jurnal}, ${Math.round(100 * jurnal / urutan.length)}%)`);
});
