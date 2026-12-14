// Pitch deck proposal TA (±20 menit) — tata letak mengikuti templat "Modern Enterprise Business
// Pitch Deck" (20 × 11,25 in, label bagian kecil, judul besar tipis, panel setengah layar),
// warna mengikuti sistem warna LIMS (src/main/resources/static/css/lims.css).
// Jalankan: NODE_PATH=<folder node_modules berisi pptxgenjs, react-icons, react, react-dom, sharp> \
//           node docs/tugas-akhir/presentasi/build_deck.js
// apply_theme.js menulis warna tema LIMS ke dalam berkas .pptx setelah dibuat.
const path = require("path");
const pptxgen = require("pptxgenjs");
const React = require("react");
const { renderToStaticMarkup } = require("react-dom/server");
const sharp = require("sharp");
const md = require("react-icons/md");
const { applyTheme } = require(path.join(__dirname, "apply_theme.js"));

const OUT = path.join(__dirname, "..", "Pitch_Deck_TA_Belva_202312066.pptx");

// ---------- Sistem warna LIMS ----------
const HEX = {
  ink: "21332F", white: "FFFFFF", navy: "14312C", bg: "F0F4F3",
  teal: "0E9384", tealLight: "2DD4BF", amber: "D97706", red: "E11D48", soft: "5B6F69", dark: "0F1D1A",
  line: "E2E8E6", tint: "D3EFE9", sideFg: "C8D8D3", dim: "7D938C",
};
const THEME = {
  name: "LIMS Teal", headFontFace: "Arial", bodyFontFace: "Arial",
  colors: { dk1: HEX.ink, lt1: HEX.white, dk2: HEX.navy, lt2: HEX.bg, accent1: HEX.teal, accent2: HEX.tealLight,
    accent3: HEX.amber, accent4: HEX.red, accent5: HEX.soft, accent6: HEX.dark, hlink: HEX.teal, folHlink: HEX.soft },
};

const pres = new pptxgen();
pres.defineLayout({ name: "TEMPLAT", width: 20, height: 11.25 });
pres.layout = "TEMPLAT";
pres.theme = { headFontFace: THEME.headFontFace, bodyFontFace: THEME.bodyFontFace };
pres.title = "Pitch Deck Proposal TA — Integrasi Data Hasil Uji GC pada LIMS";
pres.author = "Belva Pranama Sriwibowo";
const C = pres.SchemeColor;
const K = {
  ink: C.text1, white: C.background1, navy: C.text2, bg: C.background2, teal: C.accent1, tealLight: C.accent2,
  amber: C.accent3, red: C.accent4, soft: C.accent5, dark: C.accent6,
};

// ---------- Rujukan IEEE, bernomor menurut kemunculan pertama ----------
const REF = {
  kunharyanto2024: 'S. A. Kunharyanto, R. M. Brando, R. Mayasari, E. Kristiningrum, and A. T. Agtusia, "SNI ISO/IEC 17025:2017 implementation impact on testing laboratory," J. Standardisasi, vol. 26, no. 1, pp. 31–38, 2024, doi: 10.31153/js.v26i1.1016.',
  miller2025: 'R. Miller, S. H. M. Chan, H. Whelan, and J. Gregório, "A comparison of data quality frameworks: a review," Big Data Cogn. Comput., vol. 9, no. 4, Art. no. 93, 2025, doi: 10.3390/bdcc9040093.',
  klaytong2025: 'P. Klaytong et al., "Assessment of utilization of automated systems and laboratory information management systems in clinical microbiology laboratories in Thailand," PLOS ONE, vol. 20, no. 3, Art. no. e0320074, 2025, doi: 10.1371/journal.pone.0320074.',
  hazara2026: 'A. Hazara, R. Barmanray, R. Wang, M. Kyi, and S. Fourlanos, "Lost in transcription: frequency of inaccurate manually documented point-of-care blood glucose and ketone measures in hospital," Endocrinol. Diabetes Metab., vol. 9, no. 3, Art. no. e70212, 2026, doi: 10.1002/edm2.70212.',
  lam2025: 'K. K. W. Lam et al., "Comparison of precision of a paperless electronic input method versus the conventional paper form in an andrology laboratory: a prospective study," Basic Clin. Androl., vol. 35, no. 1, 2025, doi: 10.1186/s12610-024-00248-9.',
  garcia2024: 'W. García, "Detecting CSV file dialects by table uniformity measurement and data type inference," Data Sci., vol. 7, no. 2, pp. 55–72, 2024, doi: 10.3233/DS-240062.',
  oakley2025: 'T. Oakley et al., "Implementation of a laboratory information management system (LIMS) for microbiology in Timor-Leste: challenges, mitigation strategies, and end-user experiences," BMC Med. Inform. Decis. Mak., vol. 25, no. 1, Art. no. 32, 2025, doi: 10.1186/s12911-024-02831-6.',
  otkhozoria2025: 'N. Otkhozoria, L. Petriashvili, T. Zhvania, and N. Lortkipanidze, "Information risk analysis in laboratories complying with ISO/IEC 17025 standard," Int. Sci. J. Eng. Agric., vol. 4, no. 5, pp. 50–61, 2025, doi: 10.46299/j.isjea.20250405.05.',
  gokulakrishnan2024: 'D. S. P. Gokulakrishnan and S. Venkataraman, "Ensuring data integrity: best practices and strategies in pharmaceutical industry," Intell. Pharm., vol. 3, no. 4, pp. 296–303, 2024, doi: 10.1016/j.ipha.2024.09.010.',
  vanderveen2024: 'A. M. H. van der Veen, "Credible uncertainties for natural gas properties calculated from normalised natural gas composition data," Methane, vol. 4, no. 1, Art. no. 1, 2024, doi: 10.3390/methane4010001.',
  hemani2025: 'Y. Hemani, K. Koch, O. Mendo Diaz, A. Bachofner, S. Baffelli, and D. Bleiner, "The openBIS digital platform for instrumentation and data workflow in the analytical laboratory," CHIMIA, vol. 79, no. 1–2, pp. 36–45, 2025, doi: 10.2533/chimia.2025.36.',
  ayu2026: 'B. N. Ayu, R. Anggraini, and B. Hartono, "Dampak implementasi sistem informasi laboratorium terhadap efisiensi waktu tunggu (turnaround time) pelayanan rumah sakit: sebuah literature review," RIGGS: J. Artif. Intell. Digit. Bus., vol. 5, no. 2, pp. 18314–18322, 2026, doi: 10.31004/riggs.v5i2.12100.',
  fitrisia2025: 'Y. Fitrisia and M. Owen, "Heavy equipment rental information system development using the prototyping method," J. Appl. Inform. Comput., vol. 9, no. 2, pp. 475–482, 2025, doi: 10.30871/jaic.v9i2.9231.',
  tyanafisya2025: 'A. Tyanafisya et al., "Black box testing using equivalence partitioning technique on Bakkar website," J. INSTEK (Inform. Sains Teknol.), vol. 10, no. 1, pp. 230–238, 2025, doi: 10.24252/instek.v10i1.52951.',
  lorincz2026: 'J. Lörincz, K. Barišić, and V. Vlahović, "Usability testing and the system usability scale effectiveness assessment on different sensing devices of prototype and live web system counterpart," Sensors, vol. 26, no. 2, Art. no. 679, 2026, doi: 10.3390/s26020679.',
  alshamari2024: 'M. Alshamari and M. M. Althobaiti, "Usability evaluation of wearable smartwatches using customized heuristics and system usability scale score," Future Internet, vol. 16, no. 6, Art. no. 204, 2024, doi: 10.3390/fi16060204.',
  rahanyamtel2026: 'M. H. Rahanyamtel and Susanto, "Implementasi protokol HL7 ORU^R01 pada sistem informasi laboratorium untuk integrasi analyzer dan sistem informasi rumah sakit," JATI (J. Mhs. Tek. Inform.), vol. 10, no. 1, pp. 349–355, 2026, doi: 10.36040/jati.v10i1.16679.',
  cao2025: 'J. Cao, Q. Fu, P. Li, B. Zhao, Z. Liu, and Y. Guo, "Design and implementation of a misalignment experimental data management platform for wind power equipment," Energies, vol. 18, no. 19, Art. no. 5047, 2025, doi: 10.3390/en18195047.',
  wardojo2026: 'Wardojo, V. P. I. Nuri, M. I. Alamsyah, and R. Hidayat, "Peningkatan layanan kalibrasi menggunakan aplikasi sistem informasi laboratorium PPSDM," Maj. Ilm. Swara Patra, vol. 16, no. 2, pp. 217–228, 2026, doi: 10.37525/sp/2026-2/3147.',
  magdalena2026: 'V. Magdalena and K. Christianto, "Perancangan TEKLIMS (Tekla Laboratory Information Management System) pada laboratorium lingkungan DLH berbasis website (studi kasus: PT. Tekla Amerta Utama)," JATI (J. Mhs. Tek. Inform.), vol. 10, no. 1, pp. 276–282, 2026, doi: 10.36040/jati.v10i1.16624.',
  simbolon2026: 'Y. D. Simbolon, I. Lubis, V. A. Telambanua, and A. M. Husein, "Sistem informasi biorepository berbasis web menggunakan framework Laravel 10 pada Balai Laboratorium Kesehatan Masyarakat Medan," J. Algoritma, vol. 23, no. 1, pp. 1920–1929, 2026, doi: 10.33364/algoritma/v.23-1.3572.',
  darip2024: 'M. Darip and Hamdan, "Dokumen perancangan perangkat lunak pelayanan laboratorium UPTD Dinas Lingkungan Hidup Kota Serang," J. Ilm. MEDIA SISFO, vol. 18, no. 2, pp. 150–165, 2024, doi: 10.33998/mediasisfo.2024.18.2.1701.',
  agustina2024: 'L. Agustina, L. Lazuardi, G. Y. Sanjaya, and D. Ratmasari, "Analisis total proses pengujian dan sistem informasi laboratorium di Balai Laboratorium Kesehatan dan Pengujian Alat Kesehatan Provinsi Jawa Tengah," J. Inf. Syst. Public Health, vol. 9, no. 2, pp. 60–73, 2024, doi: 10.22146/jisph.84591.',
  khan2026: 'S. A. Khan, J. Volturi, K. Pammi, and D. Saikiran, "Laboratory information system using Google Sheets and Telegram: a pilot project in Gandhi Hospital," South Asian J. Health Sci., 2026, doi: 10.25259/SAJHS_29_2025.',
  sakypbekova2026: 'M. Sakypbekova, G. Amirkhanova, A. Amirkhanov, B. Amirkhanov, A. Raeva, and Y. Fu, "Hash-anchored quality-control evidence for food-production digital twins: a Solana-based LIMS-compatible framework," Front. Food Sci. Technol., vol. 6, Art. no. 1873959, 2026, doi: 10.3389/frfst.2026.1873959.',
};
const urutan = [];
const n = (k) => { if (!REF[k]) throw new Error("Rujukan tidak dikenal: " + k); if (!urutan.includes(k)) urutan.push(k); return urutan.indexOf(k) + 1; };
const cite = (...ks) => ks.map((k) => `[${n(k)}]`).join(", ");

// ---------- Ikon ----------
async function ikon(nama, warna, px = 256) {
  const Komp = md[nama];
  if (!Komp) throw new Error("Ikon tidak ada: " + nama);
  const svg = renderToStaticMarkup(React.createElement(Komp, { color: "#" + warna, size: px }));
  const buf = await sharp(Buffer.from(svg)).png().toBuffer();
  return "image/png;base64," + buf.toString("base64");
}

// ---------- Tata letak (layout) ----------
const M = 0.9; // margin
const LOGO = "image/png;base64," + require("fs").readFileSync(path.join(__dirname, "..", "aset", "logo-stitek.png")).toString("base64");
const logo = (warna) => [{ image: { x: 13.95, y: 0.47, w: 0.62, h: 0.6, data: LOGO, altText: "Lambang STITEK Bontang" } },
  { text: { text: "STITEK BONTANG  ·  TA 2026", options: { x: 14.7, y: 0.6, w: 4.4, h: 0.4, fontSize: 13, bold: true, charSpacing: 3, color: warna, align: "left", margin: 0 } } }];
pres.defineSlideMaster({
  title: "SAMPUL", background: { color: K.bg },
  objects: [...logo(K.navy),
    { placeholder: { options: { name: "title", type: "title", x: M, y: 3.6, w: 18.2, h: 2.0, fontSize: 96, color: K.ink, align: "center", valign: "middle", margin: 0 }, text: "" } },
    { placeholder: { options: { name: "body", type: "body", x: 2, y: 5.7, w: 16, h: 1.2, fontSize: 20, bold: true, charSpacing: 2, color: K.ink, align: "center", valign: "top", margin: 0 }, text: "" } }],
});
const kontenObj = (x, w, warnaLogo) => [...logo(warnaLogo),
  { placeholder: { options: { name: "label", type: "body", x, y: 0.6, w, h: 0.45, fontSize: 18, bold: true, color: K.teal, margin: 0, valign: "top", align: "left" }, text: "" } },
  { placeholder: { options: { name: "title", type: "title", x, y: 1.15, w, h: 1.15, fontSize: 44, color: K.ink, margin: 0, valign: "top", align: "left" }, text: "" } }];
pres.defineSlideMaster({ title: "KONTEN", background: { color: K.bg }, objects: kontenObj(M, 12.5, K.navy),
  slideNumber: { x: 18.4, y: 10.35, w: 0.7, h: 0.4, fontSize: 14, bold: true, color: K.ink, align: "right" } });
pres.defineSlideMaster({ title: "KONTEN_KIRI", background: { color: K.bg }, objects: kontenObj(M, 9.0, K.white),
  slideNumber: { x: 18.4, y: 10.35, w: 0.7, h: 0.4, fontSize: 14, bold: true, color: K.white, align: "right" } });
pres.defineSlideMaster({ title: "KONTEN_KANAN", background: { color: K.bg }, objects: kontenObj(10.6, 8.5, K.navy),
  slideNumber: { x: 18.4, y: 10.35, w: 0.7, h: 0.4, fontSize: 14, bold: true, color: K.ink, align: "right" } });
pres.defineSlideMaster({
  title: "PENUTUP", background: { color: K.bg },
  objects: [...logo(K.navy),
    { placeholder: { options: { name: "title", type: "title", x: 10.6, y: 3.7, w: 8.5, h: 2.0, fontSize: 96, color: K.ink, margin: 0, valign: "middle", align: "left" }, text: "" } },
    { placeholder: { options: { name: "body", type: "body", x: 10.6, y: 5.75, w: 8.5, h: 0.6, fontSize: 20, bold: true, charSpacing: 3, color: K.ink, margin: 0, align: "left" }, text: "" } }],
});

// ---------- Utilitas ----------
let nomorObjek = 0;
const nm = (s) => `${s}-${++nomorObjek}`;
const teks = (s, t, o) => s.addText(t, { isTextBox: true, margin: 0, fontSize: 20, color: K.ink, valign: "top", objectName: nm("teks"), ...o });
const kotak = (s, o) => s.addShape(pres.shapes.ROUNDED_RECTANGLE, { rectRadius: 0.18, line: { color: HEX.line, width: 1 }, fill: { color: K.white }, objectName: nm("kartu"), ...o });
const blok = (s, o) => s.addShape(pres.shapes.RECTANGLE, { line: { type: "none" }, objectName: nm("panel"), ...o });
const sumber = (s, t, warna = K.soft) => teks(s, "Sumber: " + t, { x: M, y: 10.35, w: 16.5, h: 0.4, fontSize: 13, color: warna });
async function bulatIkon(s, nama, x, y, d, latar, warna) {
  s.addShape(pres.shapes.OVAL, { x, y, w: d, h: d, fill: { color: latar }, line: { type: "none" }, objectName: nm("bulat") });
  const p = d * 0.56;
  s.addImage({ data: await ikon(nama, warna), x: x + (d - p) / 2, y: y + (d - p) / 2, w: p, h: p, altText: nama, objectName: nm("ikon") });
}
const slide = (master, bagian, label, judul) => {
  const s = pres.addSlide({ masterName: master, sectionTitle: bagian });
  if (label) s.addText(label, { placeholder: "label" });
  if (judul) s.addText(judul, { placeholder: "title" });
  return s;
};

(async () => {
  // =================================================================== 1. HALAMAN JUDUL
  pres.addSection({ title: "Halaman Judul" });
  let s = pres.addSlide({ masterName: "SAMPUL", sectionTitle: "Halaman Judul" });
  s.addImage({ data: LOGO, x: 9.13, y: 0.75, w: 1.74, h: 1.7, altText: "Lambang STITEK Bontang", objectName: "logo-sampul" });
  s.addShape(pres.shapes.ROUNDED_RECTANGLE, { x: 7.9, y: 2.75, w: 4.2, h: 0.62, rectRadius: 0.31, fill: { color: K.teal }, line: { type: "none" }, objectName: "pil-proposal" });
  teks(s, "PROPOSAL TUGAS AKHIR", { x: 7.9, y: 2.75, w: 4.2, h: 0.62, fontSize: 16, bold: true, charSpacing: 3, color: K.white, align: "center", valign: "middle" });
  s.addText("Data GC, Tanpa Ketik Ulang", { placeholder: "title" });
  s.addText("INTEGRASI DATA HASIL UJI KROMATOGRAFI GAS BERBASIS BERKAS CSV PADA LABORATORY INFORMATION MANAGEMENT SYSTEM UNTUK MENGURANGI TRANSKRIPSI MANUAL", { placeholder: "body" });
  const kaki = [["DIPRESENTASIKAN OLEH", "Belva Pranama Sriwibowo"], ["NIM", "202312066"], ["PROGRAM STUDI", "Teknik Informatika, STITEK Bontang"], ["TAHUN", "2026"]];
  const xk = [M, 5.6, 8.6, 15.2];
  kaki.forEach(([a, b], i) => {
    teks(s, a, { x: xk[i], y: 9.6, w: 5, h: 0.35, fontSize: 12, bold: true, charSpacing: 3 });
    teks(s, b, { x: xk[i], y: 10.0, w: 6.2, h: 0.45, fontSize: 18 });
  });
  s.addNotes("Halo semuanya, terima kasih sudah meluangkan waktu. Saya Belva, dari Teknik Informatika STITEK Bontang. Hari ini saya mau cerita soal proposal tugas akhir saya. Judul resminya panjang: Integrasi Data Hasil Uji Kromatografi Gas Berbasis Berkas CSV pada LIMS untuk Mengurangi Transkripsi Manual. Kalau diringkas: bagaimana supaya data dari alat GC di laboratorium tidak perlu diketik ulang lagi. Presentasinya sekitar 20 menit, lalu kita lanjut tanya jawab.");

  // =================================================================== 2. AGENDA
  s = slide("KONTEN_KANAN", "Halaman Judul", "Agenda", "Tujuh hal yang kita bahas");
  blok(s, { x: 0, y: 0, w: 9.4, h: 11.25, fill: { color: K.dark } });
  teks(s, "07", { x: M, y: 2.4, w: 8, h: 4.2, fontSize: 250, color: K.tealLight, fontFace: "Arial" });
  teks(s, "aspek penting proposal,\nkurang lebih 20 menit", { x: M, y: 7.3, w: 7.6, h: 1.4, fontSize: 26, color: K.white });
  const agenda = [["01", "Halaman Judul", "1 mnt"], ["02", "Latar Belakang Masalah", "5 mnt"], ["03", "Tujuan Penelitian", "2 mnt"], ["04", "Tinjauan Literatur", "4 mnt"],
    ["05", "Penelitian Terdahulu dan SOTA", "4 mnt"], ["06", "Lokasi Penelitian", "1,5 mnt"], ["07", "Jadwal Penelitian", "1,5 mnt"]];
  agenda.forEach(([no, nama, mnt], i) => {
    const y = 3.0 + i * 0.98;
    teks(s, no, { x: 10.6, y, w: 1.0, h: 0.6, fontSize: 24, bold: true, color: K.teal });
    teks(s, nama, { x: 11.7, y, w: 5.8, h: 0.6, fontSize: 24 });
    teks(s, mnt, { x: 17.5, y, w: 1.6, h: 0.6, fontSize: 18, color: K.soft, align: "right" });
    if (i < agenda.length - 1) s.addShape(pres.shapes.LINE, { x: 10.6, y: y + 0.8, w: 8.5, h: 0, line: { color: HEX.line, width: 1 }, objectName: nm("garis") });
  });
  s.addNotes("Ini peta jalannya. Ada tujuh bagian, mengikuti aspek penting proposal: halaman judul yang barusan, latar belakang masalah, tujuan, tinjauan literatur, penelitian terdahulu dan state of the art, lokasi, dan terakhir jadwal. Paling lama di latar belakang, karena di situ inti ceritanya.");

  // =================================================================== 3. LATAR BELAKANG — tuntutan
  pres.addSection({ title: "Latar Belakang Masalah" });
  s = slide("KONTEN_KIRI", "Latar Belakang Masalah", "Latar Belakang  ·  1/4", "Lab harus bisa membuktikan datanya");
  teks(s, "Laboratorium pengujian dituntut menghasilkan data yang sahih dan bisa ditelusuri, bukan sekadar angka yang benar.", { x: M, y: 3.3, w: 8.6, h: 1.9, fontSize: 28, bold: true });
  teks(s, [
    { text: "SNI ISO/IEC 17025:2017 adalah standar kompetensi laboratorium pengujian yang diakui global; penerapannya menaikkan jumlah layanan dan kepuasan pelanggan " + cite("kunharyanto2024") + ".", options: { bullet: true, breakLine: true, paraSpaceAfter: 14 } },
    { text: "Integritas data dirumuskan sebagai prinsip ALCOA+: sembilan sifat yang wajib melekat pada data " + cite("miller2025") + ".", options: { bullet: true } },
  ], { x: M, y: 5.5, w: 8.6, h: 3.6, fontSize: 20 });
  blok(s, { x: 10.6, y: 0, w: 9.4, h: 11.25, fill: { color: K.dark } });
  const alcoa = [["A", "Attributable"], ["L", "Legible"], ["C", "Contemporaneous"], ["O", "Original"], ["A", "Accurate"], ["C", "Complete"], ["C", "Consistent"], ["E", "Enduring"], ["A", "Available"]];
  teks(s, "ALCOA+", { x: 11.5, y: 1.3, w: 7.6, h: 0.8, fontSize: 32, bold: true, color: K.tealLight });
  alcoa.forEach(([h, kata], i) => {
    const x = 11.5 + (i % 3) * 2.6, y = 2.6 + Math.floor(i / 3) * 2.45;
    const sorot = kata === "Original" || kata === "Attributable";
    s.addShape(pres.shapes.ROUNDED_RECTANGLE, { x, y, w: 2.35, h: 2.15, rectRadius: 0.15, fill: { color: sorot ? K.teal : K.navy }, line: { type: "none" }, objectName: nm("ubin") });
    teks(s, h, { x, y: y + 0.25, w: 2.35, h: 1.0, fontSize: 48, bold: true, color: K.white, align: "center" });
    teks(s, kata, { x: x + 0.1, y: y + 1.35, w: 2.15, h: 0.5, fontSize: 15, color: K.white, align: "center" });
  });
  teks(s, "Disorot: dua sifat yang paling dikejar penelitian ini", { x: 11.5, y: 10.0, w: 7.6, h: 0.45, fontSize: 14, italic: true, color: HEX.sideFg });
  s.addNotes("Kita mulai dari tuntutannya dulu. Laboratorium pengujian tidak cukup hanya punya angka yang benar; datanya harus bisa dibuktikan. Standarnya SNI ISO/IEC 17025:2017. Lalu ada prinsip ALCOA+, sembilan sifat data yang baik. Saya sorot dua: Original dan Attributable. Artinya data asli harus tersimpan, dan jelas siapa yang memasukkan serta kapan. Dua hal ini nanti jadi kunci solusi saya.");

  // =================================================================== 4. LATAR BELAKANG — kondisi sekarang
  s = slide("KONTEN", "Latar Belakang Masalah", "Latar Belakang  ·  2/4", "Kenyataannya: angka GC masih diketik ulang");
  const fase = [["Fase 1", "Analis menginjeksi sampel ke GC (running 1)"], ["Fase 2", "Injeksi ulang untuk running 2"], ["Fase 3", "Rata-rata dihitung di kalkulator atau lembar kerja"],
    ["Fase 4", "±12 senyawa diketik ulang satu per satu ke PODS"], ["Fase 5", "Supervisor memeriksa tanpa data mentah per injeksi"]];
  fase.forEach(([f, t], i) => {
    const x = M + i * 3.68, bahaya = i >= 2;
    s.addShape(pres.shapes.LINE, { x, y: 2.85, w: 3.4, h: 0, line: { color: bahaya ? HEX.red : HEX.teal, width: 3 }, objectName: nm("fase") });
    teks(s, f, { x, y: 3.05, w: 3.4, h: 0.5, fontSize: 22, bold: true, color: bahaya ? K.red : K.ink });
    teks(s, t, { x, y: 3.6, w: 3.4, h: 1.5, fontSize: 18 });
  });
  blok(s, { x: 0, y: 5.6, w: 20, h: 4.55, fill: { color: K.dark } });
  const masalah = [["MdCalculate", "Hitung di luar sistem", "Rata-rata dua injeksi tidak tercatat di sistem; yang masuk hanya hasil akhir."],
    ["MdFolderOff", "Bukti asli hilang", "Berkas mentah per injeksi tidak disimpan, termasuk saat data sempat diubah manual di software alat (Manual Mod.)."],
    ["MdNotificationsOff", "OOS telat sampai", "Hasil di luar spesifikasi belum diberitahukan cepat ke pemohon uji."]];
  for (const [i, [ik, j, t]] of masalah.entries()) {
    const x = M + i * 6.2;
    await bulatIkon(s, ik, x, 6.25, 1.1, K.red, HEX.white);
    teks(s, j, { x: x + 1.35, y: 6.3, w: 4.6, h: 0.6, fontSize: 24, bold: true, color: K.white });
    teks(s, t, { x: x + 1.35, y: 7.0, w: 4.6, h: 2.2, fontSize: 18, color: HEX.sideFg });
  }
  sumber(s, "observasi, wawancara analis dan supervisor (rapat 20 Agustus 2026), dan dokumentasi alur kerja laboratorium");
  s.addNotes("Sekarang kenyataannya di lapangan. Satu hasil uji komposisi gas butuh dua injeksi. Fase satu dan dua masih normal. Masalah mulai di fase tiga: rata-ratanya dihitung di kalkulator atau lembar kerja, di luar sistem. Fase empat: sekitar dua belas senyawa diketik ulang satu per satu ke sistem lama, PODS. Fase lima: supervisor memeriksa tanpa bisa melihat data mentah per injeksi. Jadi ada tiga masalah: perhitungan di luar sistem, bukti asli hilang, dan hasil OOS lambat diketahui pemohon. Ini saya dapat dari observasi dan rapat dengan analis dan supervisor pada 20 Agustus 2026.");

  // =================================================================== 5. LATAR BELAKANG — bukti
  s = slide("KONTEN", "Latar Belakang Masalah", "Latar Belakang  ·  3/4", "Ini bukan masalah kita saja");
  const stat = [["73%", "lab masih mengetik ulang hasil instrumen inkubasi ke LIMS, padahal 88% sudah punya LIMS (81 lab)", cite("klaytong2025"), K.teal],
    ["13%", "pengukuran yang dicatat manual ternyata tidak akurat (4.391 pengukuran)", cite("hazara2026"), K.teal],
    ["0,05→0,01%", "tingkat kesalahan setelah kertas diganti input elektronik", cite("lam2025"), K.teal],
    ["45%", "umpan balik pelanggan lab bersifat korektif; terbanyak Pelaporan (18%) dan Komunikasi (14%)", "Survei pelanggan lab 2025, 59 responden", K.amber]];
  stat.forEach(([angka, ket, src, warna], i) => {
    const x = M + i * 4.6;
    kotak(s, { x, y: 3.0, w: 4.25, h: 6.4 });
    teks(s, angka, { x: x + 0.35, y: 3.4, w: 3.6, h: 1.3, fontSize: angka.length > 5 ? 40 : 66, bold: true, color: warna, valign: "middle" });
    teks(s, ket, { x: x + 0.35, y: 5.0, w: 3.6, h: 3.2, fontSize: 19 });
    teks(s, src, { x: x + 0.35, y: 8.5, w: 3.6, h: 0.7, fontSize: 14, color: K.soft });
  });
  sumber(s, "nomor dalam kurung siku merujuk ke daftar pustaka di akhir presentasi (gaya IEEE)");
  s.addNotes("Apakah ini cuma masalah lokal? Ternyata tidak. Survei di 81 laboratorium di Thailand: 88% sudah pakai LIMS, tapi 73% masih mengetik ulang hasil instrumen. Di rumah sakit, 13% hasil yang dicatat manual ternyata tidak akurat. Begitu pencatatan kertas diganti input elektronik, kesalahannya turun dari 0,05% ke 0,01%. Kartu oranye ini data internal: survei pelanggan lab tahun 2025 dengan 59 responden. 45% umpan baliknya korektif, dan yang paling banyak soal pelaporan dan komunikasi.");

  // =================================================================== 6. LATAR BELAKANG — ide solusi
  s = slide("KONTEN", "Latar Belakang Masalah", "Latar Belakang  ·  4/4", "");
  teks(s, "Modul Integrasi Data GC di LIMS", { x: M, y: 1.4, w: 18.2, h: 1.2, fontSize: 56, align: "center" });
  teks(s, "Ekspor CSV dari software GC, unggah ke LIMS, selesai. Instrumen tidak perlu diubah.", { x: M, y: 2.75, w: 18.2, h: 0.6, fontSize: 22, bold: true, align: "center" });
  const solusi = [["MdUploadFile", "Unggah CSV per injeksi", "Senyawa dipetakan otomatis ke sub-parameter komposisi gas."],
    ["MdCalculate", "Rata-rata otomatis", "Dihitung dari injeksi yang dipakai; bisa pakai atau keluarkan injeksi."],
    ["MdVerified", "Bukti tersimpan", "Berkas mentah bisa diunduh lagi; penanda Manual Mod. muncul ke supervisor."],
    ["MdNotificationsActive", "Cek spesifikasi dan OOS", "Hasil dibandingkan batas min–maks; pemohon diberi notifikasi."]];
  for (const [i, [ik, j, t]] of solusi.entries()) {
    const x = M + i * 4.6;
    kotak(s, { x, y: 4.0, w: 4.25, h: 5.3 });
    await bulatIkon(s, ik, x + 1.475, 4.45, 1.3, K.teal, HEX.white);
    teks(s, j, { x: x + 0.3, y: 6.0, w: 3.65, h: 0.9, fontSize: 22, bold: true, align: "center", valign: "middle" });
    teks(s, t, { x: x + 0.3, y: 7.0, w: 3.65, h: 2.0, fontSize: 17, align: "center", color: K.soft });
  }
  teks(s, "CSV memang tidak punya standar ketat, jadi pembacanya dibuat khusus untuk susunan laporan GC yang tetap " + cite("garcia2024") + ".", { x: M, y: 9.65, w: 16.8, h: 0.5, fontSize: 16, italic: true, color: K.soft });
  s.addNotes("Dari situ muncul idenya: modul integrasi data GC di LIMS. Software GC sudah bisa ekspor laporan ke CSV. Analis tinggal unggah satu berkas per injeksi. Sistem yang memetakan senyawanya, menghitung rata-rata, menyimpan berkas mentah sebagai bukti, memberi tanda kalau ada Manual Mod., membandingkan dengan spesifikasi, dan mengirim notifikasi OOS. CSV tidak punya standar yang ketat, jadi pembacanya saya buat khusus untuk format laporan GC ini.");

  // =================================================================== 7. TUJUAN
  pres.addSection({ title: "Tujuan Penelitian" });
  s = slide("KONTEN", "Tujuan Penelitian", "Tujuan Penelitian", "Tiga hal yang ingin dicapai");
  const tujuan = [["Membangun", "Modul integrasi data GC berbasis CSV: baca dan petakan senyawa, simpan injeksi dan berkas mentah, hitung rata-rata, tandai Manual Mod., cek spesifikasi, notifikasi OOS.", "Menjawab: bagaimana membangun modulnya?"],
    ["Menguji", "Black-box testing untuk fungsi, ditambah uji ketepatan: setiap nilai di LIMS harus sama dengan laporan instrumen.", "Menjawab: apakah modul berfungsi dan datanya tepat?"],
    ["Mengukur", "Waktu dan langkah entri per sampel sebelum dan sesudah modul, ditambah skor System Usability Scale (SUS).", "Menjawab: apakah pengguna terbantu?"]];
  for (const [i, [j, t, r]] of tujuan.entries()) {
    const x = M + i * 6.15;
    await bulatIkon(s, "MdCheckCircle", x, 2.9, 1.1, HEX.tint, HEX.teal);
    teks(s, `0${i + 1}  ${j}`, { x, y: 4.2, w: 5.6, h: 0.7, fontSize: 30, bold: true });
    teks(s, t, { x, y: 5.0, w: 5.6, h: 2.4, fontSize: 19 });
    teks(s, r, { x, y: 7.45, w: 5.6, h: 0.5, fontSize: 16, italic: true, color: K.teal });
  }
  kotak(s, { x: M, y: 8.35, w: 18.2, h: 1.65, fill: { color: HEX.tint }, line: { type: "none" } });
  teks(s, "BATASAN", { x: M + 0.4, y: 8.55, w: 3, h: 0.4, fontSize: 14, bold: true, charSpacing: 3, color: K.teal });
  teks(s, "Hanya parameter komposisi gas (GC)   ·   Lewat unggah CSV, bukan koneksi langsung ke alat   ·   Di LIMS yang sudah ada: Java 8, Spring Boot, Oracle XE", { x: M + 0.4, y: 9.0, w: 17.4, h: 0.8, fontSize: 18 });
  s.addNotes("Tujuannya tiga, masing-masing menjawab satu rumusan masalah. Pertama membangun modulnya, dengan enam kemampuan yang tadi. Kedua menguji: black-box untuk fungsi, dan uji ketepatan; angka di LIMS harus sama persis dengan laporan alat. Ketiga mengukur: berapa lama dan berapa langkah entri per sampel sebelum dan sesudah, ditambah skor SUS. Supaya fokus, batasannya: hanya komposisi gas, lewat CSV, dan di LIMS yang sudah ada.");

  // =================================================================== 8. TINJAUAN LITERATUR 1
  pres.addSection({ title: "Tinjauan Literatur" });
  s = slide("KONTEN", "Tinjauan Literatur", "Tinjauan Literatur  ·  1/2", "Pondasi teori");
  const teori = [["MdStorage", "LIMS", "Mengotomasi penanganan sampel, analisis, dan pelaporan; mengurangi kesalahan transkripsi.", cite("oakley2025")],
    ["MdGppGood", "ISO 17025 dan integritas data", "Risiko informasi harus dikelola; jejak audit dan tinjauan data independen jadi praktik baku.", cite("otkhozoria2025", "gokulakrishnan2024")],
    ["MdScience", "Kromatografi gas", "Komposisi gas alam diukur GC lalu dinormalisasi; nilai kalornya penting untuk kontrak jual beli.", cite("vanderveen2024")],
    ["MdTableChart", "Berkas CSV", "Mudah dibaca manusia, tapi banyak dialek; salah baca bisa membuat data hilang.", cite("garcia2024")],
    ["MdCable", "Integrasi data instrumen", "Menyambungkan alur data instrumen ke LIMS meningkatkan efisiensi personel lab.", cite("hemani2025")],
    ["MdTimer", "Turnaround time (TAT)", "Integrasi data dan otomasi alur kerja mempercepat TAT dan keputusan.", cite("ayu2026")]];
  for (const [i, [ik, j, t, r]] of teori.entries()) {
    const x = M + (i % 3) * 6.15, y = 2.85 + Math.floor(i / 3) * 3.6;
    kotak(s, { x, y, w: 5.85, h: 3.3 });
    await bulatIkon(s, ik, x + 0.35, y + 0.35, 0.95, HEX.tint, HEX.teal);
    teks(s, j, { x: x + 1.5, y: y + 0.4, w: 4.1, h: 0.9, fontSize: 21, bold: true, valign: "middle" });
    teks(s, t, { x: x + 0.35, y: y + 1.5, w: 5.15, h: 1.4, fontSize: 17 });
    teks(s, r, { x: x + 4.6, y: y + 2.8, w: 1.0, h: 0.35, fontSize: 14, color: K.teal, bold: true, align: "right" });
  }
  s.addNotes("Masuk tinjauan literatur. Saya pakai enam konsep pondasi, semuanya dari jurnal akses terbuka tiga tahun terakhir. LIMS sebagai sistemnya. ISO 17025 dan integritas data sebagai alasan kenapa bukti harus disimpan. Kromatografi gas sebagai sumber datanya. CSV sebagai jembatan datanya, dengan risiko beda dialek. Integrasi data instrumen sebagai pendekatannya. Dan TAT sebagai dampak yang diharapkan.");

  // =================================================================== 9. TINJAUAN LITERATUR 2
  s = slide("KONTEN", "Tinjauan Literatur", "Tinjauan Literatur  ·  2/2", "Cara membangun dan mengukurnya");
  teks(s, "Prototyping: purwarupa dicoba pengguna sejak awal supaya tidak salah paham " + cite("fitrisia2025"), { x: M, y: 2.7, w: 18.2, h: 0.5, fontSize: 20, bold: true });
  const tahap = ["Komunikasi", "Perencanaan cepat", "Desain cepat", "Konstruksi purwarupa", "Umpan balik"];
  tahap.forEach((t, i) => {
    const x = M + i * 3.68;
    s.addShape(pres.shapes.CHEVRON, { x, y: 3.45, w: 3.55, h: 1.15, fill: { color: i === 4 ? K.teal : K.navy }, line: { type: "none" }, objectName: nm("tahap") });
    teks(s, t, { x: x + 0.5, y: 3.45, w: 2.6, h: 1.15, fontSize: 17, bold: true, color: K.white, align: "center", valign: "middle" });
  });
  teks(s, "berulang sampai modul diterima analis dan supervisor", { x: M, y: 4.75, w: 18.2, h: 0.4, fontSize: 15, italic: true, color: K.soft });
  const ukur = [["L = 100%", "Kelulusan black-box", "Equivalence partitioning dan boundary value", cite("tyanafisya2025")],
    ["K = 100%", "Ketepatan data", "Nilai di LIMS = nilai di laporan instrumen", "data primer"],
    ["P ↓", "Waktu entri per sampel", "Dibandingkan sebelum dan sesudah modul", "data primer"],
    ["SUS ≥ 68", "Usability", "68 = rata-rata; di atas 80 sangat baik", cite("lorincz2026", "alshamari2024")]];
  ukur.forEach(([a, j, t, r], i) => {
    const x = M + i * 4.6;
    kotak(s, { x, y: 5.6, w: 4.25, h: 4.3 });
    teks(s, a, { x: x + 0.35, y: 5.95, w: 3.6, h: 1.1, fontSize: 44, bold: true, color: K.teal, valign: "middle" });
    teks(s, j, { x: x + 0.35, y: 7.2, w: 3.6, h: 0.6, fontSize: 21, bold: true });
    teks(s, t, { x: x + 0.35, y: 7.85, w: 3.6, h: 1.2, fontSize: 17, color: K.soft });
    teks(s, r, { x: x + 0.35, y: 9.25, w: 3.6, h: 0.4, fontSize: 14, bold: true, color: K.teal });
  });
  s.addNotes("Lalu bagaimana membangun dan mengukurnya. Metodenya prototyping lima tahap, dan diulang sampai analis dan supervisor puas. Ukuran keberhasilannya empat. L, kelulusan black-box, targetnya seratus persen. K, ketepatan data, juga seratus persen; tidak boleh ada satu angka pun yang berbeda dari laporan alat. P, waktu entri per sampel, harus turun. Dan SUS minimal 68, karena 68 itu batas rata-rata.");

  // =================================================================== 10. PENELITIAN TERDAHULU
  pres.addSection({ title: "Penelitian Terdahulu dan SOTA" });
  s = slide("KONTEN", "Penelitian Terdahulu dan SOTA", "Penelitian Terdahulu  ·  1/3", "Yang sudah dikerjakan orang lain");
  teks(s, "10 penelitian 2024–2026 ditelaah. Ini empat yang paling dekat.", { x: M, y: 2.6, w: 18.2, h: 0.5, fontSize: 22, bold: true });
  const terdahulu = [["rahanyamtel2026", "Gerbang HL7: analyzer ke sistem informasi lab RS", "10/10 uji fungsional lulus; data mentah dan terverifikasi disimpan terpisah", "Klinis, protokol HL7, tanpa cek spesifikasi dan SUS"],
    ["cao2025", "Platform data uji lab industri (Spring Boot), impor berkas mentah", "Impor 9 jam vs ±5 hari manual; efisiensi pengolahan naik 78%", "Data sensor riset, tanpa alur sampel sampai LHU"],
    ["wardojo2026", "Sistem informasi lab kalibrasi di lingkungan migas", "Waktu layanan 5–7 hari jadi 2–3 hari kerja", "Administrasi layanan, tidak mengolah data instrumen"],
    ["magdalena2026", "LIMS web lab lingkungan menuju ISO 17025", "12 kasus black-box valid (100%)", "Hasil uji tetap dientri manual"]];
  terdahulu.forEach(([k, o, h, b], i) => {
    const x = M + (i % 2) * 9.25, y = 3.4 + Math.floor(i / 2) * 3.4;
    kotak(s, { x, y, w: 8.95, h: 3.1 });
    teks(s, `${cite(k)}  ${o}`, { x: x + 0.35, y: y + 0.3, w: 8.25, h: 0.8, fontSize: 19, bold: true });
    teks(s, [{ text: "Hasil  ", options: { bold: true, color: K.teal } }, { text: h }], { x: x + 0.35, y: y + 1.15, w: 8.25, h: 0.85, fontSize: 17 });
    teks(s, [{ text: "Bedanya  ", options: { bold: true, color: K.red } }, { text: b }], { x: x + 0.35, y: y + 2.05, w: 8.25, h: 0.85, fontSize: 17 });
  });
  s.addNotes("Bagian penelitian terdahulu. Saya menelaah sepuluh penelitian dari tahun 2024 sampai 2026. Empat yang paling dekat: Rahanyamtel menyambungkan analyzer ke sistem informasi lab memakai HL7, tapi itu di lingkungan klinis. Cao membangun platform data uji industri dengan Spring Boot dan impor berkas mentah, tapi untuk data sensor riset. Wardojo membuat sistem lab kalibrasi di lingkungan migas yang memangkas waktu layanan, tapi tidak menyentuh data instrumen. Magdalena membuat LIMS untuk lab lingkungan, tapi hasilnya tetap diketik manual.");

  // =================================================================== 11. SOTA
  s = slide("KONTEN", "Penelitian Terdahulu dan SOTA", "State of the Art  ·  2/3", "Matriks state of the art");
  const aspek = ["Lab uji industri", "Data instrumen tanpa entri manual", "Bukti data mentah / jejak audit", "Hitung otomatis", "Cek spesifikasi dan notifikasi", "Evaluasi kuantitatif"];
  const sota = [["rahanyamtel2026", "–✓✓––✓"], ["magdalena2026", "✓––––○"], ["simbolon2026", "––○––✓"], ["darip2024", "✓––––○"], ["wardojo2026", "✓––––○"],
    ["agustina2024", "○○–––○"], ["cao2025", "○✓✓○–○"], ["klaytong2025", "–○––––"], ["khan2026", "–✓–○○○"], ["sakypbekova2026", "○–✓––○"]];
  const sel = (t, o = {}) => ({ text: t, options: { align: "center", valign: "middle", fontSize: 16, ...o } });
  const nama = { rahanyamtel2026: "Rahanyamtel 2026", magdalena2026: "Magdalena 2026", simbolon2026: "Simbolon 2026", darip2024: "Darip 2024", wardojo2026: "Wardojo 2026",
    agustina2024: "Agustina 2024", cao2025: "Cao 2025", klaytong2025: "Klaytong 2025", khan2026: "Khan 2026", sakypbekova2026: "Sakypbekova 2026" };
  const baris = [[sel("Penelitian", { bold: true, align: "left", fill: { color: HEX.navy }, color: HEX.white }), ...aspek.map((a) => sel(a, { bold: true, fontSize: 14, fill: { color: HEX.navy }, color: HEX.white }))],
    ...sota.map(([k, v]) => [sel(`${nama[k]} ${cite(k)}`, { align: "left" }), ...[...v].map((c) => sel(c, { color: c === "✓" ? HEX.teal : HEX.soft, bold: c === "✓", fontSize: 18 }))]),
    [sel("Penelitian ini", { bold: true, align: "left", fill: { color: HEX.teal }, color: HEX.white }), ...aspek.map(() => sel("✓", { bold: true, fontSize: 18, fill: { color: HEX.teal }, color: HEX.white }))]];
  s.addTable(baris, { x: M, y: 2.55, w: 18.2, colW: [4.4, 2.3, 2.3, 2.3, 2.3, 2.3, 2.3], rowH: [0.85, ...Array(11).fill(0.55)], border: { type: "solid", pt: 1, color: HEX.line },
    fill: { color: HEX.white }, color: HEX.ink, fontFace: "Arial", margin: [0.04, 0.1, 0.04, 0.1], objectName: "tabel-sota" });
  teks(s, "✓ dibahas   ○ sebagian / hanya survei atau evaluasi   – tidak dibahas", { x: M, y: 10.35, w: 14, h: 0.4, fontSize: 14, color: K.soft });
  s.addNotes("Kalau kesepuluh penelitian itu dijajarkan pada enam aspek, polanya kelihatan. Ada yang kuat di integrasi instrumen tapi bukan di lab industri. Ada yang di lab pengujian tapi masih entri manual. Belum ada satu pun yang centang semua. Baris teal paling bawah adalah posisi penelitian saya: mencakup keenam aspek.");

  // =================================================================== 12. KEBARUAN
  s = slide("KONTEN_KANAN", "Penelitian Terdahulu dan SOTA", "Celah dan Kebaruan  ·  3/3", "Di sinilah posisi penelitian ini");
  blok(s, { x: 0, y: 0, w: 9.4, h: 11.25, fill: { color: K.dark } });
  teks(s, "Celah", { x: M, y: 2.2, w: 7.8, h: 0.8, fontSize: 32, bold: true, color: K.tealLight });
  teks(s, "Penelitian di Indonesia umumnya mengurus administrasi layanan dengan hasil yang tetap diketik manual " + cite("magdalena2026", "darip2024", "wardojo2026") + ", padahal lab yang tidak tersambung ke alat terbukti mengalami data ganda dan laporan terlambat " + cite("agustina2024") + ".",
    { x: M, y: 3.2, w: 7.8, h: 4.2, fontSize: 22, color: K.white });
  teks(s, "Integrasi instrumen yang ada masih di konteks klinis atau data sensor riset " + cite("rahanyamtel2026", "khan2026", "cao2025") + ".", { x: M, y: 6.4, w: 7.8, h: 1.8, fontSize: 20, color: HEX.sideFg });
  const baru = [["a", "Data GC di lab uji industri", "Dari berkas CSV instrumen sampai validasi, persetujuan, dan LHU di laboratorium gas alam."],
    ["b", "Tertelusur sesuai ALCOA+", "Setiap injeksi dan berkas mentahnya disimpan; rata-rata dihitung sistem; Manual Mod. diteruskan ke supervisor."],
    ["c", "Dievaluasi dengan angka", "Ketepatan data, waktu dan langkah entri, serta skor SUS, bukan sekadar kepuasan."]];
  baru.forEach(([h, j, t], i) => {
    const y = 3.0 + i * 2.45;
    s.addShape(pres.shapes.OVAL, { x: 10.6, y, w: 0.9, h: 0.9, fill: { color: K.teal }, line: { type: "none" }, objectName: nm("huruf") });
    teks(s, h, { x: 10.6, y, w: 0.9, h: 0.9, fontSize: 26, bold: true, color: K.white, align: "center", valign: "middle" });
    teks(s, j, { x: 11.8, y: y + 0.05, w: 7.3, h: 0.6, fontSize: 24, bold: true });
    teks(s, t, { x: 11.8, y: y + 0.7, w: 7.3, h: 1.4, fontSize: 18, color: K.soft });
  });
  s.addNotes("Jadi celahnya: penelitian lokal masih mengurus administrasi, padahal tidak tersambung ke alat itu terbukti bikin masalah. Integrasi instrumen yang ada pun di konteks lain. Kebaruan saya tiga. A: data GC di lab uji industri, mengalir sampai LHU. B: tertelusur sesuai ALCOA+, karena setiap injeksi dan berkas mentahnya disimpan. C: dievaluasi dengan angka, bukan cuma 'pengguna puas'.");

  // =================================================================== 13. LOKASI
  pres.addSection({ title: "Lokasi Penelitian" });
  s = slide("KONTEN_KANAN", "Lokasi Penelitian", "Lokasi Penelitian", "Di mana dan dengan cara apa");
  blok(s, { x: 0, y: 0, w: 9.4, h: 11.25, fill: { color: K.dark } });
  await bulatIkon(s, "MdLocationOn", M, 2.4, 1.6, K.teal, HEX.white);
  teks(s, "Bontang,\nKalimantan Timur", { x: M, y: 4.4, w: 8, h: 2.2, fontSize: 48, bold: true, color: K.white });
  teks(s, "Laboratorium sebuah perusahaan pengolahan gas alam cair (LNG)", { x: M, y: 6.8, w: 7.8, h: 1.3, fontSize: 24, color: HEX.sideFg });
  teks(s, "Nama perusahaan, server, dan personel sengaja tidak disebut.", { x: M, y: 9.6, w: 7.8, h: 0.8, fontSize: 15, italic: true, color: HEX.dim });
  teks(s, [{ text: "Objek: ", options: { bold: true, color: K.teal } }, { text: "alur hasil uji komposisi gas, dari GC sampai Laporan Hasil Uji di LIMS." }], { x: 10.6, y: 2.65, w: 8.5, h: 1.0, fontSize: 20 });
  const kumpul = [["MdVisibility", "Observasi", "Alur kerja analis dari injeksi sampai pengetikan hasil."],
    ["MdForum", "Wawancara", "Analis dan supervisor, termasuk rapat 20 Agustus 2026."],
    ["MdDescription", "Dokumentasi", "Berkas CSV GC, daftar senyawa, batas spesifikasi, survei pelanggan 2025."],
    ["MdMenuBook", "Studi literatur", "Jurnal akses terbuka terbitan 2024–2026."]];
  for (const [i, [ik, j, t]] of kumpul.entries()) {
    const y = 4.0 + i * 1.6;
    await bulatIkon(s, ik, 10.6, y, 1.05, HEX.tint, HEX.teal);
    teks(s, j, { x: 11.95, y: y - 0.05, w: 7.1, h: 0.5, fontSize: 21, bold: true });
    teks(s, t, { x: 11.95, y: y + 0.45, w: 7.1, h: 0.9, fontSize: 17, color: K.soft });
  }
  s.addNotes("Lokasinya di Bontang, Kalimantan Timur: laboratorium sebuah perusahaan pengolahan LNG. Identitas perusahaan sengaja saya samarkan. Objeknya alur hasil uji komposisi gas, dari GC sampai LHU. Datanya saya kumpulkan dengan empat cara: observasi, wawancara termasuk rapat 20 Agustus, dokumentasi berupa berkas CSV asli dan data spesifikasi, serta studi literatur.");

  // =================================================================== 14. JADWAL
  pres.addSection({ title: "Jadwal Penelitian" });
  s = slide("KONTEN", "Jadwal Penelitian", "Jadwal Penelitian", "Enam bulan, mulai 3 Agustus 2026");
  const bulan = ["Agu", "Sep", "Okt", "Nov", "Des", "Jan"];
  const kegiatan = [["Studi literatur dan observasi", [1, 2]], ["Pengumpulan data (CSV, wawancara, spesifikasi)", [1, 2]], ["Analisis sistem berjalan dan kebutuhan", [2, 2]],
    ["Perancangan proses, basis data, antarmuka", [2, 3]], ["Konstruksi dan iterasi purwarupa", [3, 4]], ["Black-box testing dan uji ketepatan data", [4, 5]],
    ["Pengukuran waktu entri dan SUS", [5, 5]], ["Analisis hasil dan penulisan naskah", [5, 6]], ["Seminar hasil dan sidang", [6, 6]]];
  const X0 = 7.6, LB = 1.9, Y0 = 3.2, TB = 0.72;
  bulan.forEach((b, i) => teks(s, b + (i === 5 ? " '27" : " '26"), { x: X0 + i * LB, y: 2.6, w: LB, h: 0.45, fontSize: 16, bold: true, color: K.soft, align: "center" }));
  kegiatan.forEach(([k, [a, b]], i) => {
    const y = Y0 + i * TB;
    if (i % 2 === 0) blok(s, { x: M, y, w: 18.1, h: TB, fill: { color: K.white } });
    teks(s, k, { x: M + 0.25, y, w: 6.4, h: TB, fontSize: 17, valign: "middle" });
    s.addShape(pres.shapes.ROUNDED_RECTANGLE, { x: X0 + (a - 1) * LB + 0.1, y: y + 0.17, w: (b - a + 1) * LB - 0.2, h: TB - 0.34, rectRadius: 0.19,
      fill: { color: i >= 5 ? K.teal : K.navy }, line: { type: "none" }, objectName: nm("batang") });
  });
  teks(s, "Analisis dan perancangan (Bab I–III)", { x: M, y: 10.0, w: 6, h: 0.4, fontSize: 14, color: K.navy, bold: true });
  teks(s, "Pengujian, evaluasi, dan sidang", { x: 7.6, y: 10.0, w: 6, h: 0.4, fontSize: 14, color: K.teal, bold: true });
  s.addNotes("Jadwalnya enam bulan, dari 3 Agustus 2026 sampai Januari 2027. Dua bulan pertama untuk literatur, observasi, dan pengumpulan data. September sampai Oktober analisis dan perancangan. Oktober sampai November membangun dan mengulang purwarupa. November sampai Desember pengujian, pengukuran waktu, dan SUS. Januari seminar hasil dan sidang.");

  // =================================================================== 15. PENUTUP
  pres.addSection({ title: "Penutup" });
  s = pres.addSlide({ masterName: "PENUTUP", sectionTitle: "Penutup" });
  blok(s, { x: 0, y: 0, w: 9.4, h: 11.25, fill: { color: K.dark } });
  await bulatIkon(s, "MdQuestionAnswer", 3.3, 3.2, 2.8, K.teal, HEX.white);
  teks(s, "Satu unggahan CSV menggantikan perhitungan dan ketikan ulang ±12 senyawa per sampel.", { x: M, y: 6.6, w: 7.6, h: 2.0, fontSize: 24, color: K.white, align: "center" });
  s.addText("Terima Kasih", { placeholder: "title" });
  s.addText("SESI TANYA JAWAB", { placeholder: "body" });
  teks(s, "PRESENTER", { x: 10.6, y: 9.6, w: 4, h: 0.35, fontSize: 12, bold: true, charSpacing: 3 });
  teks(s, "Belva Pranama Sriwibowo", { x: 10.6, y: 10.0, w: 4.6, h: 0.45, fontSize: 18 });
  teks(s, "NIM", { x: 15.8, y: 9.6, w: 3.3, h: 0.35, fontSize: 12, bold: true, charSpacing: 3, align: "right" });
  teks(s, "202312066", { x: 15.8, y: 10.0, w: 3.3, h: 0.45, fontSize: 18, align: "right" });
  s.addNotes("Kalau harus diringkas jadi satu kalimat: satu unggahan CSV menggantikan perhitungan dan ketikan ulang sekitar dua belas senyawa per sampel, sambil menyimpan buktinya. Terima kasih, saya buka sesi tanya jawab.");

  // =================================================================== 16. DAFTAR PUSTAKA (lampiran)
  const PER = Math.ceil(urutan.length / 3);
  for (let h = 0; h < urutan.length; h += PER) {
    s = slide("KONTEN", "Penutup", "Lampiran", "Daftar pustaka" + (urutan.length > PER ? ` (${h / PER + 1}/${Math.ceil(urutan.length / PER)})` : ""));
    const ks = urutan.slice(h, h + PER);
    [ks.slice(0, Math.ceil(ks.length / 2)), ks.slice(Math.ceil(ks.length / 2))].forEach((kk, c) => {
      if (!kk.length) return;
      teks(s, kk.map((k, i) => ({ text: `[${urutan.indexOf(k) + 1}] ${REF[k]}`, options: { breakLine: i < kk.length - 1, paraSpaceAfter: 12 } })),
        { x: M + c * 9.25, y: 2.55, w: 8.95, h: 7.6, fontSize: 16, color: K.ink });
    });
    teks(s, "Semua rujukan: jurnal akses terbuka terbitan 2024–2026, gaya IEEE.", { x: M, y: 10.35, w: 14, h: 0.4, fontSize: 13, color: K.soft });
    s.addNotes("Slide lampiran: daftar pustaka yang dirujuk di presentasi, nomornya sama dengan nomor di slide. Semuanya jurnal akses terbuka terbitan 2024 sampai 2026.");
  }

  await pres.writeFile({ fileName: OUT });
  await applyTheme(OUT, THEME);
  console.log("Tersimpan:", OUT, "| rujukan:", urutan.length);
})().catch((e) => { console.error(e); process.exit(1); });
