/* Uji impor berkas biasa: nomor baris, penandaan baris rangkap, dan
 * unggahan campuran (berkas GC + berkas biasa sekaligus).
 *
 *   node cek-impor-rangkap.js
 *   BLIMS_BASE=http://127.0.0.1:8103/blims node cek-impor-rangkap.js
 *
 * Berkas ujinya DIBUAT DI SINI dan tidak pernah diterapkan ke hasil uji —
 * yang diperiksa cuma layar pratinjaunya, jadi tidak ada satu angka pun
 * dari berkas buatan ini yang masuk ke basis data.
 */
const puppeteer = require('puppeteer-core');
const fs = require('fs');
const os = require('os');
const path = require('path');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
const hanyaLokal = require('./hanya-lokal');
hanyaLokal(BASE, 'uji ini mengunggah berkas alat ke sample sungguhan');
/* Id-nya TIDAK dipaku -- alasan sama seperti di cek-gc.js: '66' nomor dari
   basis data laptop yang lama. Diisi dari layar sesudah login. */
let SAMPLE = process.env.BLIMS_SAMPLE || '';
/* Berkas contoh GC DICARI, bukan dipatok jalurnya — alasannya sama seperti di
   cek-gc.js: skrip ini hidup di dalam repo (uji/, berkas contohnya ikut
   terversi) dan di sandbox kerja (LIMS/kerja/uicheck/, yang punya node_modules
   tapi tidak punya berkas contohnya) sekaligus, dan isinya harus sama persis. */
const NAMA_GC1 = '1150 LCS 20260820 071912_2_3 Decimal.csv';
function cariBerkasGc1() {
    const dicoba = [];
    const calon = [
        process.env.BLIMS_CSV_DIR,
        path.join(__dirname, 'contoh-gc'),
        path.resolve(__dirname, '..', '..', 'B-LIMS', 'uji', 'contoh-gc'),
        path.resolve(__dirname, '..', '..', 'Berkas Update Besar 1 B-LIMS'),
    ].filter(Boolean);
    for (const dir of calon) {
        dicoba.push(dir);
        const a = path.join(dir, NAMA_GC1);
        if (fs.existsSync(a)) { return a; }
        const b = path.join(dir, '1150 LCS 20260820 071912.sirslt', NAMA_GC1);
        if (fs.existsSync(b)) { return b; }
    }
    throw new Error('Berkas contoh GC tidak ketemu. Sudah dicoba:\n  '
        + dicoba.join('\n  ') + '\nSetel BLIMS_CSV_DIR ke folder yang memuatnya.');
}
const GC1 = cariBerkasGc1();

/* Baris 3 sengaja kosong: dulu baris kosong dibuang waktu membaca, sehingga
   nomor baris yang ditampilkan bergeser dari nomor asli di berkas. Oxygen ada
   di baris 5, 7, dan 9 — kalau yang muncul 4/6/8 berarti pergeserannya balik. */
/* Baris metadata sengaja TANPA koma di dalam teksnya dan tanpa kata yang
   dipakai sebagai nama kolom ("uji", "hasil", "result", ...). Kalau ada, baris
   metadata itu sendiri yang dikira baris kepala dan seluruh berkas bergeser —
   itu perilaku pencari kolomnya, bukan yang sedang diuji di sini. */
const ISI = [
    'Instrument,GC39',
    'Method,GPA 2261',
    '',
    'Parameter,Result,Unit',
    'Oxygen,0.111,%',
    'Nitrogen,0.222,%',
    'Oxygen,0.333,%',
    'Methane,90.100,%',
    'Oxygen,0.444,%',
].join('\n') + '\n';

(async () => {
    const berkas = path.join(os.tmpdir(), 'uji-rangkap.csv');
    fs.writeFileSync(berkas, ISI, 'utf8');

    const browser = await puppeteer.launch({
        executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
        headless: 'new',
        args: ['--no-sandbox', '--disable-dev-shm-usage'],
    });
    const page = await browser.newPage();
    await page.setViewport({ width: 1600, height: 1400 });

    const galat = [];
    page.on('pageerror', e => galat.push('pageerror: ' + e.message));
    page.on('console', m => { if (m.type() === 'error') galat.push('console: ' + m.text()); });

    let gagal = 0;
    const cek = (nama, ok, ket) => {
        if (!ok) gagal++;
        console.log((ok ? '  OK   ' : '  GAGAL') + ' ' + nama + (ket ? '  -- ' + ket : ''));
    };
    const bacaFlash = () => page.$eval('#xlFlashData',
        e => ((e.getAttribute('data-ok') || '') + (e.getAttribute('data-err') || '')).trim())
        .catch(() => '');

    await page.goto(BASE + '/login', { waitUntil: 'networkidle2' });
    await page.type('input[name=username]', process.env.BLIMS_USER || 'admin');
    await page.type('input[name=password]', process.env.BLIMS_PASS || 'admin123');
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.click('button[type=submit], input[type=submit]'),
    ]);

    const unggah = async (daftar) => {
        if (!SAMPLE) {
            SAMPLE = await page.evaluate(async (base) => {
                const d = new DOMParser().parseFromString(
                    await (await fetch(base + '/laboratory/result-entry',
                        { credentials: 'same-origin' })).text(), 'text/html');
                const brs = [...d.querySelectorAll('.xl-table tbody tr[data-id]')];
                const gas = brs.find(x => (x.getAttribute('data-code') || '').startsWith('UJI-GAS-'));
                return (gas || brs[0]) ? (gas || brs[0]).getAttribute('data-id') : '';
            }, BASE);
        }
        await page.goto(BASE + '/laboratory/result-entry?selected=' + SAMPLE,
            { waitUntil: 'networkidle2' });
        const inp = await page.$('input[type=file]');
        await inp.uploadFile(...daftar);
        await Promise.all([
            page.waitForNavigation({ waitUntil: 'networkidle2' }),
            page.evaluate(() => document.querySelector('input[type=file]').closest('form').submit()),
        ]);
    };

    const bacaTabel = () => page.$$eval('.re-prev:not(.gc-prev) tbody tr', tr => tr.map(r => {
        const td = r.querySelectorAll('td');
        const pick = r.querySelector('.re-prev-pick');
        return {
            centang: pick ? pick.checked : null,
            mati: pick ? pick.disabled : null,
            baris: td[2] ? td[2].textContent.trim() : '',
            kode: td[3] ? td[3].textContent.trim() : '',
            nilai: td[4] ? td[4].textContent.trim() : '',
            rangkap: r.classList.contains('re-dup'),
        };
    }));

    // ---------------- 1. berkas biasa dengan nama rangkap ------------------
    console.log('\n[1] berkas biasa, nama parameter rangkap');
    await unggah([berkas]);
    console.log('  pesan : ' + (await bacaFlash()).replace(/\s+/g, ' ').slice(0, 220));

    const baris = await bacaTabel();
    console.log('  baris : ' + baris.map(b =>
        b.baris + ':' + b.kode + '=' + b.nilai + (b.rangkap ? '(rangkap)' : '')
        + (b.centang ? '[v]' : '[ ]')).join('  '));

    cek('lima baris terbaca', baris.length === 5, 'jumlah=' + baris.length);
    const oksigen = baris.filter(b => b.kode === 'Oxygen');
    cek('tiga baris Oxygen', oksigen.length === 3, 'jumlah=' + oksigen.length);
    cek('nomor baris Oxygen 5/7/9 (baris kosong tidak menggeser)',
        oksigen.map(b => b.baris).join(',') === '5,7,9',
        'dapat ' + oksigen.map(b => b.baris).join(','));
    cek('semua Oxygen ditandai rangkap', oksigen.every(b => b.rangkap));
    cek('Oxygen tidak dicentang otomatis', oksigen.every(b => b.centang === false));
    cek('Oxygen tetap bisa dicentang manual', oksigen.every(b => b.mati === false));

    const nitrogen = baris.find(b => b.kode === 'Nitrogen');
    cek('Nitrogen (tidak rangkap) tetap tercentang',
        !!nitrogen && nitrogen.centang === true && nitrogen.rangkap === false,
        nitrogen ? JSON.stringify(nitrogen) : 'tidak ketemu');
    cek('Nitrogen di baris 6', !!nitrogen && nitrogen.baris === '6',
        nitrogen ? nitrogen.baris : '-');

    // ---------------- 2. unggahan campuran GC + biasa ----------------------
    console.log('\n[2] unggahan campuran: satu berkas GC + satu berkas biasa');
    await unggah([GC1, berkas]);
    const pesanCampur = await bacaFlash();
    console.log('  pesan : ' + pesanCampur.replace(/\s+/g, ' ').slice(0, 260));

    /* Sejak Result Entry dirombak, berkas GC TIDAK lagi menghasilkan layar
       pratinjau: nilainya langsung tersimpan dan injeksinya muncul sebagai
       Running di strip. Yang diuji di sini karena itu berubah -- bukan
       "pratinjau GC tampil" melainkan "injeksinya benar-benar tersimpan". */
    const adaChipGc = await page.$('.gc-chip');
    const adaUmum = await page.$('.re-prev:not(.gc-prev)');
    cek('injeksi GC tersimpan sebagai Running', !!adaChipGc);
    cek('pratinjau berkas biasa ikut tampil', !!adaUmum);
    cek('pesan menyebut keduanya',
        /Running \d+ ditambahkan/.test(pesanCampur) && /baris terbaca/.test(pesanCampur));

    const barisCampur = await bacaTabel();
    cek('berkas biasa tetap 5 baris di unggahan campuran',
        barisCampur.length === 5, 'jumlah=' + barisCampur.length);
    /* Senyawa dari berkas GC tidak boleh ikut muncul di tabel biasa: kalau ikut,
       ada dua tawaran angka untuk parameter yang sama tanpa rata-rata. */
    const dariGc = barisCampur.filter(b => b.nilai === '93.205' || b.nilai === '0.048');
    cek('senyawa GC tidak dibaca ulang parser umum', dariGc.length === 0,
        'baris nyasar=' + dariGc.length);

    console.log('\n  galat JS : ' + (galat.length ? galat.join(' | ') : 'bersih'));
    if (galat.length) gagal++;
    console.log(gagal === 0 ? '\nSEMUA LOLOS' : '\n' + gagal + ' GAGAL');

    await browser.close();
    fs.unlinkSync(berkas);
    process.exit(gagal === 0 ? 0 : 1);
})();
