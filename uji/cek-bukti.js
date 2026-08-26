/*
 * Kolom "Bukti" di Result Entry (24 Agu 2026).
 *
 * Isinya sebelum ini: tautan lampiran, teks "riwayat nilai tersimpan", satu
 * <input type=file> selebar 110px, dan tombol berlabel "Up" — semuanya di dalam
 * kolom selebar 86px. Isinya melimpah keluar kolom dan terlihat terpotong, dan
 * "Up" bukan kata yang bisa dibaca siapa pun.
 *
 * Yang diperiksa:
 *  1. Kolomnya ramping dan isinya tidak melimpah keluar.
 *  2. Isian file bawaan browser tidak terlihat lagi (tersembunyi di dalam label
 *     ikon), dan tombol "Up" sudah tidak ada.
 *  3. Setiap ikon punya keterangan — ikon tanpa tooltip adalah teka-teki.
 *  4. Memilih berkas LANGSUNG mengunggah, tanpa tombol kedua yang gampang
 *     terlupa (satu sumber keluhan "sudah saya pilih kok tidak masuk").
 *
 * MENULIS lampiran ke basis data, jadi sengaja hanya mau jalan terhadap
 * instance LOKAL. Untuk memaksanya ke alamat lain: BLIMS_IZINKAN_TULIS=1.
 *
 *   node cek-bukti.js
 */
const puppeteer = require('puppeteer-core');
const fs = require('fs');
const path = require('path');
const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
if (!/localhost|127\.0\.0\.1/.test(BASE) && process.env.BLIMS_IZINKAN_TULIS !== '1') {
    console.log('\nDILEWATI: uji ini melampirkan berkas ke sample, jadi hanya dijalankan '
        + 'terhadap instance lokal.\nBASE = ' + BASE
        + '\nSetel BLIMS_IZINKAN_TULIS=1 kalau memang disengaja.\n');
    process.exit(0);
}
let gagal = 0;
const cek = (n, ok, k) => { if (!ok) gagal++; console.log('  ' + (ok ? 'OK   ' : 'GAGAL') + ' ' + n + (k ? '  -- ' + k : '')); };

(async () => {
    /* Nama unik per jalanan: lampiran baru MENGGANTI yang lama, jadi jumlahnya
       tetap satu dan yang membuktikan unggahan kali ini mendarat adalah namanya. */
    const tanda = 'uji-bukti-' + process.pid + '.txt';
    const tmp = path.join(process.env.TEMP || '.', tanda);
    fs.writeFileSync(tmp, 'contoh keluaran alat untuk uji lampiran\n');

    const b = await puppeteer.launch({
        executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
        headless: 'new', args: ['--no-sandbox'],
    });
    const p = await b.newPage();
    await p.setViewport({ width: 1600, height: 1400 });
    await p.goto(BASE + '/login', { waitUntil: 'networkidle2' });
    await p.type('input[name=username]', process.env.BLIMS_USER || 'admin');
    await p.type('input[name=password]', process.env.BLIMS_PASS || 'admin123');
    await Promise.all([p.waitForNavigation({ waitUntil: 'networkidle2' }), p.click('button[type=submit]')]);
    const SAMPLE = process.env.BLIMS_SAMPLE || '66';
    await p.goto(BASE + '/laboratory/result-entry?selected=' + SAMPLE, { waitUntil: 'networkidle2' });

    const bentuk = await p.evaluate(() => {
        const sel = [...document.querySelectorAll('td.re-bukti')];
        if (!sel.length) return null;
        const c = sel[0];
        const r = c.getBoundingClientRect();
        const isi = [...c.querySelectorAll('.re-ico')];
        const fileTerlihat = [...c.querySelectorAll('input[type=file]')]
            .some(i => i.getBoundingClientRect().width > 2);
        const melimpah = isi.some(e => e.getBoundingClientRect().right > r.right + 2);
        return {
            lebar: Math.round(r.width),
            ikon: isi.length,
            judul: isi.map(e => (e.getAttribute('title') || '').slice(0, 40)),
            fileTerlihat: fileTerlihat,
            melimpah: melimpah,
            adaTombolUp: /\bUp\b/.test(c.textContent),
        };
    });
    if (!bentuk) { console.log('  tidak ada sel .re-bukti — sample ini tidak punya parameter'); process.exit(2); }
    console.log('  sel Bukti : ' + JSON.stringify(bentuk));
    /* Ambangnya naik dari 90 ke 120 px waktu ikon KEEMPAT ditambahkan
       (riwayat versi bukti, R-27): unduh, riwayat versi, riwayat nilai, unggah.
       Empat ikon 24px plus jarak memang tidak muat di 90px, dan yang penting
       tetap dijaga di baris berikutnya: isinya tidak boleh melimpah keluar. */
    cek('kolom Bukti ramping', bentuk.lebar <= 120, bentuk.lebar + 'px');
    cek('isian file bawaan browser tidak terlihat lagi', !bentuk.fileTerlihat, '');
    cek('tombol "Up" yang tidak terbaca sudah tidak ada', !bentuk.adaTombolUp, '');
    cek('ikonnya tidak melimpah keluar kolom', !bentuk.melimpah, '');
    cek('setiap ikon punya keterangan', bentuk.judul.every(j => j.length > 3), bentuk.judul.join(' | '));

    // --- memilih berkas harus LANGSUNG mengunggah -------------------------
    const sebelum = await p.$$eval('td.re-bukti a.re-ico', a => a.length);
    const input = await p.$('td.re-bukti input[type=file]');
    cek('isian file tetap ada (tersembunyi di dalam label)', !!input, '');
    await input.uploadFile(tmp);
    await p.waitForNavigation({ waitUntil: 'networkidle2' }).catch(() => {});
    for (let i = 0; i < 30; i++) {
        if (/\/laboratory\/result-entry(\?|$)/.test(p.url())) break;
        await new Promise(r => setTimeout(r, 200));
    }
    const pesan = await p.$eval('#xlFlashData', e =>
        ((e.getAttribute('data-ok') || '') + (e.getAttribute('data-err') || '')).trim()).catch(() => '');
    console.log('  pesan : ' + pesan);
    const sesudah = await p.$$eval('td.re-bukti a.re-ico', a => a.map(x => x.getAttribute('title')));
    cek('memilih berkas langsung mengunggah, tanpa tombol kedua',
        /Bukti dilampirkan/.test(pesan) && sesudah.length >= 1,
        'pesan="' + pesan + '" tautan=' + sebelum + ' -> ' + sesudah.length);
    cek('tautan unduh menyebut berkas yang BARU diunggah',
        sesudah.some(x => (x || '').indexOf(tanda) >= 0),
        (sesudah[0] || '').slice(0, 70) + '  (dicari: ' + tanda + ')');

    await b.close();
    fs.unlinkSync(tmp);
    console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' GAGAL') + '\n');
    process.exit(gagal === 0 ? 0 : 1);
})();
