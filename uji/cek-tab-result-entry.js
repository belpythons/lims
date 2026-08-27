/*
 * Tiga tab Result Entry, dan kegunaannya masing-masing.
 * Client 26 Agu: "terus by test itu untuk apa, terus multi sample itu untuk
 * apa, kayak ga nyambung sumpah."
 *
 *  By Sample      — satu sample, seluruh parameternya. Jalur utama.
 *  Per Parameter  — satu parameter, seluruh sample yang menunggunya.
 *  Isi Satu Putaran — grid silang: sample jadi baris, parameter jadi kolom.
 *
 * Yang diperiksa:
 *  1. Tab "Per Parameter" benar-benar menyaring per parameter (dulu ia
 *     menampilkan SEMUA yang belum diisi tanpa penyaring apa pun).
 *  2. Grid satu putaran berbentuk silang, bukan satu baris per pasangan
 *     sample+parameter, dan kolomnya gabungan seluruh parameter di daftar.
 *  3. Sel untuk parameter yang tidak diminta sample itu TIDAK bisa diisi.
 *  4. Menyimpan dari tab Per Parameter kembali ke tab itu, bukan ke tab lain.
 *
 *   node cek-tab-result-entry.js
 */
const puppeteer = require('puppeteer-core');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
const hanyaLokal = require('./hanya-lokal');
hanyaLokal(BASE, 'uji ini memanggil POST save-multi (jalur tulis)');
let gagal = 0;
const cek = (n, ok, k) => { if (!ok) gagal++; console.log('  ' + (ok ? 'OK   ' : 'GAGAL') + ' ' + n + (k ? '  -- ' + k : '')); };

(async () => {
    const browser = await puppeteer.launch({
        executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
        headless: 'new', args: ['--no-sandbox', '--disable-dev-shm-usage'],
    });
    const page = await browser.newPage();
    await page.setViewport({ width: 1700, height: 1400 });
    const galat = [];
    page.on('pageerror', e => galat.push(String(e.message || e)));

    await page.goto(BASE + '/login', { waitUntil: 'networkidle2' });
    await page.type('input[name=username]', process.env.BLIMS_USER || 'admin');
    await page.type('input[name=password]', process.env.BLIMS_PASS || 'admin123');
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.click('button[type=submit], input[type=submit]'),
    ]);

    console.log('\n[1] nama tabnya menyebut kegunaannya');
    await page.goto(BASE + '/laboratory/result-entry', { waitUntil: 'networkidle2' });
    const tab = await page.$$eval('.xl-tabs .xl-tab', a => a.map(x => x.textContent.trim()));
    console.log('  tab: ' + tab.join(' | '));
    cek('tidak ada lagi "By Test" dan "Multi Sample" yang tidak menjelaskan apa pun',
        !tab.includes('By Test') && !tab.includes('Multi Sample'), tab.join(','));

    console.log('\n[2] Per Parameter benar-benar menyaring per parameter');
    await page.goto(BASE + '/laboratory/result-entry?tab=by-test', { waitUntil: 'networkidle2' });
    const pp = await page.evaluate(() => {
        const chip = [...document.querySelectorAll('.pp-chip')];
        return {
            jumlahChip: chip.length,
            pertama: chip.length ? chip[0].getAttribute('href') : null,
            adaTabel: !!document.querySelector('.xl-grid table'),
            adaArahan: !!document.querySelector('.pp-arah'),
        };
    });
    cek('parameter ditawarkan sebagai pilihan', pp.jumlahChip > 0, pp.jumlahChip + ' parameter');
    cek('tabelnya BELUM tampil sebelum parameter dipilih',
        !pp.adaTabel && (pp.adaArahan || pp.jumlahChip === 0), 'tabel=' + pp.adaTabel);

    if (pp.pertama) {
        await page.goto(new URL(pp.pertama, BASE).href, { waitUntil: 'networkidle2' });
        const isi = await page.evaluate(() => {
            const kode = new URLSearchParams(location.search).get('param');
            const baris = [...document.querySelectorAll('.xl-grid table tbody tr')]
                .filter(x => !x.querySelector('td[colspan]'));
            return {
                kode,
                baris: baris.length,
                judul: (document.querySelector('.xl-panel-title') || {}).textContent || '',
                kotak: document.querySelectorAll('input[name^="v_"]').length,
                aktif: (document.querySelector('.pp-chip.aktif') || {}).textContent || '',
            };
        });
        console.log('  parameter: ' + isi.kode + ', ' + isi.baris + ' sample');
        cek('judulnya menyebut parameter yang dipilih',
            isi.judul.indexOf(isi.kode) >= 0, isi.judul.trim());
        cek('chip parameternya tersorot', isi.aktif.indexOf(isi.kode) >= 0, isi.aktif.trim());
        cek('setiap baris punya satu kotak nilai',
            isi.baris === 0 || isi.kotak === isi.baris, isi.kotak + ' kotak / ' + isi.baris + ' baris');
    }

    console.log('\n[3] grid satu putaran berbentuk silang');
    await page.goto(BASE + '/laboratory/result-entry?tab=multi', { waitUntil: 'networkidle2' });
    const grid = await page.evaluate(() => {
        const th = [...document.querySelectorAll('.gp-tabel thead th')]
            .map(x => x.textContent.trim().split('\n')[0].trim());
        const tr = [...document.querySelectorAll('.gp-tabel tbody tr')]
            .filter(x => !x.querySelector('td[colspan]'));
        return {
            adaGrid: !!document.querySelector('.gp-tabel'),
            kolom: th,
            baris: tr.length,
            kodeBaris: tr.slice(0, 4).map(x => (x.querySelector('.gp-kepala b') || {}).textContent || ''),
            selKosong: document.querySelectorAll('.gp-nihil').length,
            selTerkunci: document.querySelectorAll('.gp-in.gp-kunci').length,
            kotakIsi: document.querySelectorAll('.gp-in:not(.gp-kunci)').length,
            nihilBerisiKotak: [...document.querySelectorAll('.gp-nihil')]
                .filter(td => td.querySelector('input')).length,
        };
    });
    cek('gridnya ada', grid.adaGrid, '');
    if (grid.adaGrid) {
        console.log('  kolom: ' + grid.kolom.slice(0, 10).join(' | ') + (grid.kolom.length > 10 ? ' …' : ''));
        console.log('  baris: ' + grid.baris + ' sample');
        cek('parameter jadi KOLOM, bukan baris', grid.kolom.length > 2, grid.kolom.length + ' kolom');
        /* Kode sample tidak boleh berulang: kalau berulang, berarti bentuknya
           masih satu baris per pasangan sample+parameter. */
        const unik = new Set(grid.kodeBaris.filter(Boolean));
        cek('satu baris per SAMPLE, bukan per pasangan sample+parameter',
            unik.size === grid.kodeBaris.filter(Boolean).length, grid.kodeBaris.join(', '));
        /* Diperiksa sungguhan, bukan dianggap benar: sel bertanda .gp-nihil
           tidak boleh memuat kotak isian sama sekali. Kotak yang bisa diketik
           lalu diabaikan waktu disimpan adalah bentuk lain dari tombol mati. */
        cek('sel untuk parameter yang tidak diminta benar-benar tidak bisa diisi',
            grid.nihilBerisiKotak === 0,
            grid.nihilBerisiKotak + ' dari ' + grid.selKosong + ' sel kosong ternyata punya kotak');
    }

    console.log('\n[4] menyimpan kembali ke tab asalnya');
    if (pp.pertama) {
        const balik = await page.evaluate(async (base, href) => {
            const kode = new URL(href, base).searchParams.get('param');
            const r = await fetch(base + '/laboratory/result-entry/save-multi', {
                method: 'POST', credentials: 'same-origin',
                headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
                body: 'tab=by-test&param=' + encodeURIComponent(kode),
            });
            return { url: r.url, kode };
        }, BASE, pp.pertama);
        cek('tetap di tab Per Parameter sesudah disimpan',
            /tab=by-test/.test(balik.url), balik.url);
        cek('parameter yang dipilih ikut terbawa',
            balik.url.indexOf(encodeURIComponent(balik.kode)) >= 0
            || balik.url.indexOf(balik.kode) >= 0, balik.url);
    }

    cek('tidak ada galat JS', galat.length === 0, galat.join(' || '));
    await browser.close();
    console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' GAGAL'));
    process.exit(gagal === 0 ? 0 : 1);
})();
