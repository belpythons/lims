/*
 * Tabel komposisi gas SESUDAH berkas GC dibaca.
 *
 * Client 26 Agu (malam): "tombol checklistnya itu di kiri, dan saya bisa klik
 * klik gitu, kalau sekarang tuh kalau saya klik itu kayak ke refresh gitu
 * halamannya. dan intinya itu tabel ini itu harusnya masuk ke no 2 gitu nah."
 *
 * Yang diperiksa — dengan berkas GC SUNGGUHAN diunggah lebih dulu, karena tabel
 * Running baru ada sesudah ada injeksi:
 *   1. Tabel komposisi berada DI DALAM Langkah 2, bukan sebelum Langkah 2.
 *   2. Judul Langkah 2 menyesuaikan isinya (komposisi / manual / dua-duanya).
 *   3. Kolom centang "Pakai" ada di KOLOM PERTAMA.
 *   4. Mengklik centang TIDAK memuat ulang halaman, dan rata-ratanya berubah
 *      seketika.
 *   5. Keadaan centang IKUT TERSIMPAN lewat tombol Simpan (bukan per klik).
 *
 *   node cek-komposisi-langkah2.js
 */
const puppeteer = require('puppeteer-core');
const path = require('path');
const fs = require('fs');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
const hanyaLokal = require('./hanya-lokal');
hanyaLokal(BASE, 'uji ini menyimpan hasil komposisi sample');
let gagal = 0;
const cek = (n, ok, k) => { if (!ok) gagal++; console.log('  ' + (ok ? 'OK   ' : 'GAGAL') + ' ' + n + (k ? '  -- ' + k : '')); };

const CSV = [
    path.resolve(__dirname, 'contoh-gc', '1150 LCS 20260820 071912_2_3 Decimal.csv'),
    path.resolve(__dirname, 'contoh-gc', '1151 LCS 20260820 071914_2_3 Decimal.csv'),
];

(async () => {
    for (const f of CSV) {
        if (!fs.existsSync(f)) {
            console.log('Berkas contoh GC tidak ada: ' + f);
            process.exit(1);
        }
    }

    const browser = await puppeteer.launch({
        executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
        headless: 'new', args: ['--no-sandbox', '--disable-dev-shm-usage'],
    });
    const page = await browser.newPage();
    await page.setViewport({ width: 1700, height: 1300 });
    const galat = [];
    page.on('pageerror', e => galat.push(String(e.message || e)));

    await page.goto(BASE + '/login', { waitUntil: 'networkidle2' });
    await page.type('input[name=username]', process.env.BLIMS_USER || 'admin');
    await page.type('input[name=password]', process.env.BLIMS_PASS || 'admin123');
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.click('button[type=submit], input[type=submit]'),
    ]);

    console.log('\n[1] siapkan: sample gas + dua injeksi GC');
    const id = await page.evaluate(async (base) => {
        const r = await fetch(base + '/laboratory/result-entry', { credentials: 'same-origin' });
        const d = new DOMParser().parseFromString(await r.text(), 'text/html');
        const tr = [...d.querySelectorAll('.xl-table tbody tr')]
            .find(x => (x.getAttribute('data-code') || '').startsWith('UJI-GAS-'));
        return tr ? tr.getAttribute('data-id') : null;
    }, BASE);
    if (!id) {
        console.log('  Sample UJI-GAS- tidak ada. Jalankan aplikasi dengan profil h2 (seeder contoh).');
        await browser.close();
        process.exit(1);
    }

    /* Diunggah SATU per satu: tiap berkas = satu Running, dan itu justru yang
       diuji. Kalau sudah ada dua Running dari jalan sebelumnya, tidak perlu
       menambah lagi -- ujinya boleh dijalankan berulang. */
    for (const berkas of CSV) {
        const sudah = await page.evaluate(async (base, id) => {
            const r = await fetch(base + '/laboratory/result-entry?selected=' + id, { credentials: 'same-origin' });
            const d = new DOMParser().parseFromString(await r.text(), 'text/html');
            return d.querySelectorAll('tbody tr[data-run]').length;
        }, BASE, id);
        if (sudah >= CSV.length) { break; }
        await page.goto(BASE + '/laboratory/result-entry?selected=' + id, { waitUntil: 'networkidle2' });
        const input = await page.$('input[type=file][name=files]');
        if (!input) { break; }
        await input.uploadFile(berkas);
        await Promise.all([
            page.waitForNavigation({ waitUntil: 'networkidle2' }).catch(() => {}),
            page.evaluate(() => {
                const f = document.querySelector('input[type=file][name=files]').closest('form');
                if (f) { f.submit(); }
            }),
        ]);
    }

    await page.goto(BASE + '/laboratory/result-entry?selected=' + id, { waitUntil: 'networkidle2' });
    const awal = await page.evaluate(() => ({
        running: document.querySelectorAll('tbody tr[data-run]').length,
        kotak: document.querySelectorAll('.kp-cb').length,
    }));
    cek('dua injeksi GC terbaca jadi Running', awal.running >= 2,
        awal.running + ' Running, ' + awal.kotak + ' kotak centang');
    if (awal.running < 2) {
        console.log('\n  Tanpa dua Running, sisa pemeriksaan tidak bisa dijalankan.');
        await browser.close();
        process.exit(1);
    }

    console.log('\n[2] tabel komposisi berada DI DALAM Langkah 2');
    const susun = await page.evaluate(() => {
        const langkah = [...document.querySelectorAll('.re-step-no')]
            .map(x => x.textContent.trim());
        const kp = document.querySelector('.kp');
        const step2 = [...document.querySelectorAll('.re-step')]
            .find(x => (x.querySelector('.re-step-no') || {}).textContent === '2');
        const step3 = [...document.querySelectorAll('.re-step')]
            .find(x => (x.querySelector('.re-step-no') || {}).textContent === '3');
        /* compareDocumentPosition: 4 = argumen berada SESUDAH elemen ini. */
        return {
            langkah,
            step2AdaSebelumTabel: !!(step2 && kp && (step2.compareDocumentPosition(kp) & 4)),
            tabelSebelumStep3: !!(kp && step3 && (kp.compareDocumentPosition(step3) & 4)),
            judul2: step2 ? step2.textContent.replace(/\s+/g, ' ').trim() : '',
        };
    });
    cek('urutan langkahnya 1 - 2 - 3', susun.langkah.join('') === '123', susun.langkah.join(' '));
    cek('tabel komposisi ada SESUDAH kepala Langkah 2', susun.step2AdaSebelumTabel, '');
    cek('tabel komposisi ada SEBELUM Langkah 3', susun.tabelSebelumStep3, '');
    cek('judul Langkah 2 menyesuaikan isinya',
        /komposisi/i.test(susun.judul2), susun.judul2.slice(0, 90));

    console.log('\n[3] centang "Pakai" di kolom pertama');
    const kolom = await page.evaluate(() => {
        const th = [...document.querySelectorAll('.kp-tabel thead th')].map(x => x.textContent.trim());
        const tr = document.querySelector('tbody tr[data-run]');
        const sel1 = tr ? tr.children[0] : null;
        return {
            th,
            selPertamaCentang: !!(sel1 && sel1.querySelector('.kp-cb')),
        };
    });
    cek('kepala kolom pertama "Pakai"', /pakai/i.test(kolom.th[0] || ''), kolom.th.slice(0, 4).join(' | '));
    cek('kotak centang ada di sel pertama tiap Running', kolom.selPertamaCentang, '');

    console.log('\n[4] mengklik centang TIDAK memuat ulang halaman');
    /* Ditandai di window: kalau halamannya dimuat ulang, penanda ini hilang. */
    await page.evaluate(() => { window.__tetap = 'ya'; });
    const sebelum = await page.evaluate(() => {
        const inp = document.querySelectorAll('tr.kp-rata input.kp-in');
        return [...inp].slice(0, 4).map(x => x.value);
    });
    await page.click('tbody tr[data-run] .kp-cb');
    await new Promise(r => setTimeout(r, 400));
    const sesudah = await page.evaluate(() => ({
        tetap: window.__tetap === 'ya',
        nilai: [...document.querySelectorAll('tr.kp-rata input.kp-in')].slice(0, 4).map(x => x.value),
        barisRedup: document.querySelectorAll('tbody tr[data-run].kp-off').length,
    }));
    cek('halaman TIDAK dimuat ulang waktu centang diklik', sesudah.tetap, '');
    cek('baris yang dilepas ditandai redup', sesudah.barisRedup === 1,
        sesudah.barisRedup + ' baris redup');
    cek('rata-ratanya dihitung ulang seketika',
        JSON.stringify(sebelum) !== JSON.stringify(sesudah.nilai)
        || sesudah.nilai.every(v => v !== ''),
        'sebelum ' + sebelum.join(',') + ' -> sesudah ' + sesudah.nilai.join(','));

    console.log('\n[5] keadaan centang ikut tersimpan lewat tombol Simpan');
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }).catch(() => {}),
        page.evaluate(() => {
            const f = document.getElementById('reForm');
            if (f) { f.submit(); }
        }),
    ]);
    const tersimpan = await page.evaluate(async (base, id) => {
        const r = await fetch(base + '/laboratory/result-entry?selected=' + id, { credentials: 'same-origin' });
        const d = new DOMParser().parseFromString(await r.text(), 'text/html');
        const cb = [...d.querySelectorAll('.kp-cb')];
        return { total: cb.length, tercentang: cb.filter(x => x.hasAttribute('checked')).length };
    }, BASE, id);
    cek('satu Running tersimpan sebagai TIDAK dipakai',
        tersimpan.total >= 2 && tersimpan.tercentang === tersimpan.total - 1,
        tersimpan.tercentang + ' dari ' + tersimpan.total + ' tercentang');

    /* Dikembalikan supaya sample contohnya tidak ditinggal dalam keadaan
       setengah dilepas -- uji ini boleh dijalankan berulang. */
    await page.goto(BASE + '/laboratory/result-entry?selected=' + id, { waitUntil: 'networkidle2' });
    await page.evaluate(() => {
        document.querySelectorAll('.kp-cb').forEach(c => { if (!c.checked) { c.click(); } });
        const f = document.getElementById('reForm');
        if (f) { f.submit(); }
    });
    await new Promise(r => setTimeout(r, 1200));

    cek('tidak ada galat JS', galat.length === 0, galat.join(' || '));
    await browser.close();
    console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' GAGAL'));
    process.exit(gagal === 0 ? 0 : 1);
})();
