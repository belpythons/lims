/*
 * Menyisir tata letak SELURUH halaman alur sample, dari Register Sample sampai
 * Reporting (permintaan 24 Agu 2026: "merapikan kembali semua layout yang
 * berantakan dan kurang cocok disemua section").
 *
 * Yang diperiksa per halaman, pada tiga lebar layar (1600 / 1280 / 1024):
 *
 *  1. Elemen yang mengalir normal tidak tumpang-tindih. Elemen menempel
 *     (position:sticky/fixed) dikecualikan — melintas di atas isi yang digulir
 *     memang gunanya.
 *  2. Halaman tidak bisa digulir ke samping. Tabel lebar boleh digulir, tapi di
 *     DALAM .xl-tablewrap-nya sendiri, bukan menggeser seluruh halaman.
 *  3. Jumlah kolom thead == tbody di setiap tabel (baris "kosong" berkolspan
 *     dilewati).
 *  4. Tidak ada isian yang tertimpa: setiap kotak input/select punya lebar > 40px
 *     dan tidak keluar dari kotak induknya.
 *  5. Tidak ada teks kepala tabel yang terpotong sampai tak terbaca.
 *  6. Kontrol MATI: <select> tanpa atribut name (tidak pernah ikut terkirim ke
 *     server, jadi ia menjanjikan penyaring yang tidak ada).
 *
 *   node cek-tata-letak-semua.js
 *   BLIMS_BASE=http://10.10.1.187:8103/blims node cek-tata-letak-semua.js
 */
const puppeteer = require('puppeteer-core');

const BASE = process.env.BLIMS_BASE || 'http://localhost:8090/blims';
const LEBAR = [1600, 1280, 1024];
const HALAMAN = [
    ['register', '/laboratory/register'],
    ['register-routine', '/laboratory/register-routine?shift=P'],
    ['sample-approval', '/laboratory/sample-approval'],
    ['reception', '/laboratory/reception'],
    ['preparation', '/laboratory/preparation'],
    ['result-entry', '/laboratory/result-entry'],
    ['validation', '/laboratory/validation'],
    ['approval', '/laboratory/approval'],
    ['reporting', '/laboratory/reporting'],
];

let gagal = 0;
const cek = (n, ok, k) => { if (!ok) gagal++; console.log('  ' + (ok ? 'OK   ' : 'GAGAL') + ' ' + n + (k ? '  -- ' + k : '')); };

const PERIKSA = () => {
    const hasil = { tabrak: [], gulir: null, kolom: [], isian: [], kepala: [], mati: [] };

    /* --- 1. tumpang-tindih antar elemen yang MENGALIR ------------------------
       Yang dibandingkan cuma blok tata letak tingkat atas. Elemen menempel
       dikecualikan: sticky/fixed memang melintas di atas isi yang digulir. */
    const menempel = (e) => {
        for (let n = e; n && n !== document.body; n = n.parentElement) {
            const pos = getComputedStyle(n).position;
            if (pos === 'sticky' || pos === 'fixed' || pos === 'absolute') return true;
        }
        return false;
    };
    const blok = [...document.querySelectorAll(
        'main .xl-body, main .xl-tabs, main .xl-title, main .rr-bar, main .rr-box, '
        + 'main .rr-plant, main .rr-alat, main .rr-kosong, main .xl-tablewrap, '
        + 'main .xl-panel-title, main .re-box, main .xl-formgrid')]
        .filter(e => !menempel(e))
        .map(e => ({ e: e, r: e.getBoundingClientRect(),
                     nama: e.tagName.toLowerCase() + '.' + (e.className || '').split(' ')[0] }))
        .filter(x => x.r.width > 2 && x.r.height > 2);
    for (let i = 0; i < blok.length; i++) {
        for (let j = i + 1; j < blok.length; j++) {
            if (blok[i].e.contains(blok[j].e) || blok[j].e.contains(blok[i].e)) continue;
            const a = blok[i].r, b = blok[j].r;
            const ox = Math.min(a.right, b.right) - Math.max(a.left, b.left);
            const oy = Math.min(a.bottom, b.bottom) - Math.max(a.top, b.top);
            if (ox > 3 && oy > 3) {
                hasil.tabrak.push(blok[i].nama + ' x ' + blok[j].nama
                    + ' (' + Math.round(ox) + 'x' + Math.round(oy) + ')');
            }
        }
    }

    /* --- 2. guliran samping seluruh halaman --------------------------------- */
    hasil.gulir = { doc: document.documentElement.scrollWidth, layar: window.innerWidth };

    /* --- 3. kolom thead vs tbody ------------------------------------------- */
    document.querySelectorAll('table.xl-table').forEach((tbl, i) => {
        const th = tbl.querySelectorAll('thead tr:last-child th').length;
        if (th === 0) return;                   // tanpa kepala: tidak ada yang bisa dibandingkan
        const baris = [...tbl.querySelectorAll('tbody tr')]
            .find(tr => !tr.querySelector('td[colspan]'));
        if (!baris) return;                     // tabel kosong: sama saja
        const td = baris.querySelectorAll('td').length;
        if (th !== td) hasil.kolom.push('tabel#' + i + ' th=' + th + ' td=' + td);
    });

    /* --- 4. isian yang tergencet atau keluar dari induknya ------------------ */
    document.querySelectorAll('main input:not([type=hidden]):not([type=checkbox]):not([type=radio]), main select, main textarea')
        .forEach(el => {
            const r = el.getBoundingClientRect();
            if (r.width < 2 && r.height < 2) return;    // tersembunyi
            if (r.width < 40) {
                hasil.isian.push('sempit ' + (el.name || el.id || el.tagName) + '=' + Math.round(r.width) + 'px');
                return;
            }
            const bapak = el.parentElement ? el.parentElement.getBoundingClientRect() : null;
            if (bapak && bapak.width > 10 && r.right > bapak.right + 4) {
                hasil.isian.push('melimpah ' + (el.name || el.id || el.tagName)
                    + ' (' + Math.round(r.right - bapak.right) + 'px)');
            }
        });

    /* --- 5. kepala tabel terpotong ----------------------------------------- */
    document.querySelectorAll('table.xl-table thead th').forEach(th => {
        const teks = th.textContent.replace(/[\u21c5\s]+/g, ' ').trim();
        if (!teks) return;
        if (th.scrollWidth > th.clientWidth + 6 && getComputedStyle(th).overflow !== 'visible') {
            hasil.kepala.push(teks + ' (' + th.clientWidth + ' < ' + th.scrollWidth + ')');
        }
    });

    /* --- 6. kontrol mati ---------------------------------------------------
       Mati = tanpa name (tidak terkirim ke server), tanpa id, DAN tanpa onchange
       (tidak ada yang membacanya di browser). Penyaring sisi-klien di halaman
       Register memang tanpa name tapi punya id + onchange, dan ia bekerja. */
    document.querySelectorAll('main select:not([name])').forEach(s => {
        if (s.id || s.getAttribute('onchange') || s.getAttribute('th:onchange')) return;
        const label = s.previousElementSibling ? s.previousElementSibling.textContent.trim() : '';
        hasil.mati.push('select tanpa name/id/onchange' + (label ? ' di bawah "' + label + '"' : ''));
    });

    return hasil;
};

(async () => {
    const browser = await puppeteer.launch({
        executablePath: process.env.BLIMS_CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe',
        headless: 'new', args: ['--no-sandbox', '--disable-dev-shm-usage'],
    });
    const page = await browser.newPage();
    await page.setViewport({ width: 1600, height: 1400 });
    await page.goto(BASE + '/login', { waitUntil: 'networkidle2' });
    await page.type('input[name=username]', process.env.BLIMS_USER || 'admin');
    await page.type('input[name=password]', process.env.BLIMS_PASS || 'admin123');
    await Promise.all([
        page.waitForNavigation({ waitUntil: 'networkidle2' }),
        page.click('button[type=submit], input[type=submit]'),
    ]);

    for (const [nama, jalur] of HALAMAN) {
        console.log('\n=== ' + nama);
        for (const w of LEBAR) {
            await page.setViewport({ width: w, height: 1400 });
            await page.goto(BASE + jalur, { waitUntil: 'networkidle2' });
            const h = await page.evaluate(PERIKSA);
            cek(nama + ' @' + w + ': tidak ada blok tumpang-tindih',
                h.tabrak.length === 0, h.tabrak.slice(0, 3).join(' ; '));
            cek(nama + ' @' + w + ': halaman tidak digulir ke samping',
                h.gulir.doc <= h.gulir.layar + 1, h.gulir.doc + ' vs ' + h.gulir.layar);
            cek(nama + ' @' + w + ': isian tidak tergencet',
                h.isian.length === 0, h.isian.slice(0, 4).join(' ; '));
            if (w === LEBAR[0]) {
                cek(nama + ': kolom thead == tbody', h.kolom.length === 0, h.kolom.join(' ; '));
                cek(nama + ': tidak ada kepala tabel terpotong',
                    h.kepala.length === 0, h.kepala.slice(0, 4).join(' ; '));
                cek(nama + ': tidak ada select mati (tanpa name)',
                    h.mati.length === 0, h.mati.slice(0, 5).join(' ; '));
            }
        }
    }

    await browser.close();
    console.log('\n' + (gagal === 0 ? 'SEMUA LOLOS' : gagal + ' PEMERIKSAAN GAGAL') + '\n');
    process.exit(gagal === 0 ? 0 : 1);
})();
