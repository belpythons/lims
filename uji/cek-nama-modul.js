/*
 * Nama tampil module "Control Media Center" konsisten di SEMUA tempat.
 *
 * Client 27 Agu 2026: "Saya ingin section module media center di ganti jadi
 * Control Media Center".
 *
 * Namanya muncul di enam berkas berbeda — kartu Pilih Module, judul halaman,
 * header layout, daftar module Library, jawaban FAQ, indeks pencarian, dan label
 * slot foto. Diganti di satu tempat lalu tertinggal di tempat lain persis pola
 * yang sudah pernah kejadian (centang chip GC diperbaiki, centang tabelnya
 * tidak). Jadi dijaga di sini, bukan diandalkan pada ingatan.
 *
 * Sekaligus menjaga yang SENGAJA TIDAK ikut berganti: rute /media dan kunci slot
 * mod-media-center. Rute itu ada di bookmark orang dan jadi tujuan redirect
 * /media/hr; kunci slot adalah kunci baris basis data — menggantinya membuat foto
 * yang sudah diunggah admin tidak lagi ketemu.
 *
 * HANYA MEMBACA. Tidak ada satu pun POST, jadi aman dijalankan ke 8103.
 *
 *   node cek-nama-modul.js
 */
const puppeteer = require('puppeteer-core');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
const NAMA = 'Control Media Center';

let gagal = 0;
const cek = (n, ok, k) => {
    if (!ok) { gagal++; }
    console.log('  ' + (ok ? 'OK   ' : 'GAGAL') + ' ' + n + (k ? '  -- ' + k : ''));
};

/* Nama lama tanpa awalan "Control". Dipakai untuk membuktikan tidak ada yang
   tertinggal -- "Control Media Center" sendiri MENGANDUNG "Media Center", jadi
   yang baru dibuang DULU sebelum sisanya dicari. Tanpa langkah itu setiap
   pemeriksaan "tidak ada nama lama" akan selalu gagal, termasuk pada halaman
   yang justru sudah benar. */
const adaNamaLama = (teks) => /Media Center/.test(
    String(teks || '').split('Control Media Center').join(''));

(async () => {
    const browser = await puppeteer.launch({
        executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
        headless: 'new', args: ['--no-sandbox', '--disable-dev-shm-usage'],
    });
    const page = await browser.newPage();
    await page.setViewport({ width: 1600, height: 1000 });
    const galat = [];
    page.on('pageerror', e => galat.push(String(e.message || e)));

    await page.goto(BASE + '/login', { waitUntil: 'networkidle2' });
    await page.type('input[name=username]', process.env.BLIMS_USER || 'admin');
    await page.type('input[name=password]', process.env.BLIMS_PASS || 'admin123');
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.click('button[type=submit], input[type=submit]'),
    ]);

    // ------------------------------------------------------------------ [1]
    console.log('\n[1] kartu di Pilih Module');
    await page.goto(BASE + '/modules-select', { waitUntil: 'networkidle2' });
    const kartu = await page.evaluate(() => {
        const a = [...document.querySelectorAll('.ms-card')]
            .find(x => (x.getAttribute('href') || '').indexOf('/media') >= 0);
        if (!a) { return null; }
        const img = a.querySelector('img');
        return {
            judul: (a.querySelector('h3') || {}).textContent.trim(),
            dataName: a.getAttribute('data-name'),
            aria: a.getAttribute('aria-label'),
            alt: img ? img.getAttribute('alt') : null,
            /* Rutenya HARUS tetap /media: ia ada di bookmark orang dan jadi
               tujuan redirect /media/hr. */
            href: a.getAttribute('href'),
            /* Kunci slot foto HARUS tetap mod-media-center: itu kunci baris
               basis data, bukan sekadar nama. */
            slot: img ? img.getAttribute('src') : null,
        };
    });
    cek('kartu module ada', !!kartu, kartu ? kartu.href : 'tidak ketemu');
    if (kartu) {
        cek('judul kartu', kartu.judul === NAMA, kartu.judul);
        cek('data-name (dipakai tombol navigasi & toast)', kartu.dataName === NAMA, kartu.dataName);
        cek('aria-label', /^Control Media Center/.test(kartu.aria || ''), kartu.aria);
        cek('alt gambar', kartu.alt === NAMA, kartu.alt);
        cek('rute TETAP /media', /\/media$/.test(kartu.href || ''), kartu.href);
        cek('kunci slot foto TETAP mod-media-center',
            /mod-media-center/.test(kartu.slot || ''), kartu.slot);
    }
    /* innerText, BUKAN innerHTML: innerHTML ikut memuat komentar HTML, dan
       komentar di templat itu memang menyebut nama lamanya waktu menjelaskan
       pergantiannya. Yang diperiksa harus yang TERBACA. */
    const tsMS = await page.evaluate(() => document.body.innerText);
    cek('tidak ada sisa nama lama di layar Pilih Module', !adaNamaLama(tsMS),
        '');

    // ------------------------------------------------------------------ [2]
    console.log('\n[2] halaman /media');
    const resp = await page.goto(BASE + '/media', { waitUntil: 'networkidle2' });
    cek('rute /media masih hidup', resp && resp.status() === 200,
        'HTTP ' + (resp ? resp.status() : '?'));
    const mc = await page.evaluate(() => ({
        judul: (document.querySelector('.mc-title') || {}).textContent || '',
        tab: document.title,
        header: (document.querySelector('.mc-brand small') || {}).textContent || '',
        ariaNav: (document.querySelector('.mc-nav') || {}).getAttribute
            ? document.querySelector('.mc-nav').getAttribute('aria-label') : '',
        teks: document.body.innerText,
    }));
    cek('judul halaman', mc.judul.trim() === NAMA, mc.judul.trim());
    cek('judul tab peramban', mc.tab.indexOf(NAMA) >= 0, mc.tab);
    cek('header layout', mc.header.trim() === NAMA, mc.header.trim());
    cek('aria-label navigasi', mc.ariaNav === NAMA, mc.ariaNav);
    cek('label slot foto kartu module',
        mc.teks.indexOf('Card Module: ' + NAMA) >= 0,
        (mc.teks.match(/Card Module: [^\n]*/g) || []).find(x => /Media/.test(x)) || '(tidak ada)');
    cek('tidak ada sisa nama lama di halaman /media', !adaNamaLama(mc.teks), '');

    // ------------------------------------------------------------------ [3]
    console.log('\n[3] Library: daftar module & FAQ');
    const lib = await page.evaluate(async (base) => {
        const d = new DOMParser().parseFromString(
            await (await fetch(base + '/library/about', { credentials: 'same-origin' })).text(),
            'text/html');
        return { ada: !!d.body, teks: d.body ? d.body.textContent : '' };
    }, BASE);
    /* Daftar module ada di /library/about; kalau di instance ini tidak
       tergambar di situ, dicari di beranda Library. */
    let teksLib = lib.teks;
    if (teksLib.indexOf('Media Center') < 0 && teksLib.indexOf(NAMA) < 0) {
        teksLib = await page.evaluate(async (base) => {
            const d = new DOMParser().parseFromString(
                await (await fetch(base + '/library', { credentials: 'same-origin' })).text(),
                'text/html');
            return d.body ? d.body.textContent : '';
        }, BASE);
    }
    if (teksLib.indexOf(NAMA) < 0 && !/Media Center/.test(teksLib)) {
        console.log('  n/a   daftar module tidak tergambar di halaman Library instance ini');
    } else {
        cek('daftar module Library memakai nama baru', teksLib.indexOf(NAMA) >= 0, '');
        cek('tidak ada sisa nama lama di Library', !adaNamaLama(teksLib), '');
    }

    // ------------------------------------------------------------------ [4]
    console.log('\n[4] indeks pencarian lintas module');
    const cari = await page.evaluate(async (base) => {
        const r = await fetch(base + '/library/api/suggest?q=' + encodeURIComponent('media'),
            { credentials: 'same-origin', headers: { Accept: 'application/json' } });
        if (!r.ok) { return { gagal: r.status }; }
        return { hasil: await r.json() };
    }, BASE);
    if (cari.gagal) {
        cek('endpoint saran pencarian menjawab', false, 'HTTP ' + cari.gagal);
    } else {
        /* Ladangnya bernama "subtitle", bukan "module" -- lihat suggestion() di
           BlimsLibraryController. Versi pertama uji ini membaca x.module, selalu
           mendapat kosong, lalu LOLOS karena syaratnya memaafkan daftar kosong.
           Uji yang lolos tanpa memeriksa apa pun lebih buruk daripada tidak ada
           uji: ia memberi rasa aman. */
        const halaman = (cari.hasil || []).filter(x => x.type === 'page');
        const modul = [...new Set(halaman.map(x => x.subtitle || '').filter(Boolean))];
        if (!modul.length) {
            cek('pencarian "media" mengembalikan sesuatu', false,
                'nol hasil halaman dari ' + (cari.hasil || []).length + ' saran');
        } else {
            cek('label module pada hasil pencarian memakai nama baru',
                modul.some(m => m === NAMA), modul.join(' | '));
            cek('tidak ada label module bernama lama',
                !modul.some(m => adaNamaLama(m)), modul.join(' | '));
        }
    }

    // ------------------------------------------------------------------ [5]
    console.log('\n[5] alamat lama tetap mengantar ke tempat yang benar');
    const hr = await page.goto(BASE + '/media/hr', { waitUntil: 'networkidle2' });
    cek('/media/hr masih diantar, bukan 404',
        hr && hr.status() === 200 && /\/media$/.test(page.url()),
        'HTTP ' + (hr ? hr.status() : '?') + ' -> ' + page.url());

    console.log('');
    cek('tidak ada galat JS', galat.length === 0, galat.slice(0, 3).join(' || '));
    await browser.close();
    console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' GAGAL'));
    process.exit(gagal === 0 ? 0 : 1);
})();
