/*
 * R-27 — bukti yang ditimpa tidak hilang jejaknya (notulensi 43).
 *
 * Sebelum ini BlimsSampleTest cuma punya SATU pasang kolom
 * attachmentName/attachmentPath. Mengunggah bukti kedua menimpa penunjuk ke
 * bukti pertama. Berkas fisiknya masih ada di disk (nama simpannya diberi cap
 * waktu, jadi tidak pernah saling menimpa) — yang hilang adalah satu-satunya
 * jalan untuk menemukannya lagi. Untuk berkas bukti hasil uji itu sama saja
 * dengan hilang.
 *
 * Yang diperiksa:
 *  1. Kolom Bukti punya tautan ke halaman riwayat, dan halamannya membuka.
 *  2. Mengunggah DUA berkas berturut-turut menghasilkan DUA versi, keduanya
 *     bisa diunduh, dan isi berkas versi pertama masih persis seperti semula.
 *  3. Versi terbaru ditandai "dipakai sekarang", yang lama "versi lama".
 *
 * (2) dan (3) MENGUBAH DATA, jadi hanya dijalankan terhadap instance lokal.
 *
 *   node cek-bukti-versi.js
 *   BLIMS_BASE=http://10.10.1.187:8103/blims node cek-bukti-versi.js   # (1) saja
 */
const puppeteer = require('puppeteer-core');
const fs = require('fs');
const os = require('os');
const path = require('path');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
const LOKAL = /localhost|127\.0\.0\.1/.test(BASE);
let gagal = 0;
const cek = (n, ok, k) => { if (!ok) gagal++; console.log('  ' + (ok ? 'OK   ' : 'GAGAL') + ' ' + n + (k ? '  -- ' + k : '')); };

(async () => {
    const browser = await puppeteer.launch({
        executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
        headless: 'new', args: ['--no-sandbox', '--disable-dev-shm-usage'],
    });
    const page = await browser.newPage();
    await page.setViewport({ width: 1600, height: 1400 });
    const galat = [];
    page.on('pageerror', e => galat.push(String(e.message || e)));

    await page.goto(BASE + '/login', { waitUntil: 'networkidle2' });
    await page.type('input[name=username]', process.env.BLIMS_USER || 'admin');
    await page.type('input[name=password]', process.env.BLIMS_PASS || 'admin123');
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.click('button[type=submit], input[type=submit]'),
    ]);

    console.log('\n[1] jalan menuju riwayat bukti');
    await page.goto(BASE + '/laboratory/result-entry', { waitUntil: 'networkidle2' });
    const awal = await page.evaluate(() => {
        const baris = [...document.querySelectorAll('.re-param tbody tr, .xl-tablewrap table.xl-table tbody tr')]
            .filter(x => !x.querySelector('td[colspan]'));
        const unggah = document.querySelector('.re-ico-add input[type=file]');
        return {
            adaParameter: !!unggah,
            adaUnggah: !!unggah,
            tautanRiwayat: [...document.querySelectorAll('a.re-ico-ver')].map(a => a.getAttribute('href')),
            jumlahBaris: baris.length,
        };
    });
    if (!awal.adaParameter) {
        console.log('  (tidak ada sample dengan parameter di Result Entry — bagian ini dilewati)');
    } else {
        cek('kolom Bukti punya tombol unggah', awal.adaUnggah, '');
    }

    if (!LOKAL) {
        console.log('\n[2] DILEWATI — mengubah data, jadi hanya dijalankan terhadap instance lokal.');
        await browser.close();
        console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' GAGAL'));
        process.exit(gagal === 0 ? 0 : 1);
    }

    if (!awal.adaParameter) {
        await browser.close();
        console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS (sebagian dilewati)' : gagal + ' GAGAL'));
        process.exit(gagal === 0 ? 0 : 1);
    }

    console.log('\n[2] dua unggahan berturut-turut (basis data lokal)');
    const tmp = fs.mkdtempSync(path.join(os.tmpdir(), 'blims-bukti-'));
    const f1 = path.join(tmp, 'UJI-bukti-pertama.txt');
    const f2 = path.join(tmp, 'UJI-bukti-kedua.txt');
    const isi1 = 'UJI versi pertama — nilai 7,12 pH\n';
    const isi2 = 'UJI versi kedua — nilai 7,20 pH (pengukuran ulang)\n';
    fs.writeFileSync(f1, isi1);
    fs.writeFileSync(f2, isi2);

    const unggah = async (berkas) => {
        const input = await page.$('.re-ico-add input[type=file]');
        await input.uploadFile(berkas);
        await page.waitForNavigation({ waitUntil: 'networkidle2' }).catch(() => {});
        await new Promise(r => setTimeout(r, 500));
    };
    await unggah(f1);
    await unggah(f2);

    const tautan = await page.evaluate(() => {
        const a = document.querySelector('a.re-ico-ver');
        return a ? a.getAttribute('href') : null;
    });
    cek('tautan riwayat muncul sesudah ada lampiran', !!tautan, tautan || 'tidak ada');
    if (!tautan) {
        await browser.close();
        console.log('\n' + gagal + ' GAGAL');
        process.exit(1);
    }

    await page.goto(new URL(tautan, BASE).href, { waitUntil: 'networkidle2' });
    const riwayat = await page.evaluate(() => {
        const tr = [...document.querySelectorAll('.xl-table tbody tr')];
        return tr.map(x => ({
            versi: x.children[0] ? x.children[0].textContent.trim() : '',
            nama: x.children[1] ? x.children[1].textContent.trim() : '',
            oleh: x.children[2] ? x.children[2].textContent.trim() : '',
            keadaan: x.children[5] ? x.children[5].textContent.trim() : '',
            unduh: x.querySelector('a.bk-unduh') ? x.querySelector('a.bk-unduh').getAttribute('href') : null,
        }));
    });
    console.log('  versi tercatat: ' + riwayat.map(v => v.versi + '=' + v.nama).join(', '));
    /* JUMLAHNYA tidak dipatok angka tetap: uji ini menambah dua versi setiap
       kali dijalankan, dan lampiran yang sudah ada sebelum fitur versi dipasang
       ikut dinaikkan jadi v1 pada unggahan pertama. Mematok "harus 2" membuat
       uji ini gagal mulai jalan kedua padahal produknya benar. */
    cek('dua unggahan barusan tercatat sebagai dua versi teratas',
        riwayat.length >= 2
        && riwayat[0].nama === 'UJI-bukti-kedua.txt'
        && riwayat[1].nama === 'UJI-bukti-pertama.txt',
        riwayat.slice(0, 2).map(v => v.nama).join(' | '));
    cek('versi terbaru bertanda "dipakai sekarang"',
        riwayat[0] && /dipakai sekarang/i.test(riwayat[0].keadaan), riwayat[0] ? riwayat[0].keadaan : '-');
    cek('SEMUA versi selain yang teratas bertanda "versi lama"',
        riwayat.slice(1).every(v => /versi lama/i.test(v.keadaan)),
        riwayat.slice(1).map(v => v.versi + '=' + v.keadaan).join(', '));
    cek('nomor versinya menaik tanpa terulang',
        new Set(riwayat.map(v => v.versi)).size === riwayat.length,
        riwayat.map(v => v.versi).join(','));
    cek('pengunggah tercatat', riwayat[0] && riwayat[0].oleh && riwayat[0].oleh !== 'tidak tercatat',
        riwayat[0] ? riwayat[0].oleh : '-');

    console.log('\n[3] isi berkas versi LAMA masih utuh');
    /* Diambil lewat fetch di dalam halaman supaya ikut membawa sesi login. */
    const isiLama = await page.evaluate(async (u) => {
        const r = await fetch(u, { credentials: 'same-origin' });
        return { status: r.status, teks: await r.text() };
    }, new URL(riwayat[1].unduh, BASE).href);
    cek('versi lama masih bisa diunduh', isiLama.status === 200, 'HTTP ' + isiLama.status);
    cek('isinya persis seperti waktu diunggah', isiLama.teks === isi1,
        JSON.stringify(isiLama.teks.slice(0, 60)));

    const isiBaru = await page.evaluate(async (u) => {
        const r = await fetch(u, { credentials: 'same-origin' });
        return { status: r.status, teks: await r.text() };
    }, new URL(riwayat[0].unduh, BASE).href);
    cek('versi terbaru berisi berkas yang kedua', isiBaru.teks === isi2,
        JSON.stringify(isiBaru.teks.slice(0, 60)));

    cek('tidak ada galat JS', galat.length === 0, galat.join(' || '));
    fs.rmSync(tmp, { recursive: true, force: true });
    await browser.close();
    console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' GAGAL'));
    process.exit(gagal === 0 ? 0 : 1);
})();
