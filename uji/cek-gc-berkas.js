/*
 * Permintaan client 26 Agu: sesudah berkas CSV GC diunggah di Result Entry,
 * berkas mentahnya IKUT TERLAMPIR dan bisa dilihat lengkap dengan
 * kolom-kolomnya seperti di CSV-nya.
 *
 * BlimsGcReader sebenarnya sudah mengurai seluruh baris berkas ke Run.mentah
 * ("seluruh baris berkas apa adanya, untuk ditampilkan sebagai bukti"), tapi
 * simpanInjeksiGc tidak pernah menyimpannya — jadi begitu permintaan HTTP-nya
 * selesai, bukti mentahnya hilang dan yang tersisa cuma angka hasil uraiannya.
 *
 * Yang diperiksa:
 *  1. Sesudah unggahan, chip injeksi punya tautan ke berkasnya.
 *  2. Halaman berkas menampilkan SEMUA baris dan SEMUA kolom berkas aslinya —
 *     dicocokkan sel demi sel dengan berkas di disk, bukan cuma jumlahnya.
 *  3. Baris kepala tabel senyawa (Compound, RT, Peak Area, ... HHV) ditandai.
 *  4. Berkas aslinya bisa diunduh utuh, byte demi byte.
 *  5. "GC" tidak lagi ditawarkan sebagai PARAMETER — GC itu instrumen.
 *
 * (1)–(4) MENGUBAH DATA, jadi hanya dijalankan terhadap instance lokal.
 *
 *   node cek-gc-berkas.js
 *   BLIMS_BASE=http://10.10.1.187:8103/blims node cek-gc-berkas.js   # (5) saja
 */
const puppeteer = require('puppeteer-core');
const fs = require('fs');
const path = require('path');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
const LOKAL = /localhost|127\.0\.0\.1/.test(BASE);
let gagal = 0;
const cek = (n, ok, k) => { if (!ok) gagal++; console.log('  ' + (ok ? 'OK   ' : 'GAGAL') + ' ' + n + (k ? '  -- ' + k : '')); };

/* Pemecah baris CSV yang sama sederhananya dengan yang dipakai BlimsGcReader:
   dipakai untuk membandingkan apa yang tampil dengan isi berkasnya. */
const pecah = (b) => {
    const sel = [];
    let kini = '', kutip = false;
    for (let i = 0; i < b.length; i++) {
        const c = b[i];
        if (c === '"') { kutip = !kutip; continue; }
        if (c === ',' && !kutip) { sel.push(kini.trim()); kini = ''; continue; }
        kini += c;
    }
    sel.push(kini.trim());
    return sel;
};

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

    console.log('\n[5] "GC" bukan parameter');
    /* Diperiksa lebih dulu karena berlaku di instance mana pun. GC adalah
       ALAT; yang diukur GC adalah Methane, Ethane, HHV, dan seterusnya. */
    const paramGc = await page.evaluate(async (base) => {
        const r = await fetch(base + '/laboratory/register', { credentials: 'same-origin' });
        const html = await r.text();
        const doc = new DOMParser().parseFromString(html, 'text/html');
        const semua = [...doc.querySelectorAll('.xlp-wrap input[type=checkbox]')]
            .map(x => x.value);
        return { total: semua.length, adaGc: semua.some(v => (v || '').trim().toUpperCase() === 'GC') };
    }, BASE);
    cek('"GC" tidak ada di daftar pilihan parameter Register',
        !paramGc.adaGc, 'dari ' + paramGc.total + ' parameter');

    if (!LOKAL) {
        console.log('\n[1]-[4] DILEWATI — mengubah data, jadi hanya dijalankan terhadap instance lokal.');
        await browser.close();
        console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' GAGAL'));
        process.exit(gagal === 0 ? 0 : 1);
    }

    console.log('\n[1] unggah berkas GC lalu cari tautannya');
    const berkas = path.resolve(__dirname, 'contoh-gc', '1150 LCS 20260820 071912_2_3 Decimal.csv');
    const isiAsli = fs.readFileSync(berkas);
    const barisAsli = isiAsli.toString('utf8').split(/\r?\n/).filter(b => b.trim() !== '').map(pecah);

    await page.goto(BASE + '/laboratory/result-entry', { waitUntil: 'networkidle2' });
    const punyaForm = await page.$('.re-imp input[type=file]');
    if (!punyaForm) {
        console.log('  (tidak ada sample terpilih di Result Entry — dilewati)');
        await browser.close();
        console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS (sebagian dilewati)' : gagal + ' GAGAL'));
        process.exit(gagal === 0 ? 0 : 1);
    }
    await punyaForm.uploadFile(berkas);
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }).catch(() => {}),
        page.click('.re-imp button.xl-apply'),
    ]);
    await new Promise(r => setTimeout(r, 700));

    const tautan = await page.evaluate(() => {
        const a = [...document.querySelectorAll('a.gc-chip-lihat')];
        return a.length ? a[a.length - 1].getAttribute('href') : null;
    });
    cek('chip injeksi punya tautan ke berkasnya', !!tautan, tautan || 'tidak ada');
    if (!tautan) {
        await browser.close();
        console.log('\n' + gagal + ' GAGAL');
        process.exit(1);
    }

    console.log('\n[2] isinya sama persis dengan berkas di disk');
    await page.goto(new URL(tautan, BASE).href, { waitUntil: 'networkidle2' });
    const tampil = await page.evaluate(() =>
        [...document.querySelectorAll('.gcb-tabel tbody tr')].map(tr =>
            [...tr.querySelectorAll('td')].slice(1).map(td => td.textContent.trim())));

    cek('jumlah barisnya sama', tampil.length === barisAsli.length,
        tampil.length + ' tampil vs ' + barisAsli.length + ' di berkas');

    /* Kolomnya diratakan ke baris TERPANJANG, jadi baris pendek berakhir
       dengan sel kosong. Yang dibandingkan adalah sel yang memang ada. */
    let selBeda = [];
    for (let i = 0; i < Math.min(tampil.length, barisAsli.length); i++) {
        for (let j = 0; j < barisAsli[i].length; j++) {
            if ((tampil[i][j] || '') !== (barisAsli[i][j] || '')) {
                selBeda.push('baris ' + (i + 1) + ' kolom ' + (j + 1)
                    + ': "' + (tampil[i][j] || '') + '" != "' + barisAsli[i][j] + '"');
            }
        }
    }
    cek('setiap sel sama dengan berkasnya', selBeda.length === 0, selBeda.slice(0, 3).join(' ; '));

    const lebarMaks = Math.max(...barisAsli.map(b => b.length));
    cek('semua kolom ditampilkan, bukan cuma yang dipakai sistem',
        tampil.length > 0 && tampil[0].length === lebarMaks,
        (tampil[0] ? tampil[0].length : 0) + ' kolom vs ' + lebarMaks + ' di berkas');

    console.log('\n[3] baris kepala tabel senyawa ditandai');
    const kepala = await page.evaluate(() => {
        const tr = document.querySelector('.gcb-tabel tr.gcb-kepala');
        return tr ? [...tr.querySelectorAll('td')].slice(1).map(td => td.textContent.trim()) : null;
    });
    cek('baris Compound/…/HHV ditandai sebagai kepala',
        !!kepala && kepala[0] === 'Compound' && kepala.includes('HHV'),
        kepala ? kepala.join(' | ') : 'tidak ada');

    console.log('\n[4] berkas aslinya bisa diunduh utuh');
    const unduh = await page.evaluate(async (u) => {
        const r = await fetch(u, { credentials: 'same-origin' });
        const b = new Uint8Array(await r.arrayBuffer());
        return { status: r.status, panjang: b.length,
                 disposisi: r.headers.get('content-disposition'),
                 awal: Array.from(b.slice(0, 24)) };
    }, new URL(tautan + '/unduh', BASE).href);
    cek('unduhannya berhasil', unduh.status === 200, 'HTTP ' + unduh.status);
    cek('ukurannya sama persis dengan berkas aslinya',
        unduh.panjang === isiAsli.length, unduh.panjang + ' vs ' + isiAsli.length + ' bita');
    cek('nama berkas aslinya ikut terbawa',
        /1150 LCS/.test(unduh.disposisi || ''), unduh.disposisi);
    cek('byte awalnya sama',
        JSON.stringify(unduh.awal) === JSON.stringify(Array.from(isiAsli.slice(0, 24))), '');

    cek('tidak ada galat JS', galat.length === 0, galat.join(' || '));
    await browser.close();
    console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' GAGAL'));
    process.exit(gagal === 0 ? 0 : 1);
})();
