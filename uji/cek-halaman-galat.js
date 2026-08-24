/*
 * Memeriksa halaman galat B-LIMS (24 Agu 2026).
 *
 * Yang di jar platform (error/403, 404, 500) memakai layout:decorate ke
 * layout/base, dan layout itu membaca ${_csrf.token} tanpa penjaga null.
 * B-LIMS mematikan CSRF, jadi _csrf SELALU null dan halaman galatnya sendiri
 * melempar EL1007E. Akibatnya bukan cuma halaman jelek: exception KEDUA itu
 * yang sampai ke browser dan ke puncak log, sehingga sebab aslinya terkubur.
 * Satu "Value too long for column RAW_DATA_HISTORY" tampil sebagai galat _csrf.
 *
 * Yang diperiksa:
 *  1. Alamat yang tidak ada memberi halaman 404 B-LIMS, bukan 500.
 *  2. Halaman itu tidak menyebut _csrf maupun EL1007E.
 *  3. Berkas penimpanya benar-benar ada di repo untuk 403, 404, dan 500.
 *
 *   node cek-halaman-galat.js
 */
const puppeteer = require('puppeteer-core');
const fs = require('fs');
const path = require('path');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
let gagal = 0;
const cek = (n, ok, k) => { if (!ok) gagal++; console.log('  ' + (ok ? 'OK   ' : 'GAGAL') + ' ' + n + (k ? '  -- ' + k : '')); };

(async () => {
    console.log('\n[1] penimpa halaman galat ada di repo');
    const dir = path.resolve(__dirname, '..', 'src', 'main', 'resources', 'templates', 'error');
    for (const f of ['403.html', '404.html', '500.html']) {
        const jalur = path.join(dir, f);
        const ada = fs.existsSync(jalur);
        const isi = ada ? fs.readFileSync(jalur, 'utf8') : '';
        cek('templates/error/' + f + ' ada', ada, jalur);
        /* Dicari pada TAG <html>-nya, bukan di mana pun dalam berkas: komentar
           di ketiga template ini memang menyebut layout:decorate untuk
           menjelaskan kenapa ia dihindari. */
        const tagHtml = (isi.match(/<html[^>]*>/i) || [''])[0];
        cek(f + ' tidak memakai layout/base', ada && !/layout:decorate/.test(tagHtml),
            ada ? tagHtml.slice(0, 60) : 'berkasnya tidak ada');
    }

    const browser = await puppeteer.launch({
        executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
        headless: 'new', args: ['--no-sandbox', '--disable-dev-shm-usage'],
    });
    const page = await browser.newPage();
    await page.setViewport({ width: 1280, height: 900 });
    await page.goto(BASE + '/login', { waitUntil: 'networkidle2' });
    await page.type('input[name=username]', process.env.BLIMS_USER || 'admin');
    await page.type('input[name=password]', process.env.BLIMS_PASS || 'admin123');
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.click('button[type=submit], input[type=submit]'),
    ]);

    console.log('\n[2] alamat yang tidak ada');
    const r = await page.goto(BASE + '/laboratory/halaman-yang-memang-tidak-ada',
        { waitUntil: 'networkidle2' });
    const isi = await page.content();
    const teks = await page.evaluate(() => document.body.innerText.replace(/\s+/g, ' ').trim());
    console.log('  status : ' + r.status());
    console.log('  teks   : ' + teks.slice(0, 160));
    cek('status 404, bukan 500', r.status() === 404, 'status ' + r.status());
    cek('halaman 404 B-LIMS yang tampil', /Halaman tidak ditemukan/.test(teks), teks.slice(0, 80));
    /* Yang dicari: tag meta _csrf yang tidak terisi, dan pesan galat yang
       TERLIHAT. Kata '_csrf' sendiri memang ada di komentar template. */
    cek('tidak ada meta _csrf yang gagal dirender', !/<meta[^>]*_csrf/i.test(isi),
        (isi.match(/<meta[^>]*_csrf[^>]*>/i) || [''])[0]);
    cek('tidak ada pesan galat yang terlihat pengguna',
        !/EL1007E|SpelEvaluation|TemplateInputException/.test(teks), teks.slice(0, 90));

    await browser.close();
    console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' PEMERIKSAAN GAGAL') + '\n');
    process.exit(gagal === 0 ? 0 : 1);
})();
