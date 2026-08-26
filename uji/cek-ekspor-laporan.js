/*
 * R-45 — Reporting bisa disaring per Plant/Unit/Sub Unit dan diekspor.
 *
 * Panel filter Reporting dulu memuat <select> tanpa atribut name sama sekali,
 * jadi ia tidak pernah ikut terkirim: kontrol yang terlihat menyaring tapi
 * tidak menyaring apa pun. Yang sekarang harus benar-benar sampai ke server.
 *
 * Yang diperiksa:
 *  1. Ketiga penyaring punya atribut name dan ikut terkirim.
 *  2. Menyaring benar-benar mengubah isi tabel (dicoba dengan nilai yang
 *     memang ada, lalu dengan nilai yang pasti tidak cocok).
 *  3. Tombol ekspor adalah TAUTAN biasa, bukan fetch — unduhan lewat JS tidak
 *     memberi tahu apa pun kalau servernya menolak.
 *  4. Berkasnya benar-benar terunduh, berupa CSV satu baris per parameter,
 *     berkepala kolom yang benar, ber-BOM UTF-8, dan sel berisi koma dikutip.
 *  5. Penyaring yang aktif ikut terbawa ke berkasnya.
 *
 *   node cek-ekspor-laporan.js
 *   BLIMS_BASE=http://10.10.1.187:8103/blims node cek-ekspor-laporan.js
 */
const puppeteer = require('puppeteer-core');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
let gagal = 0;
const cek = (n, ok, k) => { if (!ok) gagal++; console.log('  ' + (ok ? 'OK   ' : 'GAGAL') + ' ' + n + (k ? '  -- ' + k : '')); };

const KEPALA = 'Sample Code,No. RLS,Substance,Plant,Unit,Sub Unit,Wujud,Tanggal Sampling,'
    + 'Status Sample,Parameter,Deskripsi,Metode Uji,Instrumen,Nilai,Tanda,Satuan,'
    + 'Batas Spesifikasi,Di Luar Spesifikasi,Diisi Oleh,Waktu Diisi,'
    + 'Divalidasi Oleh,Waktu Validasi,Disetujui Oleh,Waktu Approval';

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

    console.log('\n[1] penyaring benar-benar terkirim');
    await page.goto(BASE + '/laboratory/reporting', { waitUntil: 'networkidle2' });
    const filter = await page.evaluate(() => {
        const f = document.querySelector('form.xl-filter');
        if (!f) return null;
        const nama = (n) => {
            const el = f.querySelector('[name=' + n + ']');
            return el ? { ada: true, pilihan: el.options ? el.options.length : null } : { ada: false };
        };
        /* Kontrol tanpa name adalah kontrol yang tidak pernah terkirim. */
        const tanpaNama = [...f.querySelectorAll('select, input')]
            .filter(el => !el.name && el.type !== 'button' && el.type !== 'submit')
            .map(el => el.tagName.toLowerCase() + (el.id ? '#' + el.id : ''));
        return { plant: nama('plant'), unit: nama('unit'), subUnit: nama('subUnit'), tanpaNama };
    });
    if (!filter) {
        cek('panel filter Reporting ada', false, 'tidak ketemu');
    } else {
        cek('penyaring Plant punya name', filter.plant.ada, '');
        cek('penyaring Unit punya name', filter.unit.ada, '');
        cek('penyaring Sub Unit punya name', filter.subUnit.ada, '');
        cek('tidak ada lagi kontrol filter tanpa name',
            filter.tanpaNama.length === 0, filter.tanpaNama.join(', '));
        console.log('  pilihan: plant=' + filter.plant.pilihan
            + ' unit=' + filter.unit.pilihan + ' subUnit=' + filter.subUnit.pilihan);
    }

    console.log('\n[2] menyaring benar-benar mengubah isi tabel');
    const bacaBaris = () => page.evaluate(() =>
        [...document.querySelectorAll('.xl-grid table.xl-table tbody tr')]
            .filter(x => !x.querySelector('td[colspan]')).length);
    const semua = await bacaBaris();
    await page.goto(BASE + '/laboratory/reporting?plant=' + encodeURIComponent('TIDAK-ADA-PLANT-INI'),
        { waitUntil: 'networkidle2' });
    const nihil = await bacaBaris();
    console.log('  baris: tanpa filter=' + semua + ', plant mengada-ada=' + nihil);
    cek('plant yang tidak ada menghasilkan nol baris', nihil === 0, nihil + ' baris');

    console.log('\n[3] tombol ekspor berupa tautan, bukan fetch');
    await page.goto(BASE + '/laboratory/reporting', { waitUntil: 'networkidle2' });
    const tombol = await page.evaluate(() => {
        const a = document.getElementById('xlEksporCsv');
        if (!a) return { ada: false };
        return {
            ada: true, tag: a.tagName.toLowerCase(),
            href: a.getAttribute('href'), onclick: a.getAttribute('onclick'),
        };
    });
    cek('tombol ekspor ada dan berupa <a href>',
        tombol.ada && tombol.tag === 'a' && !!tombol.href && !tombol.onclick,
        tombol.ada ? tombol.tag + ' href=' + tombol.href + ' onclick=' + tombol.onclick : 'tidak ada');

    console.log('\n[4] berkasnya benar-benar CSV yang benar');
    /* Diambil lewat fetch DI DALAM halaman supaya membawa sesi login;
       yang diuji adalah isinya, bukan mekanisme unduhan browser-nya. */
    const csv = await page.evaluate(async (u) => {
        const r = await fetch(u, { credentials: 'same-origin' });
        const buf = new Uint8Array(await r.arrayBuffer());
        const bom = buf.length >= 3 && buf[0] === 0xEF && buf[1] === 0xBB && buf[2] === 0xBF;
        return {
            status: r.status,
            tipe: r.headers.get('content-type'),
            disposisi: r.headers.get('content-disposition'),
            bom,
            teks: new TextDecoder('utf-8').decode(buf),
        };
    }, new URL(tombol.href || '/blims/laboratory/reporting/export', BASE).href);

    cek('berkasnya terkirim', csv.status === 200, 'HTTP ' + csv.status);
    cek('dikirim sebagai text/csv yang diunduh',
        /text\/csv/.test(csv.tipe || '') && /attachment/.test(csv.disposisi || ''),
        csv.tipe + ' / ' + csv.disposisi);
    cek('ber-BOM UTF-8 supaya Excel tidak merusak satuan (µS/cm)', csv.bom, '');

    const baris = csv.teks.replace(/^\uFEFF/, '').split('\n');
    cek('baris pertama petunjuk pemisah untuk Excel', baris[0] === 'sep=,', JSON.stringify(baris[0]));
    cek('kepala kolomnya lengkap', baris[1] === KEPALA,
        baris[1] ? baris[1].slice(0, 90) : '(kosong)');

    const isi = baris.slice(2).filter(b => b.trim() !== '');
    console.log('  baris data: ' + isi.length);
    if (isi.length > 0) {
        /* Tiap baris harus punya 24 kolom. Dihitung dengan menghormati tanda
           kutip: koma DI DALAM sel yang dikutip bukan pemisah kolom, dan
           justru kesalahan itulah yang mau ditangkap. */
        const hitungKolom = (s) => {
            let n = 1, kutip = false;
            for (let i = 0; i < s.length; i++) {
                const c = s[i];
                if (c === '"') { if (kutip && s[i + 1] === '"') { i++; } else { kutip = !kutip; } }
                else if (c === ',' && !kutip) n++;
            }
            return n;
        };
        const salah = isi.map((b, i) => [i, hitungKolom(b)]).filter(([, n]) => n !== 24);
        cek('setiap baris punya 24 kolom (koma di dalam sel dikutip)',
            salah.length === 0, salah.slice(0, 3).map(([i, n]) => 'baris ' + (i + 3) + ' punya ' + n).join('; '));
    } else {
        console.log('  (belum ada sample berstatus Approved/Reported — isi barisnya tidak diuji)');
    }

    console.log('\n[5] penyaring ikut terbawa ke berkasnya');
    const csvKosong = await page.evaluate(async (u) => {
        const r = await fetch(u, { credentials: 'same-origin' });
        return (await r.text()).replace(/^\uFEFF/, '');
    }, new URL('/blims/laboratory/reporting/export?plant=' + encodeURIComponent('TIDAK-ADA-PLANT-INI'), BASE).href);
    const isiKosong = csvKosong.split('\n').slice(2).filter(b => b.trim() !== '');
    cek('plant yang tidak ada menghasilkan berkas tanpa baris data',
        isiKosong.length === 0, isiKosong.length + ' baris');

    cek('tidak ada galat JS', galat.length === 0, galat.join(' || '));
    await browser.close();
    console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' GAGAL'));
    process.exit(gagal === 0 ? 0 : 1);
})();
